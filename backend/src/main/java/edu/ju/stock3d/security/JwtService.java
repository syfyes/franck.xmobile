package edu.ju.stock3d.security;

import edu.ju.stock3d.model.AppUser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

/** Génère et vérifie les jetons JWT (signés HMAC-SHA256, avec date d'expiration). */
@Service
public class JwtService {

    private final SecretKey cle;
    private final Duration duree;

    public JwtService(@Value("${app.jwt.secret}") String secret,
                      @Value("${app.jwt.expiration-minutes}") long expirationMinutes) {
        // Keys.hmacShaKeyFor refuse une clé de moins de 256 bits
        this.cle = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.duree = Duration.ofMinutes(expirationMinutes);
    }

    public String generer(AppUser user) {
        Instant maintenant = Instant.now();
        return Jwts.builder()
                .subject(user.getEmail())
                .claim("role", user.getRole().name())
                .issuedAt(Date.from(maintenant))
                .expiration(Date.from(maintenant.plus(duree)))
                .signWith(cle)
                .compact();
    }

    /** @return l'email contenu dans le jeton ; lève une exception si signature invalide ou jeton expiré */
    public String extraireEmail(String jwt) {
        return Jwts.parser()
                .verifyWith(cle)
                .build()
                .parseSignedClaims(jwt)
                .getPayload()
                .getSubject();
    }
}
