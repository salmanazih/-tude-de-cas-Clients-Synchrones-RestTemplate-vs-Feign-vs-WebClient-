package ma.etude.hotel.api.rest;

import java.net.URI;
import java.util.List;

import lombok.RequiredArgsConstructor;
import ma.etude.hotel.dto.ReservationDto;
import ma.etude.hotel.dto.ReservationRequest;
import ma.etude.hotel.service.ReservationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Protocole 1 : REST/JSON (Spring Web).
 * 4 operations du sujet : creer, consulter, modifier, supprimer.
 * L'identifiant est renvoye dans Location pour rester conforme a HTTP.
 */
@RestController
@RequestMapping("/api/v1/reservations")
@RequiredArgsConstructor
public class ReservationRestController {

    private final ReservationService service;

    @GetMapping
    public List<ReservationDto> findAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public ReservationDto findById(@PathVariable Long id) {
        return service.findById(id);
    }

    @GetMapping("/client/{clientId}")
    public List<ReservationDto> findByClient(@PathVariable Long clientId) {
        return service.findByClient(clientId);
    }

    @PostMapping
    public ResponseEntity<ReservationDto> create(@RequestBody ReservationRequest request) {
        ReservationDto cree = service.create(request);
        return ResponseEntity.created(URI.create("/api/v1/reservations/" + cree.getId())).body(cree);
    }

    @PutMapping("/{id}")
    public ReservationDto update(@PathVariable Long id, @RequestBody ReservationRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
