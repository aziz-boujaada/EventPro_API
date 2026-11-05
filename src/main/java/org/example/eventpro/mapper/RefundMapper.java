package org.example.eventpro.mapper;

import org.example.eventpro.Domain.Refund;
import org.example.eventpro.dto.Refund.CreateRefundRequest;
import org.example.eventpro.dto.Refund.RefundResponseDto;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface RefundMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "payment", ignore = true)
    @Mapping(target = "requestDate", ignore = true)
    @Mapping(target = "status", ignore = true)
    Refund toEntity(CreateRefundRequest request);

    @Mapping(target = "paymentId", source = "payment.id")
    RefundResponseDto toResponse(Refund refund);
}
