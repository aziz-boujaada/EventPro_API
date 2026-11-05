package org.example.eventpro.Service;

import org.example.eventpro.Domain.Payment;
import org.example.eventpro.Domain.Refund;
import org.example.eventpro.Domain.Reservation;
import org.example.eventpro.Enums.PaymentStatus;
import org.example.eventpro.Enums.RefundStatus;
import org.example.eventpro.Enums.ReservationStatus;
import org.example.eventpro.Exception.InvalidValueException;
import org.example.eventpro.Exception.ResourceNotFoundException;
import org.example.eventpro.Repository.PaymentRepository;
import org.example.eventpro.Repository.RefundRepository;
import org.example.eventpro.Repository.ReservationRepository;
import org.example.eventpro.dto.Refund.CreateRefundRequest;
import org.example.eventpro.dto.Refund.RefundResponseDto;
import org.example.eventpro.mapper.RefundMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Service
public class RefundService {

    private final RefundRepository refundRepository;
    private final PaymentRepository paymentRepository;
    private final ReservationRepository reservationRepository;
    private final RefundMapper refundMapper;

    public RefundService(
            RefundRepository refundRepository,
            PaymentRepository paymentRepository,
            ReservationRepository reservationRepository,
            RefundMapper refundMapper
    ) {
        this.refundRepository = refundRepository;
        this.paymentRepository = paymentRepository;
        this.reservationRepository = reservationRepository;
        this.refundMapper = refundMapper;
    }

    @Transactional
    public RefundResponseDto create(CreateRefundRequest request) {
        Payment payment = getPayment(request.paymentId());

        validatePaymentRefundable(payment);
        validateRefundAmount(payment, request.amount());

        Refund refund = refundMapper.toEntity(request);
        refund.setPayment(payment);
        refund.setRequestDate(Instant.now());
        refund.setStatus(RefundStatus.PENDING);

        return refundMapper.toResponse(refundRepository.save(refund));
    }

    @Transactional(readOnly = true)
    public RefundResponseDto findById(Long id) {
        return refundMapper.toResponse(getRefund(id));
    }

    @Transactional(readOnly = true)
    public List<RefundResponseDto> findAll() {
        return refundRepository.findAll().stream()
                .map(refundMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RefundResponseDto> findByPaymentId(Long paymentId) {
        getPayment(paymentId);
        return refundRepository.findByPaymentId(paymentId).stream()
                .map(refundMapper::toResponse)
                .toList();
    }

    @Transactional
    public RefundResponseDto updateStatus(Long id, RefundStatus status) {
        Refund refund = getRefund(id);

        if (refund.getStatus() != RefundStatus.PENDING) {
            throw new InvalidValueException("only a pending refund can change status");
        }

        if (status == RefundStatus.PENDING) {
            throw new InvalidValueException("refund status must be APPROVED or REJECTED");
        }

        refund.setStatus(status);
        Refund savedRefund = refundRepository.save(refund);

        if (status == RefundStatus.APPROVED) {
            markReservationAsRefundedIfFullyRefunded(savedRefund.getPayment());
        }

        return refundMapper.toResponse(savedRefund);
    }

    @Transactional
    public void delete(Long id) {
        Refund refund = getRefund(id);

        if (refund.getStatus() != RefundStatus.PENDING) {
            throw new InvalidValueException("only a pending refund can be deleted");
        }

        refundRepository.delete(refund);
    }

    private void validatePaymentRefundable(Payment payment) {
        if (payment.getStatus() != PaymentStatus.SUCCESS) {
            throw new InvalidValueException("only a successful payment can be refunded");
        }

        if (payment.getAmount() == null || payment.getAmount().signum() <= 0) {
            throw new InvalidValueException("payment amount is invalid");
        }
    }

    private void validateRefundAmount(Payment payment, BigDecimal amount) {
        BigDecimal alreadyRequested = refundRepository.findByPaymentId(payment.getId()).stream()
                .filter(refund -> refund.getStatus() != RefundStatus.REJECTED)
                .map(Refund::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal remainingRefundable = payment.getAmount().subtract(alreadyRequested);

        if (amount.compareTo(remainingRefundable) > 0) {
            throw new InvalidValueException(
                    "refund amount exceeds the remaining refundable amount"
            );
        }
    }

    private void markReservationAsRefundedIfFullyRefunded(Payment payment) {
        BigDecimal approvedAmount = refundRepository.findByPaymentId(payment.getId()).stream()
                .filter(refund -> refund.getStatus() == RefundStatus.APPROVED)
                .map(Refund::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (approvedAmount.compareTo(payment.getAmount()) < 0) {
            return;
        }

        Reservation reservation = payment.getReservation();
        reservation.setStatus(ReservationStatus.REFUNDED);
        reservationRepository.save(reservation);
    }

    private Refund getRefund(Long id) {
        return refundRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Refund not found"));
    }

    private Payment getPayment(Long id) {
        return paymentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found"));
    }
}
