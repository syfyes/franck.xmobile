package edu.ju.stock3d.service;

import edu.ju.stock3d.dto.NomReferenceAnalyse;
import edu.ju.stock3d.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Découpe le nom écrit sur les boîtes en champs structurés, et inversement
 * reconstruit un nom normalisé à partir des champs.
 *
 * Format : "piece {CLIENT} - {numero} modèle {modele} v{version} {couche}mm {MATERIAU} {aaaa-mm-jj}"
 * Ex     : "piece GROSCLIENT - 12457 modèle 789 v1.2547 0.08mm ABS 2026-01-24"
 */
@Component
public class NomReferenceParser {

    private static final Pattern FORMAT = Pattern.compile(
            "^pi[eè]ce\\s+(?<client>.+?)\\s+-\\s+(?<numero>\\d+)"
                    + "\\s+mod[eè]le\\s+(?<modele>[A-Za-z0-9_-]+)"
                    + "\\s+v(?<version>\\d+(?:\\.\\d+)*)"
                    + "\\s+(?<couche>\\d+(?:[.,]\\d+)?)\\s*mm"
                    + "\\s+(?<materiau>[A-Za-z0-9+_-]+)"
                    + "\\s+(?<date>\\d{4}-\\d{2}-\\d{2})$",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

    public NomReferenceAnalyse analyser(String nom) {
        if (nom == null) {
            throw invalide();
        }
        String normalise = nom.trim().replaceAll("\\s+", " ");
        Matcher m = FORMAT.matcher(normalise);
        if (!m.matches()) {
            throw invalide();
        }

        LocalDate date;
        try {
            date = LocalDate.parse(m.group("date"));
        } catch (DateTimeParseException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Date invalide dans le nom : " + m.group("date"));
        }

        return new NomReferenceAnalyse(
                normaliserClient(m.group("client")),
                m.group("numero"),
                m.group("modele"),
                m.group("version"),
                new BigDecimal(m.group("couche").replace(',', '.')),
                m.group("materiau").toUpperCase(Locale.ROOT),
                date);
    }

    /** Nom canonique : deux saisies équivalentes donnent toujours le même nom (détection des doublons). */
    public String formater(String client, String numero, String modele, String version,
                           BigDecimal coucheMm, String materiau, LocalDate dateImpression) {
        return "piece " + normaliserClient(client)
                + " - " + numero.trim()
                + " modèle " + modele.trim()
                + " v" + version.trim()
                + " " + coucheMm.stripTrailingZeros().toPlainString() + "mm"
                + " " + materiau.trim().toUpperCase(Locale.ROOT)
                + " " + dateImpression;
    }

    public String normaliserClient(String client) {
        return client.trim().replaceAll("\\s+", " ").toUpperCase(Locale.ROOT);
    }

    private ApiException invalide() {
        return new ApiException(HttpStatus.BAD_REQUEST,
                "Nom non reconnu. Format attendu : piece CLIENT - 12457 modèle 789 v1.2 0.08mm ABS 2026-01-24");
    }
}
