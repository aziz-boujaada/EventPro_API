package org.example.eventpro.mapper;

import org.example.eventpro.Domain.Payment;
import org.example.eventpro.dto.Payment.CreatePaymentRequest;
import org.example.eventpro.dto.Payment.PaymentResponseDto;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface PaymentMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "reservation", ignore = true)
    @Mapping(target = "reference", ignore = true)
    @Mapping(target = "amount", ignore = true)
    @Mapping(target = "paymentDate", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "refunds", ignore = true)
    Payment toEntity(CreatePaymentRequest request);

    @Mapping(target = "reservationId", source = "reservation.id")
    PaymentResponseDto toResponse(Payment payment);
}
