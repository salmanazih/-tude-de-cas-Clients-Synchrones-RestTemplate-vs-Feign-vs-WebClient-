import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.StatusRuntimeException;
import ma.etude.hotel.grpc.ReservationId;
import ma.etude.hotel.grpc.ReservationReply;
import ma.etude.hotel.grpc.ReservationRequest;
import ma.etude.hotel.grpc.ReservationServiceGrpc;
import ma.etude.hotel.grpc.UpdateRequest;

/**
 * Bench gRPC strictement equivalent aux scripts k6 (meme sequence d'operations).
 *
 * METHODOLOGIE : k6 ne parle pas gRPC nativement. Pour eviter de comparer
 * "reseaux differents", on reproduit ici exactement le meme scenario :
 *   - meme nombre de VUs (= requetes simultanees en vol),
 *   - meme cycle : create -> get -> update -> delete,
 *   - meme duree, meme taille de "preferences".
 *
 * Chaque VU est un thread bloquant (comme une coroutine k6 qui attend sa reponse) :
 * pendant qu'un VU attend le reseau, les autres progressent, il n'y a pas de
 * contention CPU locale puisque le serveur repond en < 15 ms.
 *
 * Usage : java GrpcBench <vus> <dureeSecondes> <tailleKo> [hote] [port]
 */
public class GrpcBench {

    public static void main(String[] args) throws Exception {
        int vus = Integer.parseInt(args.length > 0 ? args[0] : "10");
        int duree = Integer.parseInt(args.length > 1 ? args[1] : "20");
        int tailleKb = Integer.parseInt(args.length > 2 ? args[2] : "1");
        String hote = args.length > 3 ? args[3] : "localhost";
        int port = Integer.parseInt(args.length > 4 ? args[4] : "9090");

        final String prefs = preferences(tailleKb * 1024);

        // Un canal par groupe de 100 VUs : evite la serialisation sur un flux HTTP/2 unique
        int nbCanaux = Math.max(1, Math.min(32, (vus + 99) / 100));
        List<ManagedChannel> canaux = new ArrayList<>();
        for (int i = 0; i < nbCanaux; i++) {
            canaux.add(ManagedChannelBuilder.forAddress(hote, port)
                    .usePlaintext()
                    .maxInboundMessageSize(32 * 1024 * 1024)
                    .build());
        }

        // Chauffe : meme cycle, 100 fois sur chaque canal
        for (ManagedChannel c : canaux) {
            ReservationServiceGrpc.ReservationServiceBlockingStub s =
                    ReservationServiceGrpc.newBlockingStub(c);
            for (int i = 0; i < 20; i++) cycle(s, prefs);
        }

        final long fin = System.currentTimeMillis() + duree * 1000L;
        final CountDownLatch depart = new CountDownLatch(1);
        final CountDownLatch termine = new CountDownLatch(vus);
        final AtomicLong operations = new AtomicLong();
        final AtomicLong erreurs = new AtomicLong();
        final List<List<Long>> latences = Collections.synchronizedList(new ArrayList<>());

        ExecutorService pool = Executors.newFixedThreadPool(vus);
        for (int i = 0; i < vus; i++) {
            final ManagedChannel canal = canaux.get(i % nbCanaux);
            pool.submit(() -> {
                ReservationServiceGrpc.ReservationServiceBlockingStub stub =
                        ReservationServiceGrpc.newBlockingStub(canal);
                List<Long> locales = new ArrayList<>(200_000);
                try {
                    depart.await();
                    while (System.currentTimeMillis() < fin) {
                        long debut = System.nanoTime();
                        try {
                            cycle(stub, prefs);
                            locales.add((System.nanoTime() - debut) / 1000);
                            operations.incrementAndGet();
                        } catch (StatusRuntimeException e) {
                            erreurs.incrementAndGet();
                        }
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    latences.add(locales);
                    termine.countDown();
                }
            });
        }

        long t0 = System.nanoTime();
        depart.countDown();
        termine.await(duree + 180, TimeUnit.SECONDS);
        double secondes = (System.nanoTime() - t0) / 1e9;
        pool.shutdownNow();
        canaux.forEach(ManagedChannel::shutdownNow);

        List<Long> toutes = new ArrayList<>();
        latences.forEach(toutes::addAll);
        Collections.sort(toutes);

        long total = operations.get();
        System.out.println(valeur(vus, tailleKb, total, secondes, total / secondes,
                toutes.stream().mapToLong(Long::longValue).average().orElse(0) / 1000.0,
                percentile(toutes, 0.50), percentile(toutes, 0.95), percentile(toutes, 0.99),
                toutes.isEmpty() ? 0 : toutes.get(toutes.size() - 1) / 1000.0,
                erreurs.get(), nbCanaux));
    }

    /** Cycle CRUD identique a rest.js / graphql.js / soap.js. */
    private static void cycle(ReservationServiceGrpc.ReservationServiceBlockingStub s, String prefs) {
        ReservationReply cree = s.create(ReservationRequest.newBuilder()
                .setClientId(1).setChambreId(1)
                .setDateDebut("2026-08-01").setDateFin("2026-08-05")
                .setPreferences(prefs)
                .build());

        s.get(ReservationId.newBuilder().setId(cree.getId()).build());

        s.update(UpdateRequest.newBuilder()
                .setId(cree.getId())
                .setPayload(ReservationRequest.newBuilder()
                        .setClientId(1).setChambreId(1)
                        .setDateDebut("2026-08-02").setDateFin("2026-08-07")
                        .setPreferences(prefs))
                .build());

        s.delete(ReservationId.newBuilder().setId(cree.getId()).build());
    }

    private static double percentile(List<Long> triees, double p) {
        if (triees.isEmpty()) return 0;
        int i = (int) Math.min(triees.size() - 1L, Math.round(p * (triees.size() - 1)));
        return triees.get(i) / 1000.0;
    }

    private static String preferences(int octets) {
        String motif = "Preferences de sejour : chambre calme, etage eleve. ";
        StringBuilder sb = new StringBuilder(octets + motif.length());
        while (sb.length() < octets) sb.append(motif);
        return sb.substring(0, octets);
    }

    private static String valeur(int vus, int taille, long ops, double sec, double rps,
                                 double avg, double p50, double p95, double p99, double max,
                                 long erreurs, int canaux) {
        return String.format(java.util.Locale.US,
            "{\"protocole\":\"gRPC\",\"tailleKb\":%d,\"vus\":%d,\"dureeSec\":%.1f," +
            "\"operations\":%d,\"rps\":%.1f,\"avgMs\":%.2f,\"medMs\":%.2f," +
            "\"p95Ms\":%.2f,\"p99Ms\":%.2f,\"maxMs\":%.2f,\"erreurs\":%d,\"canaux\":%d}",
            taille, vus, sec, ops, rps, avg, p50, p95, p99, max, erreurs, canaux);
    }
}
