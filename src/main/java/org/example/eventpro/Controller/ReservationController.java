package org.example.eventpro.Controller;

import jakarta.validation.Valid;
import org.example.eventpro.Service.ReservationService;
import org.example.eventpro.dto.Reservation.CreateReservationRequest;
import org.example.eventpro.dto.Reservation.ReservationResponseDto;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reservations")
public class ReservationController {

    private final ReservationService reservationService;

    public ReservationController(ReservationService reservationService){
        this.reservationService = reservationService ;
    }

    @PostMapping
    public ResponseEntity<ReservationResponseDto> create(@Valid @RequestBody CreateReservationRequest requestDto){
        return ResponseEntity.status(HttpStatus.CREATED).body(reservationService.createReservation(requestDto));
    }

    @GetMapping
    public List<ReservationResponseDto> getAll(){
        return reservationService.findAll();
    }




}
