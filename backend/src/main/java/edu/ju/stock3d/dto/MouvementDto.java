package edu.ju.stock3d.dto;

import edu.ju.stock3d.model.TypeMouvement;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record MouvementDto(
        @NotNull TypeMouvement type,
        @NotNull @Positive @Max(100000) Integer quantite,
        @Size(max = 255) String commentaire) {
}
