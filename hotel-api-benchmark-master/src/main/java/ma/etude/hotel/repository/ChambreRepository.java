package ma.etude.hotel.repository;

import ma.etude.hotel.domain.Chambre;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChambreRepository extends JpaRepository<Chambre, Long> {
}
