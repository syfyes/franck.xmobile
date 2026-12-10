package edu.ju.stock3d.controller;

import com.fasterxml.jackson.annotation.JsonView;
import edu.ju.stock3d.dto.*;
import edu.ju.stock3d.model.Mouvement;
import edu.ju.stock3d.model.Reference;
import edu.ju.stock3d.security.AppUserDetails;
import edu.ju.stock3d.security.IsAdmin;
import edu.ju.stock3d.security.IsUser;
import edu.ju.stock3d.service.NomReferenceParser;
import edu.ju.stock3d.service.ReferenceService;
import edu.ju.stock3d.view.MouvementView;
import edu.ju.stock3d.view.ReferenceView;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("reference")
@IsUser
public class ReferenceController {

    protected final ReferenceService referenceService;
    protected final NomReferenceParser parser;

    /** Ex : GET /reference?texte=789 v1.78&client=GROSCLIENT&materiau=ABS&enStock=true */
    @GetMapping
    @JsonView(ReferenceView.class)
    public List<Reference> search(@RequestParam(required = false) String texte,
                                  @RequestParam(required = false) String client,
                                  @RequestParam(required = false) String materiau,
                                  @RequestParam(required = false) Boolean enStock) {
        return referenceService.rechercher(texte, client, materiau, enStock);
    }

    @GetMapping("/materiaux")
    public List<String> materiaux() {
        return referenceService.materiaux();
    }

    @GetMapping("/{id}")
    @JsonView(ReferenceView.class)
    public Reference read(@PathVariable int id) {
        return referenceService.lire(id);
    }

    /** Appelé après le scan du QR code collé sur la boîte */
    @GetMapping("/qr/{code}")
    @JsonView(ReferenceView.class)
    public Reference readByQr(@PathVariable String code) {
        return referenceService.lireParQr(code);
    }

    /** Découpe un nom de boîte existant pour pré-remplir le formulaire de création */
    @PostMapping("/analyse")
    public NomReferenceAnalyse analyse(@Valid @RequestBody AnalyseNomDto dto) {
        return parser.analyser(dto.nom());
    }

    @PostMapping
    @JsonView(ReferenceView.class)
    public ResponseEntity<Reference> create(@Valid @RequestBody ReferenceCreationDto dto,
                                            @AuthenticationPrincipal AppUserDetails principal) {
        return new ResponseEntity<>(referenceService.creer(dto, principal.getUser()), HttpStatus.CREATED);
    }

    @PostMapping("/{id}/mouvement")
    @JsonView(ReferenceView.class)
    public Reference mouvement(@PathVariable int id, @Valid @RequestBody MouvementDto dto,
                               @AuthenticationPrincipal AppUserDetails principal) {
        return referenceService.mouvement(id, dto, principal.getUser());
    }

    @GetMapping("/{id}/mouvement")
    @JsonView(MouvementView.class)
    public List<Mouvement> historique(@PathVariable int id) {
        return referenceService.historique(id);
    }

    @PutMapping("/{id}/emplacement")
    @JsonView(ReferenceView.class)
    public Reference emplacement(@PathVariable int id, @Valid @RequestBody EmplacementDto dto) {
        return referenceService.changerEmplacement(id, dto.emplacement());
    }

    @DeleteMapping("/{id}")
    @IsAdmin
    public ResponseEntity<Void> delete(@PathVariable int id) {
        referenceService.supprimer(id);
        return ResponseEntity.noContent().build();
    }
}
