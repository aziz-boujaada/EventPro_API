package org.example.eventpro.Service;

import org.example.eventpro.Domain.Payment;
import org.example.eventpro.Domain.Reservation;
import org.example.eventpro.Enums.PaymentStatus;
import org.example.eventpro.Enums.ReservationStatus;
import org.example.eventpro.Exception.InvalidValueException;
import org.example.eventpro.Repository.PaymentRepository;
import org.example.eventpro.Repository.ReservationRepository;
import org.example.eventpro.dto.Payment.CreatePaymentRequest;
import org.example.eventpro.dto.Payment.PaymentResponseDto;
import org.example.eventpro.mapper.PaymentMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {
    @Mock PaymentRepository paymentRepository;
    @Mock ReservationRepository reservationRepository;
    @Mock PaymentMapper paymentMapper;
    @InjectMocks PaymentService service;

    @Test
    void createsPendingPaymentForActiveReservation() {
        Reservation reservation = reservation();
        CreatePaymentRequest request = new CreatePaymentRequest(8L, "key-1");
        Payment payment = new Payment();
        PaymentResponseDto expected = new PaymentResponseDto(2L, 8L, "key-1", "PAY-x", new BigDecimal("42.00"), null, PaymentStatus.PENDING);
        when(paymentRepository.findByIdempotencyKey("key-1")).thenReturn(Optional.empty());
        when(reservationRepository.findById(8L)).thenReturn(Optional.of(reservation));
        when(paymentMapper.toEntity(request)).thenReturn(payment);
        when(paymentRepository.save(payment)).thenReturn(payment);
        when(paymentMapper.toResponse(payment)).thenReturn(expected);

        assertSame(expected, service.create(request));
        assertSame(reservation, payment.getReservation());
        assertEquals(new BigDecimal("42.00"), payment.getAmount());
        assertEquals(PaymentStatus.PENDING, payment.getStatus());
    }

    @Test
    void reusesIdempotentPaymentForSameReservation() {
        Reservation reservation = reservation();
        Payment existing = new Payment();
        existing.setReservation(reservation);
        PaymentResponseDto expected = new PaymentResponseDto(3L, 8L, "key-1", "PAY-x", BigDecimal.TEN, null, PaymentStatus.PENDING);
        when(paymentRepository.findByIdempotencyKey("key-1")).thenReturn(Optional.of(existing));
        when(paymentMapper.toResponse(existing)).thenReturn(expected);

        assertSame(expected, service.create(new CreatePaymentRequest(8L, "key-1")));
        verifyNoInteractions(reservationRepository);
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void successfulPaymentConfirmsReservationAndCannotBeDeleted() {
        Reservation reservation = reservation();
        Payment payment = new Payment();
        payment.setId(2L);
        payment.setReservation(reservation);
        payment.setStatus(PaymentStatus.PENDING);
        PaymentResponseDto expected = new PaymentResponseDto(2L, 8L, "key-1", "PAY-x", BigDecimal.TEN, null, PaymentStatus.SUCCESS);
        when(paymentRepository.findById(2L)).thenReturn(Optional.of(payment));
        when(paymentRepository.save(payment)).thenReturn(payment);
        when(paymentMapper.toResponse(payment)).thenReturn(expected);

        assertSame(expected, service.updateStatus(2L, PaymentStatus.SUCCESS));
        assertEquals(ReservationStatus.CONFIRMED, reservation.getStatus());
        verify(reservationRepository).save(reservation);

        assertThrows(InvalidValueException.class, () -> service.delete(2L));
        verify(paymentRepository, never()).delete(payment);
    }

    @Test
    void rejectsPaymentForExpiredOrNonPendingReservation() {
        Reservation reservation = reservation();
        reservation.setExpirationDate(Instant.now().minusSeconds(60));
        when(paymentRepository.findByIdempotencyKey("key-1")).thenReturn(Optional.empty());
        when(reservationRepository.findById(8L)).thenReturn(Optional.of(reservation));
        assertThrows(InvalidValueException.class, () -> service.create(new CreatePaymentRequest(8L, "key-1")));
        verify(paymentRepository, never()).save(any());
    }

    private static Reservation reservation() {
        Reservation reservation = new Reservation();
        reservation.setId(8L);
        reservation.setStatus(ReservationStatus.PENDING_PAYMENT);
        reservation.setTotalAmount(new BigDecimal("42.00"));
        reservation.setExpirationDate(Instant.now().plusSeconds(300));
        return reservation;
    }
}
