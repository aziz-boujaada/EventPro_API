package org.example.eventpro.Service;

import org.example.eventpro.Domain.Payment;
import org.example.eventpro.Domain.Refund;
import org.example.eventpro.Domain.Reservation;
import org.example.eventpro.Enums.PaymentStatus;
import org.example.eventpro.Enums.RefundStatus;
import org.example.eventpro.Enums.ReservationStatus;
import org.example.eventpro.Exception.InvalidValueException;
import org.example.eventpro.Repository.PaymentRepository;
import org.example.eventpro.Repository.RefundRepository;
import org.example.eventpro.Repository.ReservationRepository;
import org.example.eventpro.dto.Refund.CreateRefundRequest;
import org.example.eventpro.dto.Refund.RefundResponseDto;
import org.example.eventpro.mapper.RefundMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RefundServiceTest {
    @Mock RefundRepository refundRepository;
    @Mock PaymentRepository paymentRepository;
    @Mock ReservationRepository reservationRepository;
    @Mock RefundMapper refundMapper;
    @InjectMocks RefundService service;

    @Test
    void createsPendingRefundForSuccessfulPayment() {
        Payment payment = payment();
        CreateRefundRequest request = new CreateRefundRequest(6L, new BigDecimal("25.00"), "duplicate");
        Refund refund = new Refund();
        refund.setAmount(request.amount());
        RefundResponseDto expected = new RefundResponseDto(9L, 6L, request.amount(), "duplicate", null, RefundStatus.PENDING);
        when(paymentRepository.findById(6L)).thenReturn(Optional.of(payment));
        when(refundRepository.findByPaymentId(6L)).thenReturn(List.of());
        when(refundMapper.toEntity(request)).thenReturn(refund);
        when(refundRepository.save(refund)).thenReturn(refund);
        when(refundMapper.toResponse(refund)).thenReturn(expected);

        assertSame(expected, service.create(request));
        assertSame(payment, refund.getPayment());
        assertEquals(RefundStatus.PENDING, refund.getStatus());
        assertNotNull(refund.getRequestDate());
    }

    @Test
    void rejectsRefundAboveRemainingAmount() {
        Payment payment = payment();
        Refund prior = new Refund();
        prior.setAmount(new BigDecimal("80.00"));
        prior.setStatus(RefundStatus.PENDING);
        when(paymentRepository.findById(6L)).thenReturn(Optional.of(payment));
        when(refundRepository.findByPaymentId(6L)).thenReturn(List.of(prior));

        assertThrows(InvalidValueException.class, () ->
                service.create(new CreateRefundRequest(6L, new BigDecimal("25.00"), null)));
        verify(refundRepository, never()).save(any());
    }

    @Test
    void approvingFullRefundMarksReservationRefunded() {
        Payment payment = payment();
        Refund refund = new Refund();
        refund.setId(10L);
        refund.setPayment(payment);
        refund.setAmount(new BigDecimal("100.00"));
        refund.setStatus(RefundStatus.PENDING);
        RefundResponseDto expected = new RefundResponseDto(10L, 6L, refund.getAmount(), null, null, RefundStatus.APPROVED);
        when(refundRepository.findById(10L)).thenReturn(Optional.of(refund));
        when(refundRepository.save(refund)).thenReturn(refund);
        when(refundRepository.findByPaymentId(6L)).thenReturn(List.of(refund));
        when(refundMapper.toResponse(refund)).thenReturn(expected);

        assertSame(expected, service.updateStatus(10L, RefundStatus.APPROVED));
        assertEquals(ReservationStatus.REFUNDED, payment.getReservation().getStatus());
        verify(reservationRepository).save(payment.getReservation());
    }

    private static Payment payment() {
        Reservation reservation = new Reservation();
        reservation.setId(3L);
        reservation.setStatus(ReservationStatus.CONFIRMED);
        Payment payment = new Payment();
        payment.setId(6L);
        payment.setAmount(new BigDecimal("100.00"));
        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setReservation(reservation);
        return payment;
    }
}
