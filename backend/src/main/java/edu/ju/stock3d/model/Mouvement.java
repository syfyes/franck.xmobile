package edu.ju.stock3d.model;

import com.fasterxml.jackson.annotation.JsonView;
import edu.ju.stock3d.view.MouvementView;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** Historique : qui a ajouté / retiré combien de pièces, et quand. */
@Getter
@Setter
@Entity
public class Mouvement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @JsonView(MouvementView.class)
    protected Integer id;

    @ManyToOne(optional = false)
    protected Reference reference;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @JsonView(MouvementView.class)
    protected TypeMouvement type;

    @Column(nullable = false)
    @JsonView(MouvementView.class)
    protected int quantite;

    /** Stock de la boîte après ce mouvement */
    @Column(nullable = false)
    @JsonView(MouvementView.class)
    protected int quantiteApres;

    @Column(nullable = false)
    @JsonView(MouvementView.class)
    protected LocalDateTime date = LocalDateTime.now();

    @ManyToOne(optional = false)
    @JsonView(MouvementView.class)
    protected AppUser auteur;

    @JsonView(MouvementView.class)
    protected String commentaire;
}
