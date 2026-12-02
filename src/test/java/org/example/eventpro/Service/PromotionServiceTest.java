package org.example.eventpro.Service;

import org.example.eventpro.Domain.Event;
import org.example.eventpro.Domain.Promotion;
import org.example.eventpro.Domain.Reservation;
import org.example.eventpro.Enums.DiscountType;
import org.example.eventpro.Exception.DatesConflictsException;
import org.example.eventpro.Exception.ResourceAlreadyExistException;
import org.example.eventpro.Repository.EventRepository;
import org.example.eventpro.Repository.PromotionRepository;
import org.example.eventpro.dto.CreatePromotionRequest;
import org.example.eventpro.dto.PromotionResponseDto;
import org.example.eventpro.mapper.PromotionMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PromotionServiceTest {
    @Mock PromotionRepository promotionRepository;
    @Mock PromotionMapper promotionMapper;
    @Mock EventRepository eventRepository;
    @InjectMocks PromotionService service;

    @Test
    void createsPromotionForExistingEvent() {
        Event event = new Event();
        event.setId(11L);
        CreatePromotionRequest request = new CreatePromotionRequest(11L, "SAVE10", DiscountType.PERCENTAGE,
                new BigDecimal("10"), null, null, 20);
        Promotion promotion = new Promotion();
        PromotionResponseDto expected = new PromotionResponseDto(4L, 11L, "SAVE10", DiscountType.PERCENTAGE,
                new BigDecimal("10"), null, null, 20, 0);
        when(eventRepository.findById(11L)).thenReturn(Optional.of(event));
        when(promotionRepository.existsByEventIdAndCodeIgnoreCase(11L, "SAVE10")).thenReturn(false);
        when(promotionMapper.toEntity(request, event)).thenReturn(promotion);
        when(promotionRepository.save(promotion)).thenReturn(promotion);
        when(promotionMapper.toResponse(promotion)).thenReturn(expected);

        assertSame(expected, service.createPromotion(request));
        verify(promotionRepository).save(promotion);
    }

    @Test
    void rejectsDuplicateCodeAndInvalidDateRange() {
        Event event = new Event();
        when(eventRepository.findById(11L)).thenReturn(Optional.of(event));
        CreatePromotionRequest duplicate = new CreatePromotionRequest(11L, "SAVE10", DiscountType.FIXED_AMOUNT,
                BigDecimal.TEN, null, null, null);
        when(promotionRepository.existsByEventIdAndCodeIgnoreCase(11L, "SAVE10")).thenReturn(true);
        assertThrows(ResourceAlreadyExistException.class, () -> service.createPromotion(duplicate));
        verify(promotionRepository, never()).save(any());

        CreatePromotionRequest invalidDates = new CreatePromotionRequest(11L, "DATES", DiscountType.FIXED_AMOUNT,
                BigDecimal.TEN, LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 9), null);
        assertThrows(DatesConflictsException.class, () -> service.validateDates(invalidDates));
    }

    @Test
    void cannotDeletePromotionAlreadyAttachedToReservation() {
        Promotion promotion = new Promotion();
        promotion.setReservations(List.of(new Reservation()));
        when(promotionRepository.findById(5L)).thenReturn(Optional.of(promotion));

        assertThrows(IllegalStateException.class, () -> service.delete(5L));
        verify(promotionRepository, never()).delete(any(Promotion.class));
    }
}
