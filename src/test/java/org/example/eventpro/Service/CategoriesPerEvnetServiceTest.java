package org.example.eventpro.Service;

import org.example.eventpro.Domain.Event;
import org.example.eventpro.Domain.TicketCategoriesPerEvent;
import org.example.eventpro.Domain.TicketCategory;
import org.example.eventpro.Exception.InvalidValueException;
import org.example.eventpro.Exception.ResourceAlreadyExistException;
import org.example.eventpro.Exception.ResourceNotFoundException;
import org.example.eventpro.Repository.EventCategoryRepository;
import org.example.eventpro.Repository.EventRepository;
import org.example.eventpro.Repository.TicketCategoryRepository;
import org.example.eventpro.dto.TicketCategoriesPerEventRequestDto;
import org.example.eventpro.dto.TicketCategoriesPerEventResponseDto;
import org.example.eventpro.mapper.TicketCategoriesPerEventMapper;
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
class CategoriesPerEvnetServiceTest {
    @Mock EventCategoryRepository eventCategoryRepository;
    @Mock TicketCategoriesPerEventMapper mapper;
    @Mock EventRepository eventRepository;
    @Mock TicketCategoryRepository categoryRepository;
    @InjectMocks CategoriesPerEvnetService service;

    @Test
    void linksCategoryWhenRequestedQuantityFitsEventCapacity() {
        Event event = new Event(); event.setId(1L); event.setCapacity(100);
        TicketCategory category = new TicketCategory(); category.setId(2L);
        TicketCategoriesPerEventRequestDto request = new TicketCategoriesPerEventRequestDto(1L, 2L,
                BigDecimal.TEN, 30, 5);
        TicketCategoriesPerEvent entity = new TicketCategoriesPerEvent();
        TicketCategoriesPerEventResponseDto response = new TicketCategoriesPerEventResponseDto(4L, 1L, 2L,
                BigDecimal.TEN, 30, 5);
        when(eventRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(event));
        when(categoryRepository.findById(2L)).thenReturn(Optional.of(category));
        when(eventCategoryRepository.existsByEventIdAndCategoryId(1L, 2L)).thenReturn(false);
        TicketCategoriesPerEvent existing = new TicketCategoriesPerEvent();
        existing.setTotalQuantity(40);
        when(eventCategoryRepository.findByEventId(1L)).thenReturn(List.of(existing));
        when(mapper.toResponse(existing)).thenReturn(
                new TicketCategoriesPerEventResponseDto(3L, 1L, 3L, BigDecimal.ONE, 40, 5));
        when(mapper.toEntity(request)).thenReturn(entity);
        when(eventCategoryRepository.save(entity)).thenReturn(entity);
        when(mapper.toResponse(entity)).thenReturn(response);

        assertSame(response, service.createEventCategory(request));
        assertSame(event, entity.getEvent());
        assertSame(category, entity.getCategory());
    }

    @Test
    void rejectsMissingAndDuplicateResourcesAndInvalidCapacityQuantities() {
        Event event = new Event(); event.setId(1L); event.setCapacity(50);
        TicketCategory category = new TicketCategory(); category.setId(2L);
        TicketCategoriesPerEventRequestDto request = new TicketCategoriesPerEventRequestDto(1L, 2L,
                BigDecimal.ONE, 10, 2);
        when(eventRepository.findByIdForUpdate(1L)).thenReturn(Optional.empty(), Optional.of(event), Optional.of(event));
        assertThrows(ResourceNotFoundException.class, () -> service.createEventCategory(request));

        when(categoryRepository.findById(2L)).thenReturn(Optional.empty(), Optional.of(category), Optional.of(category));
        assertThrows(ResourceNotFoundException.class, () -> service.createEventCategory(request));
        when(eventCategoryRepository.existsByEventIdAndCategoryId(1L, 2L)).thenReturn(true, false);
        assertThrows(ResourceAlreadyExistException.class, () -> service.createEventCategory(request));

        assertThrows(IllegalArgumentException.class, () -> service.calculCategoriesQuantity(event, List.of(), 0));
        assertThrows(InvalidValueException.class, () -> service.calculCategoriesQuantity(event,
                List.of(new TicketCategoriesPerEventResponseDto(3L, 1L, 3L, BigDecimal.ONE, 45, 5)), 10));
        verify(eventCategoryRepository, never()).save(any());
    }

    @Test
    void listsCategoriesAndAcceptsQuantityExactlyAtCapacity() {
        Event event = new Event(); event.setCapacity(50);
        TicketCategoriesPerEventResponseDto item = new TicketCategoriesPerEventResponseDto(1L, 1L, 2L,
                BigDecimal.ONE, 40, 10);
        when(eventCategoryRepository.findByEventId(1L)).thenReturn(List.of());
        assertEquals(List.of(), service.findCategoriesByEventId(1L));
        service.calculCategoriesQuantity(event, List.of(item), 10);
        verify(eventCategoryRepository).findByEventId(1L);
    }
}
