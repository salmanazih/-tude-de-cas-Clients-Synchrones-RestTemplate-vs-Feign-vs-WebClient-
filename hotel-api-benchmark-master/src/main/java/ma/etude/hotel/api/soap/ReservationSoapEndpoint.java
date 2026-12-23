package ma.etude.hotel.api.soap;

import java.time.LocalDate;
import java.util.List;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;
import lombok.RequiredArgsConstructor;
import ma.etude.hotel.dto.ReservationDto;
import ma.etude.hotel.dto.ReservationRequest;
import ma.etude.hotel.service.ReservationService;
import org.springframework.ws.server.endpoint.annotation.Endpoint;
import org.springframework.ws.server.endpoint.annotation.PayloadRoot;
import org.springframework.ws.server.endpoint.annotation.RequestPayload;
import org.springframework.ws.server.endpoint.annotation.ResponsePayload;

/**
 * Protocole 2 : SOAP 1.1 (XML enveloppe, WSDL genere dynamiquement).
 *
 * Le mode "payload" de Spring WS evite le marshalling JAXB des requetes :
 * on decode le XML a la main. C'est pedagogique (on voit la taille reelle du
 * message) et cela evite de maintenir un schema XSD pour un TP.
 * Les reponses, elles, sont bien serialisees en XML via JAXB.
 */
@Endpoint
@RequiredArgsConstructor
public class ReservationSoapEndpoint {

    private static final String NAMESPACE = "http://etude.ma/hotel/soap";

    private final ReservationService service;

    @PayloadRoot(namespace = NAMESPACE, localPart = "CreateReservationRequest")
    @ResponsePayload
    public ReservationResponse create(@RequestPayload CreateReservationRequest body) {
        return wrap(service.create(body.toDto()));
    }

    @PayloadRoot(namespace = NAMESPACE, localPart = "GetReservationRequest")
    @ResponsePayload
    public ReservationResponse get(@RequestPayload GetReservationRequest body) {
        return wrap(service.findById(body.id));
    }

    @PayloadRoot(namespace = NAMESPACE, localPart = "ListReservationsRequest")
    @ResponsePayload
    public ReservationListResponse list(@RequestPayload ListReservationsRequest body) {
        List<ReservationDto> dtos = body.clientId == null
                ? service.findAll()
                : service.findByClient(body.clientId);
        ReservationListResponse reponse = new ReservationListResponse();
        dtos.forEach(dto -> reponse.reservations.add(toPayload(dto)));
        return reponse;
    }

    @PayloadRoot(namespace = NAMESPACE, localPart = "UpdateReservationRequest")
    @ResponsePayload
    public ReservationResponse update(@RequestPayload UpdateReservationRequest body) {
        return wrap(service.update(body.id, body.toDto()));
    }

    @PayloadRoot(namespace = NAMESPACE, localPart = "DeleteReservationRequest")
    @ResponsePayload
    public AcknowledgeResponse delete(@RequestPayload DeleteReservationRequest body) {
        service.delete(body.id);
        AcknowledgeResponse ack = new AcknowledgeResponse();
        ack.success = true;
        ack.count = service.count();
        return ack;
    }

    private static ReservationResponse wrap(ReservationDto dto) {
        ReservationResponse reponse = new ReservationResponse();
        reponse.reservation = toPayload(dto);
        return reponse;
    }

    private static ReservationPayload toPayload(ReservationDto dto) {
        ReservationPayload payload = new ReservationPayload();
        payload.id = dto.getId();
        payload.clientId = dto.getClientId();
        payload.clientNom = dto.getClientNom();
        payload.clientPrenom = dto.getClientPrenom();
        payload.chambreId = dto.getChambreId();
        payload.chambreType = dto.getChambreType();
        payload.dateDebut = dto.getDateDebut() == null ? null : dto.getDateDebut().toString();
        payload.dateFin = dto.getDateFin() == null ? null : dto.getDateFin().toString();
        payload.preferences = dto.getPreferences();
        return payload;
    }

