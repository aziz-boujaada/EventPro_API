package org.example.eventpro.Service;

import org.example.eventpro.Domain.Event;
import org.example.eventpro.Domain.Promotion;
import org.example.eventpro.Domain.Reservation;
import org.example.eventpro.Enums.DiscountType;
import org.example.eventpro.Exception.DatesConflictsException;
import org.example.eventpro.Exception.ResourceAlreadyExistException;
import org.example.eventpro.Exception.ResourceNotFoundException;
import org.example.eventpro.Exception.InvalidValueException;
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

    @Test
    void updatesPromotionAndListsPromotionsByEvent() {
        Event event = new Event(); event.setId(11L);
        Promotion promotion = new Promotion();
        CreatePromotionRequest request = new CreatePromotionRequest(11L, "NEW", DiscountType.FIXED_AMOUNT,
                BigDecimal.TEN, LocalDate.now(), LocalDate.now(), 5);
        PromotionResponseDto response = new PromotionResponseDto(5L, 11L, "NEW", DiscountType.FIXED_AMOUNT,
                BigDecimal.TEN, request.startDate(), request.endDate(), 5, 0);
        when(promotionRepository.findById(5L)).thenReturn(Optional.of(promotion));
        when(eventRepository.findById(11L)).thenReturn(Optional.of(event));
        when(promotionRepository.existsByEventIdAndCodeIgnoreCaseAndIdNot(11L, "NEW", 5L)).thenReturn(false);
        when(promotionRepository.save(promotion)).thenReturn(promotion);
        when(promotionMapper.toResponse(promotion)).thenReturn(response);
        assertSame(response, service.updatePromotion(request, 5L));
        verify(promotionMapper).update(request, event, promotion);

        when(promotionRepository.findAll()).thenReturn(List.of(promotion));
        when(promotionRepository.findByEventId(11L)).thenReturn(List.of(promotion));
        assertEquals(List.of(response), service.getAllPromotions());
        assertEquals(List.of(response), service.getPromotionsByEventId(11L));
        assertEquals(new BigDecimal("90.00"), service.calculReduction(
                new CreatePromotionRequest(11L, "P", DiscountType.PERCENTAGE,
                        new BigDecimal("10"), null, null, null), new BigDecimal("100.00")));
    }

    @Test
    void rejectsMissingPromotionEventAndDuplicateUpdateCode() {
        when(promotionRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.delete(99L));
        assertThrows(ResourceNotFoundException.class, () -> service.updatePromotion(
                new CreatePromotionRequest(11L, "X", DiscountType.FIXED_AMOUNT, BigDecimal.ONE,
                        null, null, null), 99L));

        when(eventRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.getPromotionsByEventId(99L));

        Promotion promotion = new Promotion();
        Event event = new Event(); event.setId(11L);
        when(promotionRepository.findById(6L)).thenReturn(Optional.of(promotion));
        when(eventRepository.findById(11L)).thenReturn(Optional.of(event));
        when(promotionRepository.existsByEventIdAndCodeIgnoreCaseAndIdNot(11L, "DUP", 6L)).thenReturn(true);
        assertThrows(ResourceAlreadyExistException.class, () -> service.updatePromotion(
                new CreatePromotionRequest(11L, "DUP", DiscountType.FIXED_AMOUNT, BigDecimal.ONE,
                        null, null, null), 6L));
        verify(promotionRepository, never()).delete(any());
    }
}
