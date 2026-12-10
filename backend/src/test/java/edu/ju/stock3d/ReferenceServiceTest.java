package edu.ju.stock3d;

import edu.ju.stock3d.dao.AppUserDao;
import edu.ju.stock3d.dto.MouvementDto;
import edu.ju.stock3d.dto.ReferenceCreationDto;
import edu.ju.stock3d.exception.ApiException;
import edu.ju.stock3d.model.AppUser;
import edu.ju.stock3d.model.Mouvement;
import edu.ju.stock3d.model.Reference;
import edu.ju.stock3d.model.TypeMouvement;
import edu.ju.stock3d.service.ReferenceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Règles métier du stock, testées avec une vraie base (H2).
 * Chaque test est annulé (rollback) à la fin : les tests sont indépendants.
 */
@SpringBootTest
@Transactional
class ReferenceServiceTest {

    @Autowired
    ReferenceService referenceService;

    @Autowired
    AppUserDao appUserDao;

    AppUser operateur;

    @BeforeEach
    void setUp() {
        operateur = appUserDao.findByEmail("operateur@stock3d.local").orElseThrow();
    }

    private Reference creer(String numero, int quantite) {
        return referenceService.creer(new ReferenceCreationDto("Client Test", numero, "42", "1.0",
                new BigDecimal("0.1"), "pla", LocalDate.of(2026, 1, 1), quantite, "Bac T1"), operateur);
    }

    @Test
    void creation_genereLeNomNormaliseEtUnCodeQr() {
        Reference r = creer("1001", 0);

        assertEquals("piece CLIENT TEST - 1001 modèle 42 v1.0 0.1mm PLA 2026-01-01", r.getNomComplet());
        assertEquals("PLA", r.getMateriau());
        assertNotNull(r.getCodeQr());
        assertEquals(0, r.getQuantite());
    }

    @Test
    void creation_avecQuantite_enregistreUneEntreeDansLHistorique() {
        Reference r = creer("1002", 4);

        List<Mouvement> historique = referenceService.historique(r.getId());
        assertEquals(1, historique.size());
        assertEquals(TypeMouvement.ENTREE, historique.get(0).getType());
        assertEquals(4, historique.get(0).getQuantite());
        assertEquals("operateur@stock3d.local", historique.get(0).getAuteur().getEmail());
    }

    @Test
    void creation_doublon_estRefuseeEtIndiqueLaBoiteExistante() {
        Reference existante = creer("1003", 1);

        ApiException e = assertThrows(ApiException.class, () -> creer("1003", 2));

        assertEquals(HttpStatus.CONFLICT, e.getStatus());
        assertEquals(existante.getId(), e.getId());
    }

    @Test
    void entreesEtSorties_mettentAJourLeStock() {
        Reference r = creer("1004", 2);

        referenceService.mouvement(r.getId(), new MouvementDto(TypeMouvement.ENTREE, 5, null), operateur);
        Reference apres = referenceService.mouvement(r.getId(), new MouvementDto(TypeMouvement.SORTIE, 3, "Livraison"), operateur);

        assertEquals(4, apres.getQuantite());
        assertNotNull(apres.getDateDernierMouvement());
        Mouvement dernier = referenceService.historique(r.getId()).get(0);
        assertEquals(4, dernier.getQuantiteApres());
    }

    @Test
    void sortie_superieureAuStock_estRefusee_etLeStockNeChangePas() {
        Reference r = creer("1005", 2);

        ApiException e = assertThrows(ApiException.class,
                () -> referenceService.mouvement(r.getId(), new MouvementDto(TypeMouvement.SORTIE, 3, null), operateur));

        assertEquals(HttpStatus.CONFLICT, e.getStatus());
        assertEquals(2, referenceService.lire(r.getId()).getQuantite());
    }

    @Test
    void sortie_deToutLeStock_estAutorisee() {
        Reference r = creer("1006", 2);

        Reference apres = referenceService.mouvement(r.getId(), new MouvementDto(TypeMouvement.SORTIE, 2, null), operateur);

        assertEquals(0, apres.getQuantite());
    }

    @Test
    void recherche_parPlusieursMots() {
        // Données de démo : deux boîtes du modèle 789, versions 1.2547 et 1.78
        List<Reference> resultats = referenceService.rechercher("789 v1.78", null, null, null);

        assertEquals(1, resultats.size());
        assertEquals("14457", resultats.get(0).getNumero());
    }

    @Test
    void recherche_parClientMateriauEtStock() {
        assertEquals(3, referenceService.rechercher(null, "grosclient", null, null).size());
        assertEquals(2, referenceService.rechercher(null, "GROSCLIENT", "abs", null).size());
        // la boîte PETG de GROSCLIENT est vide
        assertEquals(2, referenceService.rechercher(null, "GROSCLIENT", null, true).size());
    }

    @Test
    void recherche_lesCaracteresSpeciauxNeSontPasDesJokers() {
        assertTrue(referenceService.rechercher("%", null, null, null).isEmpty());
        assertTrue(referenceService.rechercher("_", null, null, null).isEmpty());
    }

    @Test
    void lecture_referenceInconnue_renvoie404() {
        ApiException e = assertThrows(ApiException.class, () -> referenceService.lire(999999));
        assertEquals(HttpStatus.NOT_FOUND, e.getStatus());
    }
}
