package ma.etude.hotel.domain;

import java.time.LocalDate;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Reservation = le coeur du cas d'etude.
 * "preferences" peut contenir un texte long : c'est lui qui fait grossir le message
 * (1 KB / 10 KB / 100 KB demandes a l'etape 4).
 */
@Entity
@Table(name = "reservation", indexes = {
        @Index(name = "idx_res_client", columnList = "client_id"),
        @Index(name = "idx_res_chambre", columnList = "chambre_id")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id", nullable = false)
    private Client client;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "chambre_id", nullable = false)
    private Chambre chambre;

    @Column(name = "date_debut", nullable = false)
    private LocalDate dateDebut;

    @Column(name = "date_fin", nullable = false)
    private LocalDate dateFin;

    @Lob
    @Column(columnDefinition = "CLOB")
    private String preferences;
}
