package ma.etude.hotel.dto;

import java.time.LocalDate;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Representaton neutre, convertible vers REST/SOAP/GraphQL/gRPC. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReservationDto {
    private Long id;
    private Long clientId;
    private String clientNom;
    private String clientPrenom;
    private Long chambreId;
    private String chambreType;
    private LocalDate dateDebut;
    private LocalDate dateFin;
    private String preferences;
}
