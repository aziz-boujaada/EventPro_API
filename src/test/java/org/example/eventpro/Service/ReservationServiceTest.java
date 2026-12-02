package org.example.eventpro.Service;

import org.example.eventpro.Domain.*;
import org.example.eventpro.Enums.EventStatus;
import org.example.eventpro.Enums.ReservationStatus;
import org.example.eventpro.Enums.DiscountType;
import org.example.eventpro.Exception.InvalidValueException;
import org.example.eventpro.Exception.ResourceNotFoundException;
import org.example.eventpro.Repository.*;
import org.example.eventpro.dto.Reservation.CreateReservationRequest;
import org.example.eventpro.dto.Reservation.ReservationResponseDto;
import org.example.eventpro.dto.ReservationLine.ReservationLineRequestDto;
import org.example.eventpro.mapper.ReservationMapper;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReservationServiceTest {
    @Mock UserRepository userRepository;
    @Mock EventRepository eventRepository;
    @Mock EventCategoryRepository eventCategoryRepository;
    @Mock ReservationRepository reservationRepository;
    @Mock ReservationMapper reservationMapper;
    @Mock PromotionRepository promotionRepository;
    @InjectMocks ReservationService service;

    @Test
    void createsReservationAndDecrementsAvailableQuantity() {
        Client client = new Client();
        client.setId(4L);
        Event event = new Event();
        event.setId(12L);
        event.setStatus(EventStatus.PUBLISHED);
        TicketCategoriesPerEvent category = new TicketCategoriesPerEvent();
        category.setId(5L);
        category.setEvent(event);
        category.setTotalQuantity(20);
        category.setMaxQuotaPerClient(5);
        category.setUnitPrice(new BigDecimal("15.00"));
        CreateReservationRequest request = new CreateReservationRequest(4L, List.of(new ReservationLineRequestDto(5L, 2)), null);
        ReservationResponseDto expected = new ReservationResponseDto(1L, "RES-test", 4L, null, null,
                ReservationStatus.PENDING_PAYMENT, null, new BigDecimal("30.00"));
        when(userRepository.findById(4L)).thenReturn(Optional.of(client));
        when(eventCategoryRepository.findById(5L)).thenReturn(Optional.of(category));
        when(eventRepository.findById(12L)).thenReturn(Optional.of(event));
        when(eventCategoryRepository.sumQuantityByClientIdAndEventCategoryId(4L, 5L)).thenReturn(1);
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(reservationMapper.toResponse(any(Reservation.class))).thenReturn(expected);

        assertSame(expected, service.createReservation(request));
        assertEquals(18, category.getTotalQuantity());
        verify(eventCategoryRepository).save(category);
        verify(reservationRepository).save(argThat(reservation ->
                reservation.getStatus() == ReservationStatus.PENDING_PAYMENT
                        && reservation.getTotalAmount().compareTo(new BigDecimal("30.00")) == 0
                        && reservation.getLines().size() == 1));
    }

    @Test
    void rejectsNonClientAndUnavailableQuantity() {
        User user = new Organizer();
        Client client = new Client();
        when(userRepository.findById(4L)).thenReturn(Optional.of(user), Optional.<User>of(client));
        CreateReservationRequest request = new CreateReservationRequest(4L,
                List.of(new ReservationLineRequestDto(5L, 2)), null);
        assertThrows(InvalidValueException.class, () -> service.createReservation(request));

        Event event = new Event();
        event.setId(12L);
        event.setStatus(EventStatus.PUBLISHED);
        TicketCategoriesPerEvent category = new TicketCategoriesPerEvent();
        category.setId(5L);
        category.setEvent(event);
        category.setTotalQuantity(1);
        category.setMaxQuotaPerClient(10);
        category.setUnitPrice(BigDecimal.TEN);
        when(eventCategoryRepository.findById(5L)).thenReturn(Optional.of(category));
        when(eventRepository.findById(12L)).thenReturn(Optional.of(event));
        assertThrows(InvalidValueException.class, () -> service.createReservation(request));
        verify(reservationRepository, never()).save(any());
    }

    @Test
    void createsReservationWithPromotionAndIncrementsNullUsageCount() {
        Client client = new Client(); client.setId(4L);
        Event event = new Event(); event.setId(12L); event.setStatus(EventStatus.PUBLISHED);
        TicketCategoriesPerEvent category = new TicketCategoriesPerEvent();
        category.setId(5L); category.setEvent(event); category.setTotalQuantity(10);
        category.setMaxQuotaPerClient(5); category.setUnitPrice(new BigDecimal("20.00"));
        Promotion promotion = new Promotion();
        promotion.setDiscountType(DiscountType.PERCENTAGE);
        promotion.setDiscountValue(new BigDecimal("25"));
        promotion.setUsageCount(null);
        promotion.setUsageLimit(2);
        CreateReservationRequest request = new CreateReservationRequest(4L,
                List.of(new ReservationLineRequestDto(5L, 2)), "SAVE");
        ReservationResponseDto response = new ReservationResponseDto(7L, "RES", 4L, null, null,
                ReservationStatus.PENDING_PAYMENT, null, new BigDecimal("30.00"));
        when(userRepository.findById(4L)).thenReturn(Optional.of(client));
        when(eventCategoryRepository.findById(5L)).thenReturn(Optional.of(category));
        when(eventRepository.findById(12L)).thenReturn(Optional.of(event));
        when(eventCategoryRepository.sumQuantityByClientIdAndEventCategoryId(4L, 5L)).thenReturn(0);
        when(promotionRepository.findByCodeAndEventId("SAVE", 12L)).thenReturn(Optional.of(promotion));
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(reservationMapper.toResponse(any(Reservation.class))).thenReturn(response);

        assertSame(response, service.createReservation(request));
        assertEquals(1, promotion.getUsageCount());
        verify(promotionRepository).save(promotion);
        verify(reservationRepository).save(argThat(r -> r.getPromotion() == promotion
                && r.getTotalAmount().compareTo(new BigDecimal("30.00")) == 0));
    }

    @Test
    void rejectsMissingResourcesUnpublishedEventsAndExceededClientQuota() {
        when(userRepository.findById(80L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.getClient(80L));
        when(eventCategoryRepository.findById(81L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.getCategory(81L));
        when(eventRepository.findById(82L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.getEvent(82L));

        Event draft = new Event(); draft.setStatus(EventStatus.DRAFT);
        when(eventRepository.findById(83L)).thenReturn(Optional.of(draft));
        assertThrows(InvalidValueException.class, () -> service.getEvent(83L));
        when(promotionRepository.findByCodeAndEventId("NOPE", 1L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.getPromotion("NOPE", 1L));

        Client client = new Client();
        Event event = new Event(); event.setId(12L); event.setStatus(EventStatus.PUBLISHED);
        TicketCategoriesPerEvent category = new TicketCategoriesPerEvent();
        category.setId(5L); category.setEvent(event); category.setTotalQuantity(10);
        category.setMaxQuotaPerClient(2); category.setUnitPrice(BigDecimal.TEN);
        when(userRepository.findById(4L)).thenReturn(Optional.of(client));
        when(eventCategoryRepository.findById(5L)).thenReturn(Optional.of(category));
        when(eventRepository.findById(12L)).thenReturn(Optional.of(event));
        when(eventCategoryRepository.sumQuantityByClientIdAndEventCategoryId(4L, 5L)).thenReturn(2);
        assertThrows(InvalidValueException.class, () -> service.createReservation(new CreateReservationRequest(
                4L, List.of(new ReservationLineRequestDto(5L, 1)), null)));
        verify(reservationRepository, never()).save(any());
    }

    @Test
    void validatesPromotionDatesAndUsageBoundariesAndSingleEventLines() {
        Promotion promotion = new Promotion();
        promotion.setStartDate(LocalDate.now().plusDays(1));
        assertThrows(InvalidValueException.class, () -> service.validatePromotion(promotion));
        promotion.setStartDate(null); promotion.setEndDate(LocalDate.now().minusDays(1));
        assertThrows(InvalidValueException.class, () -> service.validatePromotion(promotion));
        promotion.setEndDate(null); promotion.setUsageCount(2); promotion.setUsageLimit(2);
        assertThrows(InvalidValueException.class, () -> service.validatePromotion(promotion));
        promotion.setUsageCount(null); promotion.setUsageLimit(null);
        assertDoesNotThrow(() -> service.validatePromotion(promotion));

        assertThrows(InvalidValueException.class, () -> service.getEventIdFromLines(List.of()));
        Event one = new Event(); one.setId(1L);
        Event two = new Event(); two.setId(2L);
        TicketCategoriesPerEvent firstCategory = new TicketCategoriesPerEvent(); firstCategory.setEvent(one);
        TicketCategoriesPerEvent secondCategory = new TicketCategoriesPerEvent(); secondCategory.setEvent(two);
        ReservationLine first = new ReservationLine(); first.setCategoryPerEvent(firstCategory);
        ReservationLine second = new ReservationLine(); second.setCategoryPerEvent(secondCategory);
        assertThrows(InvalidValueException.class, () -> service.getEventIdFromLines(List.of(first, second)));
        assertEquals(1L, service.getEventIdFromLines(List.of(first)));
        assertEquals(new BigDecimal("15.00"), service.calculSubTotalOfLines(new BigDecimal("5.00"), 3));
    }
}
