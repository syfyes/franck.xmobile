package edu.ju.stock3d.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/** Erreur métier renvoyée au client avec un statut HTTP et un message lisible. */
@Getter
public class ApiException extends RuntimeException {

    protected final HttpStatus status;

    /** Identifiant optionnel (ex : la référence déjà existante) */
    protected final Integer id;

    public ApiException(HttpStatus status, String message) {
        this(status, message, null);
    }

    public ApiException(HttpStatus status, String message, Integer id) {
        super(message);
        this.status = status;
        this.id = id;
    }

    public static ApiException introuvable(String quoi) {
        return new ApiException(HttpStatus.NOT_FOUND, quoi + " introuvable");
    }
}
