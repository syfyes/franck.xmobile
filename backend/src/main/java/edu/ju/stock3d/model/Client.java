package edu.ju.stock3d.model;

import com.fasterxml.jackson.annotation.JsonView;
import edu.ju.stock3d.view.ReferenceView;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
public class Client {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @JsonView(ReferenceView.class)
    protected Integer id;

    /** Nom normalisé en majuscules (ex : GROSCLIENT) */
    @Column(nullable = false, unique = true)
    @JsonView(ReferenceView.class)
    protected String nom;
}
