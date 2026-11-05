package org.example.eventpro.Controller;

import jakarta.validation.Valid;
import org.example.eventpro.Service.RefundService;
import org.example.eventpro.dto.Refund.CreateRefundRequest;
import org.example.eventpro.dto.Refund.RefundResponseDto;
import org.example.eventpro.dto.Refund.UpdateRefundStatusRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/refunds")
public class RefundController {

    private final RefundService refundService;

    public RefundController(RefundService refundService) {
        this.refundService = refundService;
    }

    @PostMapping
    public ResponseEntity<RefundResponseDto> create(
            @Valid @RequestBody CreateRefundRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(refundService.create(request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<RefundResponseDto> getById(@PathVariable Long id) {
        return ResponseEntity.ok(refundService.findById(id));
    }

    @GetMapping
    public ResponseEntity<List<RefundResponseDto>> getAll() {
        return ResponseEntity.ok(refundService.findAll());
    }

    @GetMapping("/payment/{paymentId}")
    public ResponseEntity<List<RefundResponseDto>> getByPaymentId(
            @PathVariable Long paymentId
    ) {
        return ResponseEntity.ok(refundService.findByPaymentId(paymentId));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<RefundResponseDto> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateRefundStatusRequest request
    ) {
        return ResponseEntity.ok(refundService.updateStatus(id, request.status()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        refundService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
