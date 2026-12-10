package edu.ju.stock3d.model;

import com.fasterxml.jackson.annotation.JsonView;
import edu.ju.stock3d.view.ReferenceView;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Une référence = une boîte physique contenant des pièces identiques.
 * Le nom complet historique est conservé, mais découpé en champs
 * pour permettre la recherche et le filtrage.
 */
@Getter
@Setter
@Entity
@Table(indexes = {
        @Index(columnList = "modele"),
        @Index(columnList = "materiau")
})
public class Reference {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @JsonView(ReferenceView.class)
    protected Integer id;

    /** Ex : "piece GROSCLIENT - 12457 modèle 789 v1.2547 0.08mm ABS 2026-01-24" */
    @Column(nullable = false, unique = true)
    @JsonView(ReferenceView.class)
    protected String nomComplet;

    @ManyToOne(optional = false)
    @JsonView(ReferenceView.class)
    protected Client client;

    @Column(nullable = false)
    @JsonView(ReferenceView.class)
    protected String numero;

    @Column(nullable = false)
    @JsonView(ReferenceView.class)
    protected String modele;

    @Column(nullable = false)
    @JsonView(ReferenceView.class)
    protected String version;

    /** Hauteur de couche d'impression en mm */
    @Column(nullable = false, precision = 5, scale = 3)
    @JsonView(ReferenceView.class)
    protected BigDecimal coucheMm;

    @Column(nullable = false)
    @JsonView(ReferenceView.class)
    protected String materiau;

    @Column(nullable = false)
    @JsonView(ReferenceView.class)
    protected LocalDate dateImpression;

    /** Nombre de pièces actuellement dans la boîte (jamais négatif) */
    @Column(nullable = false)
    @JsonView(ReferenceView.class)
    protected int quantite = 0;

    /** Où se trouve la boîte (ex : "Étagère B - niveau 3") */
    @JsonView(ReferenceView.class)
    protected String emplacement;

    /** Contenu du QR code collé sur la boîte (identifiant opaque, non devinable) */
    @Column(nullable = false, unique = true, updatable = false)
    @JsonView(ReferenceView.class)
    protected String codeQr = UUID.randomUUID().toString();

    @Column(nullable = false, updatable = false)
    @JsonView(ReferenceView.class)
    protected LocalDateTime dateCreation = LocalDateTime.now();

    @JsonView(ReferenceView.class)
    protected LocalDateTime dateDernierMouvement;
}
