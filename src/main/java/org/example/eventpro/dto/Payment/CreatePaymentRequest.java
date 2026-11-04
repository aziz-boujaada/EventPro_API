package org.example.eventpro.dto.Payment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreatePaymentRequest(
        @NotNull(message = "La réservation est obligatoire")
        @Positive(message = "L'identifiant de la réservation doit être positif")
        Long reservationId,

        @NotBlank(message = "La clé d'idempotence est obligatoire")
        @Size(max = 255, message = "La clé d'idempotence ne doit pas dépasser 255 caractères")
        String idempotencyKey
) {
}
