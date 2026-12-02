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

    @Test
    void rejectsRefundForUnsuccessfulPaymentAndRefundsThatExceedRemainingAmount() {
        Payment payment = payment(); payment.setStatus(PaymentStatus.PENDING);
        when(paymentRepository.findById(6L)).thenReturn(Optional.of(payment));
        assertThrows(InvalidValueException.class, () -> service.create(
                new CreateRefundRequest(6L, BigDecimal.TEN, null)));

        payment.setStatus(PaymentStatus.SUCCESS);
        Refund rejected = new Refund(); rejected.setAmount(new BigDecimal("80.00"));
        rejected.setStatus(RefundStatus.REJECTED);
        when(refundRepository.findByPaymentId(6L)).thenReturn(List.of(rejected));
        Refund newRefund = new Refund();
        RefundResponseDto response = new RefundResponseDto(11L, 6L, new BigDecimal("100.00"), null,
                null, RefundStatus.PENDING);
        CreateRefundRequest request = new CreateRefundRequest(6L, new BigDecimal("100.00"), null);
        when(refundMapper.toEntity(request)).thenReturn(newRefund);
        when(refundRepository.save(newRefund)).thenReturn(newRefund);
        when(refundMapper.toResponse(newRefund)).thenReturn(response);
        assertSame(response, service.create(request));
        assertSame(payment, newRefund.getPayment());
    }

    @Test
    void listsFindsAndDeletesPendingRefundsAndRejectsInvalidTransitions() {
        Refund pending = new Refund(); pending.setStatus(RefundStatus.PENDING);
        RefundResponseDto response = new RefundResponseDto(12L, 6L, BigDecimal.TEN, null, null,
                RefundStatus.PENDING);
        when(refundRepository.findById(12L)).thenReturn(Optional.of(pending));
        when(refundRepository.findAll()).thenReturn(List.of(pending));
        when(paymentRepository.findById(6L)).thenReturn(Optional.of(payment()));
        when(refundRepository.findByPaymentId(6L)).thenReturn(List.of(pending));
        when(refundMapper.toResponse(pending)).thenReturn(response);
        assertSame(response, service.findById(12L));
        assertEquals(List.of(response), service.findAll());
        assertEquals(List.of(response), service.findByPaymentId(6L));
        service.delete(12L);
        verify(refundRepository).delete(pending);

        assertThrows(InvalidValueException.class, () -> service.updateStatus(12L, RefundStatus.PENDING));
        pending.setStatus(RefundStatus.APPROVED);
        assertThrows(InvalidValueException.class, () -> service.updateStatus(12L, RefundStatus.REJECTED));
        assertThrows(InvalidValueException.class, () -> service.delete(12L));
        when(refundRepository.findById(99L)).thenReturn(Optional.empty());
        when(paymentRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.findById(99L));
        assertThrows(ResourceNotFoundException.class, () -> service.findByPaymentId(99L));
        assertThrows(ResourceNotFoundException.class, () -> service.delete(99L));
    }

    @Test
    void partialApprovalDoesNotMarkReservationRefunded() {
        Payment payment = payment();
        Refund refund = new Refund(); refund.setPayment(payment); refund.setAmount(new BigDecimal("40.00"));
        refund.setStatus(RefundStatus.PENDING);
        when(refundRepository.findById(13L)).thenReturn(Optional.of(refund));
        when(refundRepository.save(refund)).thenReturn(refund);
        when(refundRepository.findByPaymentId(6L)).thenReturn(List.of(refund));
        when(refundMapper.toResponse(refund)).thenReturn(new RefundResponseDto(13L, 6L, refund.getAmount(),
                null, null, RefundStatus.APPROVED));

        service.updateStatus(13L, RefundStatus.APPROVED);
        assertEquals(ReservationStatus.CONFIRMED, payment.getReservation().getStatus());
        verify(reservationRepository, never()).save(any());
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
