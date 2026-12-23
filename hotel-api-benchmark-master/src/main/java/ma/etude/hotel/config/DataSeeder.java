package ma.etude.hotel.config;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import ma.etude.hotel.domain.Chambre;
import ma.etude.hotel.domain.Client;
import ma.etude.hotel.domain.Reservation;
import ma.etude.hotel.repository.ChambreRepository;
import ma.etude.hotel.repository.ClientRepository;
import ma.etude.hotel.repository.ReservationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Alimente la base au demarrage.
 *
 * Les identifiants sont FORCES (1..N) pour que les scripts de charge puissent
 * viser les memes entites quel que soit le protocole teste.
 */
@Configuration
public class DataSeeder {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private static final String[] PRENOMS = {"Amine", "Salma", "Youssef", "Nadia", "Karim", "Imane", "Rachid", "Hind"};
    private static final String[] NOMS = {"SAFI", "EL AMRANI", "BENALI", "OUAZZANI", "TAZI", "BERRADA", "IDRISSI"};
    private static final String[] TYPES = {"simple", "double", "suite", "familiale"};

    @Bean
    ApplicationRunner seed(@Value("${benchmark.seed.clients:200}") int nbClients,
                           @Value("${benchmark.seed.chambres:500}") int nbChambres,
                           @Value("${benchmark.seed.reservations:2000}") int nbReservations,
                           ClientRepository clientRepo,
                           ChambreRepository chambreRepo,
                           ReservationRepository reservationRepo) {
        return args -> {
            if (clientRepo.count() > 0) {
                return;
            }
            Random random = new Random(42);

            List<Client> clients = new ArrayList<>(nbClients);
            for (int i = 1; i <= nbClients; i++) {
                clients.add(clientRepo.save(Client.builder()
                        .nom(NOMS[i % NOMS.length])
                        .prenom(PRENOMS[i % PRENOMS.length])
                        .email("client" + i + "@hotel.ma")
                        .telephone(String.format("06%08d", i))
                        .build()));
            }

            List<Chambre> chambres = new ArrayList<>(nbChambres);
            for (int i = 1; i <= nbChambres; i++) {
                chambres.add(chambreRepo.save(Chambre.builder()
                        .type(TYPES[i % TYPES.length])
                        .prix(BigDecimal.valueOf(350 + (i % 12) * 120L))
                        .disponible(i % 5 != 0)
                        .build()));
            }

            LocalDate base = LocalDate.of(2026, 1, 1);
            for (int i = 0; i < nbReservations; i++) {
                int debut = (i % 300) + 1;
                reservationRepo.save(Reservation.builder()
                        .client(clients.get(i % clients.size()))
                        .chambre(chambres.get(i % chambres.size()))
                        .dateDebut(base.plusDays(debut))
                        .dateFin(base.plusDays(debut + 1 + random.nextInt(5)))
                        .preferences("Reservation de demonstration numero " + i)
                        .build());
            }

            log.info("Base initialisee : {} clients, {} chambres, {} reservations",
                    clientRepo.count(), chambreRepo.count(), reservationRepo.count());
        };
    }
}
