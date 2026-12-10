package edu.ju.stock3d.service;

import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Protection contre le brute-force : après 5 échecs de connexion sur un même
 * compte, il est bloqué 15 minutes.
 */
@Service
public class LoginAttemptService {

    static final int MAX_ECHECS = 5;
    static final Duration DUREE_BLOCAGE = Duration.ofMinutes(15);

    private record Tentatives(int echecs, Instant bloqueJusqua) {
    }

    private final Map<String, Tentatives> tentatives = new ConcurrentHashMap<>();

    public boolean estBloque(String email) {
        Tentatives t = tentatives.get(email);
        return t != null && t.bloqueJusqua() != null && Instant.now().isBefore(t.bloqueJusqua());
    }

    public void echec(String email) {
        tentatives.compute(email, (cle, t) -> {
            int echecs = (t == null || t.bloqueJusqua() != null ? 0 : t.echecs()) + 1;
            return echecs >= MAX_ECHECS
                    ? new Tentatives(0, Instant.now().plus(DUREE_BLOCAGE))
                    : new Tentatives(echecs, null);
        });
    }

    public void succes(String email) {
        tentatives.remove(email);
    }
}
