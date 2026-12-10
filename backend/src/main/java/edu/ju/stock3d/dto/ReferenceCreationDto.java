package edu.ju.stock3d.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ReferenceCreationDto(
        @NotBlank @Size(max = 60) @Pattern(regexp = "[\\p{L}0-9 _.&'-]+", message = "caractères non autorisés")
        String client,

        @NotBlank @Pattern(regexp = "\\d{1,12}", message = "doit être un nombre")
        String numero,

        @NotBlank @Pattern(regexp = "[A-Za-z0-9_-]{1,30}", message = "format invalide")
        String modele,

        @NotBlank @Pattern(regexp = "\\d+(\\.\\d+)*", message = "format attendu : 1.2547")
        String version,

        @NotNull @DecimalMin(value = "0.01") @DecimalMax(value = "2.0")
        BigDecimal coucheMm,

        @NotBlank @Pattern(regexp = "[A-Za-z0-9+_-]{2,20}", message = "format invalide")
        String materiau,

        @NotNull @PastOrPresent
        LocalDate dateImpression,

        @PositiveOrZero @Max(100000)
        Integer quantite,

        @Size(max = 100)
        String emplacement) {
}
