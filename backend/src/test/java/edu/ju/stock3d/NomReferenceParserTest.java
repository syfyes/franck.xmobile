package edu.ju.stock3d;

import edu.ju.stock3d.dto.NomReferenceAnalyse;
import edu.ju.stock3d.exception.ApiException;
import edu.ju.stock3d.service.NomReferenceParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

/** Tests unitaires du découpage des noms de boîtes (sans Spring, sans base). */
class NomReferenceParserTest {

    private final NomReferenceParser parser = new NomReferenceParser();

    @Test
    void analyse_premierExempleDuCahierDesCharges() {
        NomReferenceAnalyse r = parser.analyser("piece GROSCLIENT - 12457 modèle 789 v1.2547 0.08mm ABS 2026-01-24");

        assertEquals("GROSCLIENT", r.client());
        assertEquals("12457", r.numero());
        assertEquals("789", r.modele());
        assertEquals("1.2547", r.version());
        assertEquals(0, new BigDecimal("0.08").compareTo(r.coucheMm()));
        assertEquals("ABS", r.materiau());
        assertEquals(LocalDate.of(2026, 1, 24), r.dateImpression());
    }

    @Test
    void analyse_secondExemple_seuleLaVersionEtLeNumeroChangent() {
        NomReferenceAnalyse r = parser.analyser("piece GROSCLIENT - 14457 modèle 789 v1.78 0.08mm ABS 2026-01-24");

        assertEquals("14457", r.numero());
        assertEquals("1.78", r.version());
        assertEquals("789", r.modele());
    }

    @Test
    void analyse_tolereLesVariantesDeSaisie() {
        // accents, majuscules, espaces multiples, virgule décimale, client en plusieurs mots
        NomReferenceAnalyse r = parser.analyser("  Pièce   atelier martin - 88 MODELE A7 v3.1 0,16 mm tpu 2026-03-01 ");

        assertEquals("ATELIER MARTIN", r.client());
        assertEquals("A7", r.modele());
        assertEquals(0, new BigDecimal("0.16").compareTo(r.coucheMm()));
        assertEquals("TPU", r.materiau());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            "boite a chaussure 12",
            "piece GROSCLIENT - 12457 modèle 789 v1.2547 0.08mm 2026-01-24",      // matériau manquant
            "piece GROSCLIENT - 12457 modèle 789 1.2547 0.08mm ABS 2026-01-24",   // pas de 'v'
            "piece GROSCLIENT - ABC modèle 789 v1.2547 0.08mm ABS 2026-01-24",    // numéro non numérique
            "piece GROSCLIENT - 12457 modèle 789 v1.2547 0.08mm ABS 24/01/2026",  // mauvais format de date
    })
    void analyse_refuseLesNomsNonConformes(String nom) {
        ApiException e = assertThrows(ApiException.class, () -> parser.analyser(nom));
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
    }

    @Test
    void analyse_refuseUneDateImpossible() {
        ApiException e = assertThrows(ApiException.class,
                () -> parser.analyser("piece GROSCLIENT - 12457 modèle 789 v1.2547 0.08mm ABS 2026-13-45"));
        assertEquals(HttpStatus.BAD_REQUEST, e.getStatus());
    }

    @Test
    void formater_produitUnNomCanonique() {
        String nom = parser.formater(" grosclient ", "12457", "789", "1.2547",
                new BigDecimal("0.080"), "abs", LocalDate.of(2026, 1, 24));

        assertEquals("piece GROSCLIENT - 12457 modèle 789 v1.2547 0.08mm ABS 2026-01-24", nom);
    }

    @Test
    void formater_puisAnalyser_redonneLesMemesChamps() {
        NomReferenceAnalyse origine = parser.analyser("piece PETITCLIENT - 301 modèle 12 v1.0 0.2mm PLA 2026-02-10");
        String nom = parser.formater(origine.client(), origine.numero(), origine.modele(), origine.version(),
                origine.coucheMm(), origine.materiau(), origine.dateImpression());

        assertEquals(origine, parser.analyser(nom));
    }
}
