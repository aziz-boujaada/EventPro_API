package org.example.eventpro.Service;

import org.example.eventpro.Domain.TicketCategory;
import org.example.eventpro.Exception.ResourceNotFoundException;
import org.example.eventpro.Repository.TicketCategoryRepository;
import org.example.eventpro.dto.CreateCategoryRequest;
import org.example.eventpro.dto.TicketCategoryResponse;
import org.example.eventpro.mapper.TicketCategoryMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TicketCategoryServiceTest {
    @Mock TicketCategoryRepository categoryRepository;
    @Mock TicketCategoryMapper mapper;
    @InjectMocks TicketCategoryService service;

    @Test
    void createsAndUpdatesCategory() {
        CreateCategoryRequest request = new CreateCategoryRequest("VIP", "Premium");
        TicketCategory category = new TicketCategory();
        TicketCategoryResponse response = new TicketCategoryResponse(1L, "VIP", "Premium");
        when(mapper.toEntity(request)).thenReturn(category);
        when(categoryRepository.save(category)).thenReturn(category);
        when(mapper.toResponse(category)).thenReturn(response);

        assertSame(response, service.create(request));
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        assertSame(response, service.update(1L, request));
        verify(mapper).updateEvent(request, category);
        verify(categoryRepository, times(2)).save(category);
    }

    @Test
    void findsAndDeletesCategoriesAndThrowsForMissingId() {
        TicketCategory category = new TicketCategory();
        TicketCategoryResponse response = new TicketCategoryResponse(2L, "Standard", null);
        when(categoryRepository.findAll()).thenReturn(List.of(category));
        when(categoryRepository.findById(2L)).thenReturn(Optional.of(category));
        when(mapper.toResponse(category)).thenReturn(response);

        assertEquals(response, service.findById(2L));
        assertEquals(List.of(response), service.findAll());
        service.delete(2L);
        verify(categoryRepository).delete(category);

        when(categoryRepository.findById(9L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.findById(9L));
        assertThrows(ResourceNotFoundException.class, () -> service.update(9L,
                new CreateCategoryRequest("A", null)));
        assertThrows(ResourceNotFoundException.class, () -> service.delete(9L));
    }
}
