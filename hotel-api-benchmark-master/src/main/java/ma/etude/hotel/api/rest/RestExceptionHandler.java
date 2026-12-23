package ma.etude.hotel.api.rest;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

import ma.etude.hotel.service.ReservationIntrouvableException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(basePackages = "ma.etude.hotel.api.rest")
public class RestExceptionHandler {

    @ExceptionHandler(ReservationIntrouvableException.class)
    public ResponseEntity<Map<String, Object>> notFound(ReservationIntrouvableException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(corps(HttpStatus.NOT_FOUND, ex.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> badRequest(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(corps(HttpStatus.BAD_REQUEST, ex.getMessage()));
    }

    private Map<String, Object> corps(HttpStatus statut, String message) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("timestamp", OffsetDateTime.now().toString());
        map.put("status", statut.value());
        map.put("error", message);
        return map;
    }
}
