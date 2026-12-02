package org.example.eventpro.Service;

import org.example.eventpro.Domain.*;
import org.example.eventpro.Enums.EventStatus;
import org.example.eventpro.Enums.ReservationStatus;
import org.example.eventpro.Exception.InvalidValueException;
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
}
