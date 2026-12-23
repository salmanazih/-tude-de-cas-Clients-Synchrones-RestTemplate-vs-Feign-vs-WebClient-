package ma.etude.hotel.repository;

import ma.etude.hotel.domain.Client;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClientRepository extends JpaRepository<Client, Long> {
}
