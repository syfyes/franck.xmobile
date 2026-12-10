package edu.ju.stock3d;

import edu.ju.stock3d.model.AppUser;
import edu.ju.stock3d.model.Role;
import edu.ju.stock3d.security.JwtService;
import io.jsonwebtoken.ExpiredJwtException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Tests de l'API REST de bout en bout : authentification, droits, validation, règles de stock. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ApiSecuriteTest {

    static final String ADMIN = "admin@stock3d.local";
    static final String OPERATEUR = "operateur@stock3d.local";

    @Autowired
    MockMvc mvc;

    String login(String email, String password) throws Exception {
        String json = mvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        Matcher m = Pattern.compile("\"token\"\\s*:\\s*\"([^\"]+)\"").matcher(json);
        m.find();
        return "Bearer " + m.group(1);
    }

    String admin() throws Exception {
        return login(ADMIN, "Admin123!");
    }

    String operateur() throws Exception {
        return login(OPERATEUR, "Operateur123!");
    }

    // ---------- Authentification ----------

    @Test
    void sansJeton_accesRefuse401() throws Exception {
        mvc.perform(get("/reference")).andExpect(status().isUnauthorized());
    }

    @Test
    void jetonFalsifie_accesRefuse401() throws Exception {
        String jeton = operateur();
        String falsifie = jeton.substring(0, jeton.length() - 3) + "abc";

        mvc.perform(get("/reference").header("Authorization", falsifie))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void jetonExpire_estRejete() {
        JwtService jwtExpire = new JwtService("test-secret-test-secret-test-secret-test-secret-0123456789", -1);
        AppUser user = new AppUser();
        user.setEmail(OPERATEUR);
        user.setRole(Role.OPERATEUR);

        String jeton = jwtExpire.generer(user);

        assertThrows(ExpiredJwtException.class, () -> jwtExpire.extraireEmail(jeton));
    }

    @Test
    void loginMauvaisMotDePasse_401_sansDireSiLeCompteExiste() throws Exception {
        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + ADMIN + "\",\"password\":\"mauvais\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Email ou mot de passe incorrect"));

        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"inconnu@stock3d.local\",\"password\":\"mauvais\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Email ou mot de passe incorrect"));
    }

    @Test
    void login_bloqueApres5Echecs() throws Exception {
        String body = "{\"email\":\"brute-force@stock3d.local\",\"password\":\"x\"}";
        for (int i = 0; i < 5; i++) {
            mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isUnauthorized());
        }
        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void login_renvoieUnJetonEtLeRole_etLeMotDePasseNestJamaisExpose() throws Exception {
        mvc.perform(get("/user/me").header("Authorization", operateur()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(OPERATEUR))
                .andExpect(jsonPath("$.role").value("OPERATEUR"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    // ---------- Droits par rôle ----------

    @Test
    void operateur_nePeutPasSupprimer_403() throws Exception {
        mvc.perform(delete("/reference/1").header("Authorization", operateur()))
                .andExpect(status().isForbidden());
    }

    @Test
    void admin_peutSupprimer_204() throws Exception {
        String jeton = admin();
        mvc.perform(delete("/reference/1").header("Authorization", jeton))
                .andExpect(status().isNoContent());
        mvc.perform(get("/reference/1").header("Authorization", jeton))
                .andExpect(status().isNotFound());
    }

    @Test
    void operateur_nePeutPasCreerDeCompte_403() throws Exception {
        mvc.perform(post("/user").header("Authorization", operateur())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"pirate@stock3d.local\",\"password\":\"12345678\",\"role\":\"ADMIN\"}"))
                .andExpect(status().isForbidden());
    }

    // ---------- Fonctionnalités ----------

    @Test
    void analyseDUnNom_preRemplitLesChamps() throws Exception {
        mvc.perform(post("/reference/analyse").header("Authorization", operateur())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"piece GROSCLIENT - 12457 modèle 789 v1.2547 0.08mm ABS 2026-01-24\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.client").value("GROSCLIENT"))
                .andExpect(jsonPath("$.version").value("1.2547"))
                .andExpect(jsonPath("$.materiau").value("ABS"));
    }

    @Test
    void creation_puisRechercheParQr() throws Exception {
        String jeton = operateur();
        String json = mvc.perform(post("/reference").header("Authorization", jeton)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"client":"NOUVEAU","numero":"5","modele":"X1","version":"1.0","coucheMm":0.2,
                                 "materiau":"PLA","dateImpression":"2026-02-01","quantite":2,"emplacement":"Bac Z"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nomComplet").value("piece NOUVEAU - 5 modèle X1 v1.0 0.2mm PLA 2026-02-01"))
                .andExpect(jsonPath("$.quantite").value(2))
                .andReturn().getResponse().getContentAsString();

        Matcher m = Pattern.compile("\"codeQr\"\\s*:\\s*\"([^\"]+)\"").matcher(json);
        m.find();

        mvc.perform(get("/reference/qr/" + m.group(1)).header("Authorization", jeton))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.client.nom").value("NOUVEAU"));
    }

    @Test
    void creation_donneesInvalides_400AvecDetailParChamp() throws Exception {
        mvc.perform(post("/reference").header("Authorization", operateur())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"client":"","numero":"abc","modele":"789","version":"1.0","coucheMm":-1,
                                 "materiau":"ABS","dateImpression":"2999-01-01","quantite":-5}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.champs.client").exists())
                .andExpect(jsonPath("$.champs.numero").exists())
                .andExpect(jsonPath("$.champs.coucheMm").exists())
                .andExpect(jsonPath("$.champs.dateImpression").exists())
                .andExpect(jsonPath("$.champs.quantite").exists());
    }

    @Test
    void creation_doublon_409AvecIdDeLaBoiteExistante() throws Exception {
        mvc.perform(post("/reference").header("Authorization", operateur())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"client":"grosclient","numero":"12457","modele":"789","version":"1.2547","coucheMm":0.08,
                                 "materiau":"abs","dateImpression":"2026-01-24","quantite":1}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.id").isNumber());
    }

    @Test
    void sortieTropGrande_409() throws Exception {
        // Référence de démo n°1 : 3 pièces en stock
        mvc.perform(post("/reference/1/mouvement").header("Authorization", operateur())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"SORTIE\",\"quantite\":10}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("Stock insuffisant")));
    }

    @Test
    void mouvement_puisHistorique() throws Exception {
        String jeton = operateur();
        mvc.perform(post("/reference/1/mouvement").header("Authorization", jeton)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"SORTIE\",\"quantite\":1,\"commentaire\":\"Livraison client\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantite").value(2));

        mvc.perform(get("/reference/1/mouvement").header("Authorization", jeton))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].type").value("SORTIE"))
                .andExpect(jsonPath("$[0].auteur.email").value(OPERATEUR))
                .andExpect(jsonPath("$[0].auteur.password").doesNotExist());
    }

    @Test
    void recherche_filtreParTexte() throws Exception {
        mvc.perform(get("/reference").param("texte", "789").header("Authorization", operateur()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }
}
