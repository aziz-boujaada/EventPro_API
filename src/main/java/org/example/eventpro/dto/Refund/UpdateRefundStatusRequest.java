package org.example.eventpro.dto.Refund;

import jakarta.validation.constraints.NotNull;
import org.example.eventpro.Enums.RefundStatus;

public record UpdateRefundStatusRequest(
        @NotNull(message = "Le statut du remboursement est obligatoire")
        RefundStatus status
) {
}
