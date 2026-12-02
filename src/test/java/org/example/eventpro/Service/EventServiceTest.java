package org.example.eventpro.Service;

import org.example.eventpro.Domain.Event;
import org.example.eventpro.Domain.Organizer;
import org.example.eventpro.Enums.EventStatus;
import org.example.eventpro.Exception.ResourceNotFoundException;
import org.example.eventpro.Repository.EventRepository;
import org.example.eventpro.Repository.OrganizerRepository;
import org.example.eventpro.dto.CreateEventRequestDto;
import org.example.eventpro.dto.EventResponseDto;
import org.example.eventpro.mapper.EventMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EventServiceTest {
    @Mock EventRepository eventRepository;
    @Mock OrganizerRepository organizerRepository;
    @Mock EventMapper eventMapper;
    @InjectMocks EventService service;

    @Test
    void createsDraftForExistingOrganizer() {
        CreateEventRequestDto request = validRequest();
        Organizer organizer = new Organizer();
        Event event = new Event();
        EventResponseDto expected = EventResponseDto.builder().id(1L).status("DRAFT").build();
        when(organizerRepository.findById(2L)).thenReturn(Optional.of(organizer));
        when(eventMapper.toEntity(request)).thenReturn(event);
        when(eventRepository.save(event)).thenReturn(event);
        when(eventMapper.toResponseDto(event)).thenReturn(expected);

        assertSame(expected, service.create(2L, request));
        assertSame(organizer, event.getOrganizer());
        assertEquals(EventStatus.DRAFT, event.getStatus());
        verify(eventRepository).save(event);
    }

    @Test
    void rejectsInvalidEventAndSalesDateRangesBeforeRepositoryAccess() {
        CreateEventRequestDto eventDates = validRequest();
        eventDates.setEndDate(eventDates.getStartDate().minusDays(1));
        ResponseStatusException eventException = assertThrows(ResponseStatusException.class,
                () -> service.create(2L, eventDates));
        assertEquals(HttpStatus.BAD_REQUEST, eventException.getStatusCode());

        CreateEventRequestDto salesDates = validRequest();
        salesDates.setSalesClosingDate(salesDates.getSalesOpeningDate().minusMinutes(1));
        ResponseStatusException salesException = assertThrows(ResponseStatusException.class,
                () -> service.update(1L, salesDates));
        assertEquals(HttpStatus.BAD_REQUEST, salesException.getStatusCode());
        verifyNoInteractions(eventRepository, organizerRepository, eventMapper);
    }

    @Test
    void readsAndDeletesEventsAndRejectsMissingResources() {
        Event event = new Event();
        EventResponseDto response = EventResponseDto.builder().id(1L).build();
        when(eventRepository.findAll()).thenReturn(List.of(event));
        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));
        when(organizerRepository.findById(2L)).thenReturn(Optional.of(new Organizer()));
        when(eventRepository.findAllByOrganizerId(2L)).thenReturn(List.of(event));
        when(eventMapper.toResponseDto(event)).thenReturn(response);

        assertEquals(List.of(response), service.findAll());
        assertEquals(List.of(response), service.findAllByOrganizer(2L));
        assertSame(response, service.findById(1L));
        service.delete(1L);
        verify(eventRepository).delete(event);

        when(eventRepository.findById(8L)).thenReturn(Optional.empty());
        when(organizerRepository.findById(9L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.findById(8L));
        assertThrows(ResourceNotFoundException.class, () -> service.findAllByOrganizer(9L));
        assertThrows(ResourceNotFoundException.class, () -> service.delete(8L));
    }

    @Test
    void updatesExistingEventAndRejectsUnknownOrganizerOnCreate() {
        CreateEventRequestDto request = validRequest();
        Event event = new Event();
        EventResponseDto response = EventResponseDto.builder().id(3L).build();
        when(eventRepository.findById(3L)).thenReturn(Optional.of(event));
        when(eventRepository.save(event)).thenReturn(event);
        when(eventMapper.toResponseDto(event)).thenReturn(response);
        assertSame(response, service.update(3L, request));
        verify(eventMapper).updateEvent(request, event);

        when(organizerRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.create(99L, request));
        verify(eventRepository, times(1)).save(event);
    }

    private static CreateEventRequestDto validRequest() {
        CreateEventRequestDto request = new CreateEventRequestDto();
        request.setStartDate(LocalDate.of(2027, 1, 1));
        request.setEndDate(LocalDate.of(2027, 1, 2));
        request.setSalesOpeningDate(LocalDateTime.of(2026, 12, 1, 10, 0));
        request.setSalesClosingDate(LocalDateTime.of(2026, 12, 31, 10, 0));
        return request;
    }
}
