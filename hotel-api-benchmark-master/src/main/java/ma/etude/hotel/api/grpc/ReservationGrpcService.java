package ma.etude.hotel.api.grpc;

import java.time.LocalDate;
import java.util.List;

import io.grpc.stub.StreamObserver;
import lombok.RequiredArgsConstructor;
import ma.etude.hotel.dto.ReservationDto;

import ma.etude.hotel.grpc.ClientId;
import ma.etude.hotel.grpc.Empty;
import ma.etude.hotel.grpc.ReservationId;
import ma.etude.hotel.grpc.ReservationList;
import ma.etude.hotel.grpc.ReservationReply;
import ma.etude.hotel.grpc.ReservationRequest;
import ma.etude.hotel.grpc.ReservationServiceGrpc;
import ma.etude.hotel.grpc.StatsReply;
import ma.etude.hotel.grpc.UpdateRequest;
import ma.etude.hotel.service.ReservationService;
import net.devh.boot.grpc.server.service.GrpcService;

/**
 * Protocole 4 : gRPC.
 * La couche metier est identique aux autres protocoles : seule la conversion
 * proto <-> DTO est ajoutee.
 */
@GrpcService
@RequiredArgsConstructor
public class ReservationGrpcService extends ReservationServiceGrpc.ReservationServiceImplBase {

    private final ReservationService service;

    @Override
    public void create(ReservationRequest request, StreamObserver<ReservationReply> observer) {
        try {
            observer.onNext(toProto(service.create(toDto(request))));
            observer.onCompleted();
        } catch (RuntimeException e) {
            observer.onError(e);
        }
    }

    @Override
    public void get(ReservationId request, StreamObserver<ReservationReply> observer) {
        try {
            observer.onNext(toProto(service.findById(request.getId())));
            observer.onCompleted();
        } catch (RuntimeException e) {
            observer.onError(e);
        }
    }

    @Override
    public void listByClient(ClientId request, StreamObserver<ReservationList> observer) {
        observer.onNext(liste(service.findByClient(request.getClientId())));
        observer.onCompleted();
    }

    @Override
    public void listAll(Empty request, StreamObserver<ReservationList> observer) {
        observer.onNext(liste(service.findAll()));
        observer.onCompleted();
    }

    @Override
    public void update(UpdateRequest request, StreamObserver<ReservationReply> observer) {
        try {
            observer.onNext(toProto(service.update(request.getId(), toDto(request.getPayload()))));
            observer.onCompleted();
        } catch (RuntimeException e) {
            observer.onError(e);
        }
    }

    @Override
    public void delete(ReservationId request, StreamObserver<Empty> observer) {
        try {
            service.delete(request.getId());
            observer.onNext(Empty.getDefaultInstance());
            observer.onCompleted();
        } catch (RuntimeException e) {
            observer.onError(e);
        }
    }

    @Override
    public void count(Empty request, StreamObserver<StatsReply> observer) {
        observer.onNext(StatsReply.newBuilder().setCount(service.count()).build());
        observer.onCompleted();
    }

    private static ReservationList liste(List<ReservationDto> dtos) {
        ReservationList.Builder builder = ReservationList.newBuilder();
        dtos.forEach(dto -> builder.addReservations(toProto(dto)));
        return builder.build();
    }

    private static ma.etude.hotel.dto.ReservationRequest toDto(ReservationRequest proto) {
        return ma.etude.hotel.dto.ReservationRequest.builder()
                .clientId(proto.getClientId())
                .chambreId(proto.getChambreId())
                .dateDebut(parse(proto.getDateDebut()))
                .dateFin(parse(proto.getDateFin()))
                .preferences(proto.getPreferences())
                .build();
    }

    private static LocalDate parse(String valeur) {
        return valeur == null || valeur.isBlank() ? null : LocalDate.parse(valeur);
    }

    private static ReservationReply toProto(ReservationDto dto) {
        return ReservationReply.newBuilder()
                .setId(dto.getId() == null ? 0 : dto.getId())
                .setClientId(dto.getClientId() == null ? 0 : dto.getClientId())
                .setClientNom(nullSafe(dto.getClientNom()))
                .setClientPrenom(nullSafe(dto.getClientPrenom()))
                .setChambreId(dto.getChambreId() == null ? 0 : dto.getChambreId())
                .setChambreType(nullSafe(dto.getChambreType()))
                .setDateDebut(dto.getDateDebut() == null ? "" : dto.getDateDebut().toString())
                .setDateFin(dto.getDateFin() == null ? "" : dto.getDateFin().toString())
                .setPreferences(nullSafe(dto.getPreferences()))
                .build();
    }

    private static String nullSafe(String valeur) {
        return valeur == null ? "" : valeur;
    }
}
