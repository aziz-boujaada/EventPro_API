package org.example.eventpro.Service;

import org.example.eventpro.Enums.UserRole;
import org.example.eventpro.dto.CreateUserRequestDto;
import org.example.eventpro.dto.LoginRequestDto;
import org.example.eventpro.dto.RegisterRequestDto;
import org.example.eventpro.dto.UserResponseDto;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {
    private final UserService userService;
    private final AuthenticationManager authenticationManager;

    public AuthService(UserService userService, AuthenticationManager authenticationManager) {
        this.userService = userService;
        this.authenticationManager = authenticationManager;
    }

    public UserResponseDto register(RegisterRequestDto request) {
        CreateUserRequestDto createRequest = new CreateUserRequestDto();
        createRequest.setName(request.name());
        createRequest.setEmail(request.email());
        createRequest.setPassword(request.password());
        createRequest.setPhone(request.phone());
        createRequest.setRole(UserRole.CLIENT);
        return userService.create(createRequest);
    }

    public Authentication login(LoginRequestDto request) {
        try {
            return authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.email(), request.password()));
        } catch (AuthenticationException exception) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }
    }
}