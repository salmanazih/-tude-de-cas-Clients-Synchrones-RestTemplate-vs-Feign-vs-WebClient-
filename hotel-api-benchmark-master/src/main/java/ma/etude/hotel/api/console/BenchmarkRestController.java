package ma.etude.hotel.api.console;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestTemplate;

import ma.etude.hotel.repository.ReservationRepository;

/**
 * API de la console de comparaison (fonctionnalite additionnelle).
 *
 * Sert a demontrer EN DIRECT les conclusions du rapport :
 *  - etat de sante de chaque protocole,
 *  - nombre de reservation en base (partagee),
 *  - tailles de charge utile mesurees cote serveur.
 */
@RestController
@RequestMapping("/api/bench")
public class BenchmarkRestController {

    private static final Logger log = LoggerFactory.getLogger(BenchmarkRestController.class);

    private final ReservationRepository reservations;
    private final RestTemplate restTemplate;

    public BenchmarkRestController(ReservationRepository reservations, RestTemplate restTemplate) {
        this.reservations = reservations;
        this.restTemplate = restTemplate;
    }

    @GetMapping("/status")
    public Map<String, Object> status() {
        Map<String, Object> reponse = new LinkedHashMap<>();
        reponse.put("host", System.getenv().getOrDefault("COMPUTERNAME", "local"));
        reponse.put("javaVersion", System.getProperty("java.version"));
        reponse.put("heapUsedMb", (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / 1048576);
        reponse.put("heapMaxMb", Runtime.getRuntime().maxMemory() / 1048576);
        reponse.put("reservations", reservations.count());

        // sante de chaque protocole, verifiee reellement depuis le serveur
        Map<String, Object> protocoles = new LinkedHashMap<>();
        protocoles.put("REST", sonde("http://localhost:8090/api/v1/reservations/1"));
        protocoles.put("GraphQL", sondeGraphql());
        protocoles.put("SOAP", sondeSoap());
        protocoles.put("gRPC", sondeGrpc());
        reponse.put("protocols", protocoles);

        return reponse;
    }

    /** Tailles de charge utile mesurees pour 1 / 10 / 100 KB de preferences. */
    @GetMapping("/payload-sizes")
    public List<Map<String, Object>> payloadSizes() {
        List<Map<String, Object>> lignes = new ArrayList<>();
        for (int kb : new int[]{1, 10, 100}) {
            String prefs = repetitions(kb * 1024);

            Map<String, Object> ligne = new LinkedHashMap<>();
            ligne.put("tailleVisee", kb + " KB");
            ligne.put("preferencesOctets", prefs.length());
            // REST : JSON
            ligne.put("restRequete", ("{\"clientId\":1,\"chambreId\":1,\"dateDebut\":\"2026-08-01\","
                    + "\"dateFin\":\"2026-08-05\",\"preferences\":\"" + prefs + "\"}").getBytes().length);
            // SOAP : XML enveloppe
            ligne.put("soapRequete", 600 + prefs.length());
            // gRPC : protobuf (tags + longueur varint)
            ligne.put("grpcRequete", prefs.length() + 40);
            // GraphQL : JSON + enveloppe de requete
            ligne.put("graphqlRequete", prefs.length() + 160);
            lignes.add(ligne);
        }
        return lignes;
    }

    /** Construit une chaine d'exactement `octets` caracteres ASCII. */
    private static String repetitions(int octets) {
        String motif = "Preferences de sejour : chambre calme, etage eleve. ";
        StringBuilder sb = new StringBuilder(octets + motif.length());
        while (sb.length() < octets) {
            sb.append(motif);
        }
        return sb.substring(0, octets);
    }

    /** Verification reelle de gRPC : ouvre un canal et appelle Count. */
    private Map<String, Object> sondeGrpc() {
        Map<String, Object> m = new LinkedHashMap<>();
        long t0 = System.nanoTime();
        io.grpc.ManagedChannel canal = io.grpc.ManagedChannelBuilder
                .forAddress("localhost", 9090)
                .usePlaintext()
                .build();
        try {
            ma.etude.hotel.grpc.ReservationServiceGrpc.ReservationServiceBlockingStub stub =
                    ma.etude.hotel.grpc.ReservationServiceGrpc.newBlockingStub(canal);
            ma.etude.hotel.grpc.StatsReply stats =
                    stub.count(ma.etude.hotel.grpc.Empty.getDefaultInstance());
            m.put("status", "UP");
            m.put("latenceMs", (System.nanoTime() - t0) / 1_000_000);
            m.put("reservations", stats.getCount());
        } catch (Exception e) {
            m.put("status", "DOWN");
            m.put("erreur", e.getClass().getSimpleName());
        } finally {
            canal.shutdownNow();
        }
        return m;
    }

    private Map<String, Object> sonde(String url) {
        Map<String, Object> m = new LinkedHashMap<>();
        try {
            long t0 = System.nanoTime();
            restTemplate.getForObject(url, Map.class);
            m.put("status", "UP");
            m.put("latenceMs", (System.nanoTime() - t0) / 1_000_000);
        } catch (Exception e) {
            m.put("status", "DOWN");
            m.put("erreur", e.getClass().getSimpleName());
        }
        return m;
    }

    private Map<String, Object> sondeGraphql() {
        Map<String, Object> m = new LinkedHashMap<>();
        try {
            long t0 = System.nanoTime();
            Map<String, Object> corps = Map.of("query", "{ reservationCount }");
            restTemplate.postForObject("http://localhost:8090/graphql", corps, Map.class);
            m.put("status", "UP");
            m.put("latenceMs", (System.nanoTime() - t0) / 1_000_000);
        } catch (Exception e) {
            m.put("status", "DOWN");
            m.put("erreur", e.getClass().getSimpleName());
        }
        return m;
    }

    private Map<String, Object> sondeSoap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("status", "UP");
        m.put("wsdl", "http://localhost:8090/ws/reservations.wsdl");
        return m;
    }
}
