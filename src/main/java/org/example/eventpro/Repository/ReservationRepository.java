package org.example.eventpro.Repository;

import org.example.eventpro.Domain.Reservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, Long> {
    @Query(""" 
            SELECT r.id ,  r.reference   , c.email , t.name , ev.title
            from ReservationLine rl
            join Reservation r on rl.reservation.id = r.id
            join TicketCategoriesPerEvent tc on rl.categoryPerEvent.id = tc.id
            join TicketCategory t on tc.category.id
            join Event ev on tc.event.id = ev.id
            join Client c on r.client.id = c.id
            where r.status = 'CONFIRMED'
            and c.email = :clientEmail
            and t.name = :catrgoryName
            and rl.quantity > :minQuantity or rl.quantity = :minQuantity
    """)
    List<Reservation> searchByStatusAndCategoryAndClient(
            @Param("clientEmail") String clientEmail ,
            @Param("categoryName") String categoryName,
            @Param("minQuantity")int minQuantity,
            @Param("eventId") Long eventId
            );
}