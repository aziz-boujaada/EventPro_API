package org.example.eventpro.Service;

import org.example.eventpro.Domain.Client;
import org.example.eventpro.Domain.User;
import org.example.eventpro.Enums.UserRole;
import org.example.eventpro.Exception.ResourceNotFoundException;
import org.example.eventpro.Repository.UserRepository;
import org.example.eventpro.dto.CreateUserRequestDto;
import org.example.eventpro.dto.UserResponseDto;
import org.example.eventpro.mapper.UserMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {
    @Mock UserRepository userRepository;
    @Mock UserMapper userMapper;
    @Mock PasswordEncoder passwordEncoder;
    @InjectMocks UserService service;

    @Test
    void createPersistsValidClient() {
        CreateUserRequestDto request = request("Ada", "ada@example.com", UserRole.CLIENT);
        request.setPhone("12345678");
        Client user = new Client();
        UserResponseDto expected = new UserResponseDto(user);
        when(passwordEncoder.encode(request.getPassword())).thenReturn("encoded-secret");
        when(userRepository.existsByEmail(request.getEmail())).thenReturn(false);
        when(userMapper.toNewUser(request)).thenReturn(user);
        when(userRepository.save(user)).thenReturn(user);
        when(userMapper.toResponse(user)).thenReturn(expected);

        assertSame(expected, service.create(request));
        assertEquals("encoded-secret", user.getPassword());
        verify(userRepository).save(user);
    }

    @Test
    void createRejectsDuplicateEmail() {
        CreateUserRequestDto request = request("Ada", "ada@example.com", UserRole.ADMIN);
        when(userRepository.existsByEmail(request.getEmail())).thenReturn(true);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> service.create(request));
        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(userRepository, never()).save(any());
    }

    @Test
    void createRequiresPhoneForClient() {
        CreateUserRequestDto request = request("Ada", "ada@example.com", UserRole.CLIENT);
        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> service.create(request));
        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verifyNoInteractions(userRepository);
    }

    @Test
    void findAllMapsUsers() {
        User user = new Client();
        UserResponseDto expected = new UserResponseDto(user);
        when(userRepository.findAll()).thenReturn(List.of(user));
        when(userMapper.toResponse(user)).thenReturn(expected);

        assertEquals(List.of(expected), service.findAll());
    }

    @Test
    void findByIdReturnsMappedUserAndMissingIdThrows() {
        User user = new Client();
        UserResponseDto expected = new UserResponseDto(user);
        when(userRepository.findById(7L)).thenReturn(Optional.of(user));
        when(userMapper.toResponse(user)).thenReturn(expected);
        assertSame(expected, service.findById(7L));

        when(userRepository.findById(8L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.findById(8L));
    }

    @Test
    void updateSavesChangesForExistingUser() {
        Client user = new Client();
        user.setRole(UserRole.CLIENT);
        user.setEmail("old@example.com");
        CreateUserRequestDto request = request("Ada Lovelace", "new@example.com", UserRole.CLIENT);
        request.setPhone("12345678");
        UserResponseDto expected = new UserResponseDto(user);
        when(userRepository.findById(3L)).thenReturn(Optional.of(user));
        when(userRepository.save(user)).thenReturn(user);
        when(userMapper.toResponse(user)).thenReturn(expected);

        assertSame(expected, service.update(3L, request));
        verify(userMapper).updateExistingUser(user, request);
    }

    @Test
    void updateRejectsRoleChange() {
        Client user = new Client();
        user.setRole(UserRole.CLIENT);
        CreateUserRequestDto request = request("Ada", "ada@example.com", UserRole.ADMIN);
        when(userRepository.findById(3L)).thenReturn(Optional.of(user));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> service.update(3L, request));
        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(userRepository, never()).save(any());
    }

    @Test
    void deleteRemovesExistingUserAndMissingIdThrows() {
        User user = new Client();
        when(userRepository.findById(2L)).thenReturn(Optional.of(user));
        service.delete(2L);
        verify(userRepository).delete(user);

        when(userRepository.findById(9L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.delete(9L));
    }

    private static CreateUserRequestDto request(String name, String email, UserRole role) {
        CreateUserRequestDto request = new CreateUserRequestDto();
        request.setName(name);
        request.setEmail(email);
        request.setPassword("secret1");
        request.setRole(role);
        return request;
    }
}
