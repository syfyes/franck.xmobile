package edu.ju.stock3d.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AnalyseNomDto(@NotBlank @Size(max = 255) String nom) {
}
