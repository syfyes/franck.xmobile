package edu.ju.stock3d.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonView;
import edu.ju.stock3d.view.AppUserView;
import edu.ju.stock3d.view.MouvementView;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
public class AppUser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @JsonView(AppUserView.class)
    protected Integer id;

    @Column(nullable = false, unique = true)
    @JsonView({AppUserView.class, MouvementView.class})
    protected String email;

    /** Hash BCrypt, jamais renvoyé par l'API */
    @JsonIgnore
    @Column(nullable = false)
    protected String password;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @JsonView(AppUserView.class)
    protected Role role = Role.OPERATEUR;
}
