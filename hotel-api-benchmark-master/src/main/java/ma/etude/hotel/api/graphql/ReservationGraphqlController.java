package ma.etude.hotel.api.graphql;

import java.util.List;

import lombok.RequiredArgsConstructor;
import ma.etude.hotel.dto.ReservationDto;
import ma.etude.hotel.dto.ReservationRequest;
import ma.etude.hotel.service.ReservationService;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

/**
 * Protocole 3 : GraphQL.
 * Memes 4 operations, mais le client choisit les champs retournes
 * (interet mesure : un "petit" message peut etre plus petit qu'en REST).
 */
@Controller
@RequiredArgsConstructor
public class ReservationGraphqlController {

    private final ReservationService service;

    @QueryMapping
    public List<ReservationDto> reservations() {
        return service.findAll();
    }

    @QueryMapping
    public ReservationDto reservation(@Argument Long id) {
        return service.findById(id);
    }

    @QueryMapping
    public List<ReservationDto> reservationsByClient(@Argument Long clientId) {
        return service.findByClient(clientId);
    }

    @QueryMapping
    public long reservationCount() {
        return service.count();
    }

    @MutationMapping
    public ReservationDto createReservation(@Argument("input") ReservationInput input) {
        return service.create(input.toDto());
    }

    @MutationMapping
    public ReservationDto updateReservation(@Argument Long id, @Argument("input") ReservationInput input) {
        return service.update(id, input.toDto());
    }

    @MutationMapping
    public boolean deleteReservation(@Argument Long id) {
        service.delete(id);
        return true;
    }

    /** Le type GraphQL "ReservationInput" est mappe sur ce record. */
    public record ReservationInput(Long clientId, Long chambreId, String dateDebut,
                                   String dateFin, String preferences) {
        public ReservationRequest toDto() {
            return ReservationRequest.builder()
                    .clientId(clientId)
                    .chambreId(chambreId)
                    .dateDebut(dateDebut == null || dateDebut.isBlank() ? null : java.time.LocalDate.parse(dateDebut))
                    .dateFin(dateFin == null || dateFin.isBlank() ? null : java.time.LocalDate.parse(dateFin))
                    .preferences(preferences)
                    .build();
        }
    }
}
