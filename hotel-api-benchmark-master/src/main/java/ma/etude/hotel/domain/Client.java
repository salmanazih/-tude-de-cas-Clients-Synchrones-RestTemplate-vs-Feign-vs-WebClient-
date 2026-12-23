package ma.etude.hotel.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Client de l'hotel (etape 7 de l'enonce).
 * Le meme modele sert aux 4 protocoles : c'est la condition d'equite.
 */
@Entity
@Table(name = "client", indexes = @Index(name = "idx_client_email", columnList = "email"))
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Client {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(nullable = false, length = 80)
    private String nom;

    @NotBlank
    @Column(nullable = false, length = 80)
    private String prenom;

    @Email
    @Column(length = 160)
    private String email;

    @Column(length = 30)
    private String telephone;
}
