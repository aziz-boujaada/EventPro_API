package org.example.eventpro.Controller;

import org.example.eventpro.Repository.EventRepository;
import org.example.eventpro.Repository.ReservationRepository;
import org.example.eventpro.Repository.UserRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final EventRepository eventRepository;
    private final ReservationRepository reservationRepository;
    private final UserRepository userRepository;

    public AdminController(
            EventRepository eventRepository,
            ReservationRepository reservationRepository,
            UserRepository userRepository
    ) {
        this.eventRepository = eventRepository;
        this.reservationRepository = reservationRepository;
        this.userRepository = userRepository;
    }

    @GetMapping("/dashboard")
    public AdminDashboardResponse dashboard() {
        return new AdminDashboardResponse(
                eventRepository.count(),
                reservationRepository.count(),
                userRepository.count()
        );
    }

    public record AdminDashboardResponse(long eventCount, long reservationCount, long userCount) {
    }
}
