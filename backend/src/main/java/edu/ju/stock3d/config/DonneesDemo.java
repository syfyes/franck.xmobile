package edu.ju.stock3d.config;

import edu.ju.stock3d.dao.AppUserDao;
import edu.ju.stock3d.dao.ReferenceDao;
import edu.ju.stock3d.dto.ReferenceCreationDto;
import edu.ju.stock3d.model.AppUser;
import edu.ju.stock3d.model.Role;
import edu.ju.stock3d.service.ReferenceService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Insère des comptes et des références de démonstration au premier démarrage (base vide). */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class DonneesDemo implements CommandLineRunner {

    protected final AppUserDao appUserDao;
    protected final ReferenceDao referenceDao;
    protected final ReferenceService referenceService;
    protected final PasswordEncoder passwordEncoder;

    @Value("${app.seed.admin-password:Admin123!}")
    protected String adminPassword;

    @Value("${app.seed.operateur-password:Operateur123!}")
    protected String operateurPassword;

    @Override
    public void run(String... args) {
        if (appUserDao.count() == 0) {
            creerUtilisateur("admin@stock3d.local", adminPassword, Role.ADMIN);
            creerUtilisateur("operateur@stock3d.local", operateurPassword, Role.OPERATEUR);
        }

        if (referenceDao.count() == 0) {
            AppUser admin = appUserDao.findByEmail("admin@stock3d.local").orElseThrow();
            // Les deux exemples du cahier des charges + quelques autres
            creer(admin, "GROSCLIENT", "12457", "789", "1.2547", "0.08", "ABS", "2026-01-24", 3, "Étagère A - niveau 1");
            creer(admin, "GROSCLIENT", "14457", "789", "1.78", "0.08", "ABS", "2026-01-24", 1, "Étagère A - niveau 1");
            creer(admin, "GROSCLIENT", "14460", "790", "2.0", "0.12", "PETG", "2026-02-03", 0, "Étagère A - niveau 2");
            creer(admin, "PETITCLIENT", "301", "12", "1.0", "0.2", "PLA", "2026-02-10", 5, "Étagère B - niveau 1");
            creer(admin, "ATELIER MARTIN", "88", "A7", "3.1", "0.16", "TPU", "2026-03-01", 2, "Bac C3");
        }
    }

    private void creerUtilisateur(String email, String password, Role role) {
        AppUser user = new AppUser();
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(password));
        user.setRole(role);
        appUserDao.save(user);
    }

    private void creer(AppUser auteur, String client, String numero, String modele, String version,
                       String couche, String materiau, String date, int quantite, String emplacement) {
        referenceService.creer(new ReferenceCreationDto(client, numero, modele, version,
                new BigDecimal(couche), materiau, LocalDate.parse(date), quantite, emplacement), auteur);
    }
}
