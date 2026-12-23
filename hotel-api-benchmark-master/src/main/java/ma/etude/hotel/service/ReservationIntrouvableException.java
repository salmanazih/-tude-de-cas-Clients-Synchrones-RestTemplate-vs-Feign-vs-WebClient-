package ma.etude.hotel.service;

public class ReservationIntrouvableException extends RuntimeException {

    public ReservationIntrouvableException(Long id) {
        super("Reservation introuvable : " + id);
    }
}
