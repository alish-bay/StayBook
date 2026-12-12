package org.akusher.staybook.booking.repository;

import jakarta.persistence.LockModeType;
import org.akusher.staybook.booking.entity.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByUserId(Long userId);

    boolean existsByRoomId(Long roomId);

    boolean existsByUserId(Long userId);

    @Query("""
            select distinct b.roomId from Booking b
            where b.status in ('PENDING', 'CONFIRMED')
              and b.checkInDate < :departure and b.checkOutDate > :arrival
            """)
    Set<Long> occupiedRooms(LocalDate arrival, LocalDate departure);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Booking b where b.id = :id")
    Optional<Booking> lockForUpdate(Long id);

    @Query("select coalesce(sum(b.totalPrice), 0) from Booking b where b.status = 'CONFIRMED'")
    BigDecimal confirmedRevenue();
}
