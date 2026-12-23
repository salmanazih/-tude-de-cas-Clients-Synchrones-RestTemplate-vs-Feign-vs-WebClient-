package ma.etude.hotel.repository;

import java.util.List;

import ma.etude.hotel.domain.Reservation;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    /** Evite le probleme N+1 : indispensable pour comparer les protocoles a armes egales. */
    @Override
    @EntityGraph(attributePaths = {"client", "chambre"})
    List<Reservation> findAll();

    @EntityGraph(attributePaths = {"client", "chambre"})
    List<Reservation> findByClientId(Long clientId);
}
