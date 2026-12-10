package edu.ju.stock3d.service;

import edu.ju.stock3d.dao.ClientDao;
import edu.ju.stock3d.dao.MouvementDao;
import edu.ju.stock3d.dao.ReferenceDao;
import edu.ju.stock3d.dto.MouvementDto;
import edu.ju.stock3d.dto.ReferenceCreationDto;
import edu.ju.stock3d.exception.ApiException;
import edu.ju.stock3d.model.*;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class ReferenceService {

    protected final ReferenceDao referenceDao;
    protected final ClientDao clientDao;
    protected final MouvementDao mouvementDao;
    protected final NomReferenceParser parser;

    /**
     * Recherche multi-critères. Le texte est découpé en mots : chaque mot doit
     * apparaître dans le nom (ex : "789 ABS v1.78").
     */
    @Transactional(readOnly = true)
    public List<Reference> rechercher(String texte, String client, String materiau, Boolean enStock) {
        Specification<Reference> spec = (root, query, cb) -> {
            List<Predicate> criteres = new ArrayList<>();
            if (texte != null && !texte.isBlank()) {
                for (String mot : texte.trim().toLowerCase(Locale.ROOT).split("\\s+")) {
                    criteres.add(cb.like(cb.lower(root.get("nomComplet")), "%" + echapperLike(mot) + "%", '\\'));
                }
            }
            if (client != null && !client.isBlank()) {
                criteres.add(cb.equal(root.get("client").get("nom"), parser.normaliserClient(client)));
            }
            if (materiau != null && !materiau.isBlank()) {
                criteres.add(cb.equal(root.get("materiau"), materiau.trim().toUpperCase(Locale.ROOT)));
            }
            if (Boolean.TRUE.equals(enStock)) {
                criteres.add(cb.greaterThan(root.get("quantite"), 0));
            }
            return cb.and(criteres.toArray(new Predicate[0]));
        };
        return referenceDao.findAll(spec, Sort.by(Sort.Direction.DESC, "dateCreation", "id"));
    }

    @Transactional(readOnly = true)
    public Reference lire(int id) {
        return referenceDao.findById(id).orElseThrow(() -> ApiException.introuvable("Référence"));
    }

    @Transactional(readOnly = true)
    public Reference lireParQr(String code) {
        return referenceDao.findByCodeQr(code).orElseThrow(() -> ApiException.introuvable("Référence"));
    }

    @Transactional(readOnly = true)
    public List<Mouvement> historique(int id) {
        return mouvementDao.findByReferenceOrderByDateDesc(lire(id));
    }

    @Transactional(readOnly = true)
    public List<String> materiaux() {
        return referenceDao.findMateriaux();
    }

    @Transactional
    public Reference creer(ReferenceCreationDto dto, AppUser auteur) {
        String nomComplet = parser.formater(dto.client(), dto.numero(), dto.modele(), dto.version(),
                dto.coucheMm(), dto.materiau(), dto.dateImpression());

        // Une même pièce = une seule boîte : on refuse le doublon et on indique la boîte existante
        referenceDao.findByNomComplet(nomComplet).ifPresent(existante -> {
            throw new ApiException(HttpStatus.CONFLICT,
                    "Cette référence existe déjà : ajoutez plutôt du stock à la boîte existante",
                    existante.getId());
        });

        String nomClient = parser.normaliserClient(dto.client());
        Client client = clientDao.findByNom(nomClient).orElseGet(() -> {
            Client nouveau = new Client();
            nouveau.setNom(nomClient);
            return clientDao.save(nouveau);
        });

        Reference reference = new Reference();
        reference.setNomComplet(nomComplet);
        reference.setClient(client);
        reference.setNumero(dto.numero().trim());
        reference.setModele(dto.modele().trim());
        reference.setVersion(dto.version().trim());
        reference.setCoucheMm(dto.coucheMm());
        reference.setMateriau(dto.materiau().trim().toUpperCase(Locale.ROOT));
        reference.setDateImpression(dto.dateImpression());
        reference.setEmplacement(nettoyer(dto.emplacement()));
        referenceDao.save(reference);

        int quantiteInitiale = dto.quantite() == null ? 0 : dto.quantite();
        if (quantiteInitiale > 0) {
            appliquerMouvement(reference, TypeMouvement.ENTREE, quantiteInitiale, "Création de la référence", auteur);
        }
        return reference;
    }

    /** Entrée ou sortie de pièces. Le stock ne peut jamais devenir négatif. */
    @Transactional
    public Reference mouvement(int id, MouvementDto dto, AppUser auteur) {
        Reference reference = referenceDao.findByIdPourMiseAJour(id)
                .orElseThrow(() -> ApiException.introuvable("Référence"));
        appliquerMouvement(reference, dto.type(), dto.quantite(), nettoyer(dto.commentaire()), auteur);
        return reference;
    }

    @Transactional
    public Reference changerEmplacement(int id, String emplacement) {
        Reference reference = lire(id);
        reference.setEmplacement(nettoyer(emplacement));
        return referenceDao.save(reference);
    }

    @Transactional
    public void supprimer(int id) {
        Reference reference = lire(id);
        mouvementDao.deleteByReference(reference);
        referenceDao.delete(reference);
    }

    protected void appliquerMouvement(Reference reference, TypeMouvement type, int quantite,
                                      String commentaire, AppUser auteur) {
        int nouveauStock = type == TypeMouvement.ENTREE
                ? reference.getQuantite() + quantite
                : reference.getQuantite() - quantite;

        if (nouveauStock < 0) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "Stock insuffisant : seulement " + reference.getQuantite() + " pièce(s) dans la boîte");
        }

        LocalDateTime maintenant = LocalDateTime.now();
        reference.setQuantite(nouveauStock);
        reference.setDateDernierMouvement(maintenant);
        referenceDao.save(reference);

        Mouvement mouvement = new Mouvement();
        mouvement.setReference(reference);
        mouvement.setType(type);
        mouvement.setQuantite(quantite);
        mouvement.setQuantiteApres(nouveauStock);
        mouvement.setDate(maintenant);
        mouvement.setAuteur(auteur);
        mouvement.setCommentaire(commentaire);
        mouvementDao.save(mouvement);
    }

    private static String nettoyer(String texte) {
        return texte == null || texte.isBlank() ? null : texte.trim();
    }

    private static String echapperLike(String mot) {
        return mot.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
