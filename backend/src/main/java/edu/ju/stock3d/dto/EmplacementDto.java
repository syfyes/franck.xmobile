package edu.ju.stock3d.dto;

import jakarta.validation.constraints.Size;

public record EmplacementDto(@Size(max = 100) String emplacement) {
}
