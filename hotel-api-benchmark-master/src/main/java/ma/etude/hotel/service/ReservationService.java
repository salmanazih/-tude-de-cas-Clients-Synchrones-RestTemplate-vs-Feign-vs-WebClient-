package ma.etude.hotel.service;

import java.util.List;

import lombok.RequiredArgsConstructor;
import ma.etude.hotel.domain.Chambre;
import ma.etude.hotel.domain.Client;
import ma.etude.hotel.domain.Reservation;
import ma.etude.hotel.dto.ReservationDto;
import ma.etude.hotel.dto.ReservationRequest;
import ma.etude.hotel.repository.ChambreRepository;
import ma.etude.hotel.repository.ClientRepository;
import ma.etude.hotel.repository.ReservationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * UN SEUL service metier pour les 4 protocoles.
 *
 * C'est le point critique de cette etude : si chaque protocole avait sa propre
 * couche d'acces aux donnees, on comparerait des implementations differentes,
 * pas des protocoles. Ici seule la (de)serialisation change.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class ReservationService {

    private final ReservationRepository reservations;
    private final ClientRepository clients;
    private final ChambreRepository chambres;

    @Transactional(readOnly = true)
    public List<ReservationDto> findAll() {
        return reservations.findAll().stream().map(ReservationService::toDto).toList();
    }

    @Transactional(readOnly = true)
    public ReservationDto findById(Long id) {
        return reservations.findById(id)
                .map(ReservationService::toDto)
                .orElseThrow(() -> new ReservationIntrouvableException(id));
    }

    @Transactional(readOnly = true)
    public List<ReservationDto> findByClient(Long clientId) {
        return reservations.findByClientId(clientId).stream().map(ReservationService::toDto).toList();
    }

    public ReservationDto create(ReservationRequest req) {
        Client client = clients.findById(req.getClientId())
                .orElseThrow(() -> new IllegalArgumentException("Client inconnu : " + req.getClientId()));
        Chambre chambre = chambres.findById(req.getChambreId())
                .orElseThrow(() -> new IllegalArgumentException("Chambre inconnue : " + req.getChambreId()));

        validerDates(req);

        Reservation reservation = Reservation.builder()
                .client(client)
                .chambre(chambre)
                .dateDebut(req.getDateDebut())
                .dateFin(req.getDateFin())
                .preferences(req.getPreferences())
                .build();

        return toDto(reservations.save(reservation));
    }

    public ReservationDto update(Long id, ReservationRequest req) {
        Reservation reservation = reservations.findById(id)
                .orElseThrow(() -> new ReservationIntrouvableException(id));

        if (req.getClientId() != null) {
            reservation.setClient(clients.findById(req.getClientId())
                    .orElseThrow(() -> new IllegalArgumentException("Client inconnu : " + req.getClientId())));
        }
        if (req.getChambreId() != null) {
            reservation.setChambre(chambres.findById(req.getChambreId())
                    .orElseThrow(() -> new IllegalArgumentException("Chambre inconnue : " + req.getChambreId())));
        }
        if (req.getDateDebut() != null) {
            reservation.setDateDebut(req.getDateDebut());
        }
        if (req.getDateFin() != null) {
            reservation.setDateFin(req.getDateFin());
        }
        if (req.getPreferences() != null) {
            reservation.setPreferences(req.getPreferences());
        }
        validerDates(reservation);
        return toDto(reservations.save(reservation));
    }

    public void delete(Long id) {
        if (!reservations.existsById(id)) {
            throw new ReservationIntrouvableException(id);
        }
        reservations.deleteById(id);
    }

    public long count() {
        return reservations.count();
    }

    private static void validerDates(ReservationRequest req) {
        if (req.getDateDebut() != null && req.getDateFin() != null
                && req.getDateFin().isBefore(req.getDateDebut())) {
            throw new IllegalArgumentException("dateFin anterieure a dateDebut");
        }
    }

    private static void validerDates(Reservation r) {
        if (r.getDateFin().isBefore(r.getDateDebut())) {
            throw new IllegalArgumentException("dateFin anterieure a dateDebut");
        }
    }

    public static ReservationDto toDto(Reservation r) {
        return ReservationDto.builder()
                .id(r.getId())
                .clientId(r.getClient().getId())
                .clientNom(r.getClient().getNom())
                .clientPrenom(r.getClient().getPrenom())
                .chambreId(r.getChambre().getId())
                .chambreType(r.getChambre().getType())
                .dateDebut(r.getDateDebut())
                .dateFin(r.getDateFin())
                .preferences(r.getPreferences())
                .build();
    }
}
