import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.StatusRuntimeException;
import ma.etude.hotel.grpc.ClientId;
import ma.etude.hotel.grpc.Empty;
import ma.etude.hotel.grpc.ReservationId;
import ma.etude.hotel.grpc.ReservationList;
import ma.etude.hotel.grpc.ReservationReply;
import ma.etude.hotel.grpc.ReservationRequest;
import ma.etude.hotel.grpc.ReservationServiceGrpc;
import ma.etude.hotel.grpc.StatsReply;

/** Client de fumee : valide les 4 operations du sujet via gRPC. */
public class SmokeGrpc {

    public static void main(String[] args) {
        ManagedChannel channel = ManagedChannelBuilder.forAddress("localhost", 9090)
                .usePlaintext()
                .build();
        ReservationServiceGrpc.ReservationServiceBlockingStub stub =
                ReservationServiceGrpc.newBlockingStub(channel);

        try {
            long t0 = System.nanoTime();
            ReservationReply cree = stub.create(ReservationRequest.newBuilder()
                    .setClientId(5)
                    .setChambreId(5)
                    .setDateDebut("2026-06-01")
                    .setDateFin("2026-06-05")
                    .setPreferences("gRPC smoke test")
                    .build());
            System.out.printf("CREATE   ok  id=%d client=%s %s  (%d octets, %.1f ms)%n",
                    cree.getId(), cree.getClientNom(), cree.getClientPrenom(),
                    cree.getSerializedSize(), (System.nanoTime() - t0) / 1e6);

            t0 = System.nanoTime();
            ReservationReply lu = stub.get(ReservationId.newBuilder().setId(cree.getId()).build());
            System.out.printf("GET      ok  dateFin=%s  (%d octets, %.1f ms)%n",
                    lu.getDateFin(), lu.getSerializedSize(), (System.nanoTime() - t0) / 1e6);

            t0 = System.nanoTime();
            ReservationReply maj = stub.update(ma.etude.hotel.grpc.UpdateRequest.newBuilder()
                    .setId(cree.getId())
                    .setPayload(ReservationRequest.newBuilder()
                            .setClientId(5).setChambreId(5)
                            .setDateDebut("2026-06-02").setDateFin("2026-06-07")
                            .setPreferences("modifie via gRPC"))
                    .build());
            System.out.printf("UPDATE   ok  dateFin=%s  (%.1f ms)%n",
                    maj.getDateFin(), (System.nanoTime() - t0) / 1e6);

            t0 = System.nanoTime();
            ReservationList liste = stub.listByClient(ClientId.newBuilder().setClientId(5).build());
            System.out.printf("LIST     ok  %d reservations  (%.1f ms)%n",
                    liste.getReservationsCount(), (System.nanoTime() - t0) / 1e6);

            t0 = System.nanoTime();
            stub.delete(ReservationId.newBuilder().setId(cree.getId()).build());
            System.out.printf("DELETE   ok  (%.1f ms)%n", (System.nanoTime() - t0) / 1e6);

            StatsReply stats = stub.count(Empty.getDefaultInstance());
            System.out.println("COUNT    ok  " + stats.getCount() + " reservations");
            System.out.println();
            System.out.println("gRPC : tous les appels ont reussi");
        } catch (StatusRuntimeException e) {
            System.err.println("ECHEC gRPC : " + e.getStatus());
            e.printStackTrace();
            System.exit(1);
        } finally {
            channel.shutdownNow();
        }
    }
}
