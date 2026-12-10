package edu.ju.stock3d.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Résultat du découpage d'un nom de boîte en champs structurés. */
public record NomReferenceAnalyse(
        String client,
        String numero,
        String modele,
        String version,
        BigDecimal coucheMm,
        String materiau,
        LocalDate dateImpression) {
}
