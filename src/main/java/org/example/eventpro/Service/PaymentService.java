package org.example.eventpro.Service;

import org.example.eventpro.Domain.Payment;
import org.example.eventpro.Domain.Reservation;
import org.example.eventpro.Enums.PaymentStatus;
import org.example.eventpro.Enums.ReservationStatus;
import org.example.eventpro.Exception.InvalidValueException;
import org.example.eventpro.Exception.ResourceNotFoundException;
import org.example.eventpro.Repository.PaymentRepository;
import org.example.eventpro.Repository.ReservationRepository;
import org.example.eventpro.dto.Payment.CreatePaymentRequest;
import org.example.eventpro.dto.Payment.PaymentResponseDto;
import org.example.eventpro.mapper.PaymentMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final ReservationRepository reservationRepository;
    private final PaymentMapper paymentMapper;

    public PaymentService(
            PaymentRepository paymentRepository,
            ReservationRepository reservationRepository,
            PaymentMapper paymentMapper
    ) {
        this.paymentRepository = paymentRepository;
        this.reservationRepository = reservationRepository;
        this.paymentMapper = paymentMapper;
    }

    @Transactional
    public PaymentResponseDto create(CreatePaymentRequest request) {
        Payment existingPayment = paymentRepository
                .findByIdempotencyKey(request.idempotencyKey())
                .orElse(null);

        if (existingPayment != null) {
            if (!existingPayment.getReservation().getId().equals(request.reservationId())) {
                throw new InvalidValueException(
                        "idempotency key already used for another reservation"
                );
            }
            return paymentMapper.toResponse(existingPayment);
        }

        Reservation reservation = getReservation(request.reservationId());
        validateReservationForPayment(reservation);

        Payment payment = paymentMapper.toEntity(request);
        payment.setReservation(reservation);
        payment.setReference("PAY-" + UUID.randomUUID());
        payment.setAmount(reservation.getTotalAmount());
        payment.setPaymentDate(Instant.now());
        payment.setStatus(PaymentStatus.PENDING);

        return paymentMapper.toResponse(paymentRepository.save(payment));
    }

    @Transactional(readOnly = true)
    public PaymentResponseDto findById(Long id) {
        return paymentMapper.toResponse(getPayment(id));
    }

    @Transactional(readOnly = true)
    public List<PaymentResponseDto> findAll() {
        return paymentRepository.findAll().stream()
                .map(paymentMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PaymentResponseDto> findByReservationId(Long reservationId) {
        getReservation(reservationId);
        return paymentRepository.findByReservationId(reservationId).stream()
                .map(paymentMapper::toResponse)
                .toList();
    }

    @Transactional
    public PaymentResponseDto updateStatus(Long id, PaymentStatus status) {
        Payment payment = getPayment(id);

        if (payment.getStatus() == PaymentStatus.SUCCESS && status != PaymentStatus.SUCCESS) {
            throw new InvalidValueException("a successful payment cannot change status");
        }

        if (payment.getStatus() != status) {
            payment.setStatus(status);
            payment.setPaymentDate(Instant.now());

            if (status == PaymentStatus.SUCCESS) {
                Reservation reservation = payment.getReservation();
                if (reservation.getStatus() != ReservationStatus.PENDING_PAYMENT) {
                    throw new InvalidValueException(
                            "reservation is not awaiting payment"
                    );
                }
                reservation.setStatus(ReservationStatus.CONFIRMED);
                reservationRepository.save(reservation);
            }
        }

        return paymentMapper.toResponse(paymentRepository.save(payment));
    }

    @Transactional
    public void delete(Long id) {
        Payment payment = getPayment(id);

        if (payment.getStatus() == PaymentStatus.SUCCESS) {
            throw new InvalidValueException("a successful payment cannot be deleted");
        }

        paymentRepository.delete(payment);
    }

    private void validateReservationForPayment(Reservation reservation) {
        if (reservation.getStatus() != ReservationStatus.PENDING_PAYMENT) {
            throw new InvalidValueException("reservation is not awaiting payment");
        }

        if (reservation.getExpirationDate() != null
                && Instant.now().isAfter(reservation.getExpirationDate())) {
            throw new InvalidValueException("reservation has expired");
        }

        if (reservation.getTotalAmount() == null
                || reservation.getTotalAmount().signum() <= 0) {
            throw new InvalidValueException("reservation total amount is invalid");
        }
    }

    private Payment getPayment(Long id) {
        return paymentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found"));
    }

    private Reservation getReservation(Long id) {
        return reservationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation not found"));
    }
}
