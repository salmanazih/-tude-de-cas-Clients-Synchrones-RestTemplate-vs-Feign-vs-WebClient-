import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import ma.etude.hotel.grpc.ReservationId;
import ma.etude.hotel.grpc.ReservationServiceGrpc;

import java.util.concurrent.atomic.AtomicLong;

/** Sonde : une seule operation (GET) pour isoler le cout du protocole. */
public class GrpcProbe {
    public static void main(String[] a) throws Exception {
        int vus = Integer.parseInt(a[0]);
        int sec = Integer.parseInt(a[1]);
        ManagedChannel ch = ManagedChannelBuilder.forAddress("localhost", 9090)
                .usePlaintext().build();
        ReservationServiceGrpc.ReservationServiceBlockingStub st =
                ReservationServiceGrpc.newBlockingStub(ch);
        ReservationId id = ReservationId.newBuilder().setId(1).build();

        for (int i = 0; i < 200; i++) st.get(id);

        AtomicLong ops = new AtomicLong();
        AtomicLong err = new AtomicLong();
        long end = System.currentTimeMillis() + sec * 1000L;
        Thread[] ts = new Thread[vus];
        for (int i = 0; i < vus; i++) {
            ts[i] = new Thread(() -> {
                while (System.currentTimeMillis() < end) {
                    try {
                        st.get(id);
                        ops.incrementAndGet();
                    } catch (RuntimeException e) {
                        err.incrementAndGet();
                    }
                }
            });
            ts[i].start();
        }
        for (Thread t : ts) t.join();
        ch.shutdownNow();
        System.out.println("VUs=" + vus + " GET/s=" + (ops.get() / (double) sec) + " err=" + err.get());
    }
}