    // ------------------------------------------------------------------ types XML
    @XmlRootElement(name = "CreateReservationRequest", namespace = NAMESPACE)
    @XmlAccessorType(XmlAccessType.FIELD)
    public static class CreateReservationRequest {
        @XmlElement(namespace = NAMESPACE) public Long clientId;
        @XmlElement(namespace = NAMESPACE) public Long chambreId;
        @XmlElement(namespace = NAMESPACE) public String dateDebut;
        @XmlElement(namespace = NAMESPACE) public String dateFin;
        @XmlElement(namespace = NAMESPACE) public String preferences;

        public ReservationRequest toDto() {
            return ReservationRequest.builder()
                    .clientId(clientId)
                    .chambreId(chambreId)
                    .dateDebut(parse(dateDebut))
                    .dateFin(parse(dateFin))
                    .preferences(preferences)
                    .build();
        }
    }

    @XmlRootElement(name = "UpdateReservationRequest", namespace = NAMESPACE)
    @XmlAccessorType(XmlAccessType.FIELD)
    public static class UpdateReservationRequest {
        @XmlElement(namespace = NAMESPACE) public Long id;
        @XmlElement(namespace = NAMESPACE) public Long clientId;
        @XmlElement(namespace = NAMESPACE) public Long chambreId;
        @XmlElement(namespace = NAMESPACE) public String dateDebut;
        @XmlElement(namespace = NAMESPACE) public String dateFin;
        @XmlElement(namespace = NAMESPACE) public String preferences;

        public ReservationRequest toDto() {
            return ReservationRequest.builder()
                    .clientId(clientId)
                    .chambreId(chambreId)
                    .dateDebut(parse(dateDebut))
                    .dateFin(parse(dateFin))
                    .preferences(preferences)
                    .build();
        }
    }

    @XmlRootElement(name = "GetReservationRequest", namespace = NAMESPACE)
    @XmlAccessorType(XmlAccessType.FIELD)
    public static class GetReservationRequest {
        @XmlElement(namespace = NAMESPACE) public Long id;
    }

    @XmlRootElement(name = "DeleteReservationRequest", namespace = NAMESPACE)
    @XmlAccessorType(XmlAccessType.FIELD)
    public static class DeleteReservationRequest {
        @XmlElement(namespace = NAMESPACE) public Long id;
    }

    @XmlRootElement(name = "ListReservationsRequest", namespace = NAMESPACE)
    @XmlAccessorType(XmlAccessType.FIELD)
    public static class ListReservationsRequest {
        @XmlElement(namespace = NAMESPACE) public Long clientId;
    }

    @XmlRootElement(name = "ReservationResponse", namespace = NAMESPACE)
    @XmlAccessorType(XmlAccessType.FIELD)
    public static class ReservationResponse {
        @XmlElement(namespace = NAMESPACE) public ReservationPayload reservation;
    }

    @XmlRootElement(name = "ReservationListResponse", namespace = NAMESPACE)
    @XmlAccessorType(XmlAccessType.FIELD)
    public static class ReservationListResponse {
        @XmlElement(name = "reservation", namespace = NAMESPACE)
        public List<ReservationPayload> reservations = new java.util.ArrayList<>();
    }

    @XmlRootElement(name = "AcknowledgeResponse", namespace = NAMESPACE)
    @XmlAccessorType(XmlAccessType.FIELD)
    public static class AcknowledgeResponse {
        @XmlElement(namespace = NAMESPACE) public boolean success;
        @XmlElement(namespace = NAMESPACE) public long count;
    }

    @XmlType(namespace = NAMESPACE)
    @XmlAccessorType(XmlAccessType.FIELD)
    public static class ReservationPayload {
        @XmlElement(namespace = NAMESPACE) public Long id;
        @XmlElement(namespace = NAMESPACE) public Long clientId;
        @XmlElement(namespace = NAMESPACE) public String clientNom;
        @XmlElement(namespace = NAMESPACE) public String clientPrenom;
        @XmlElement(namespace = NAMESPACE) public Long chambreId;
        @XmlElement(namespace = NAMESPACE) public String chambreType;
        @XmlElement(namespace = NAMESPACE) public String dateDebut;
        @XmlElement(namespace = NAMESPACE) public String dateFin;
        @XmlElement(namespace = NAMESPACE) public String preferences;

        public void setPreferences(String v) { this.preferences = v; }
        public String getPreferences() { return preferences; }
    }

    private static LocalDate parse(String valeur) {
        return valeur == null || valeur.isBlank() ? null : LocalDate.parse(valeur);
    }
}
