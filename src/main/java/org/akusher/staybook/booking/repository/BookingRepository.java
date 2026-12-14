package org.akusher.staybook.booking.repository;

import jakarta.persistence.LockModeType;
import org.akusher.staybook.booking.entity.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {

    interface Rating {
        Long getRoomId();
        Double getAverage();
        Long getCount();
    }

    interface Review {
        Integer getRating();
        String getComment();
        LocalDate getDate();
    }

    @Query(value = """
            select b.room_id as "roomId", cast(avg(r.rating) as float8) as average, count(*) as count
            from reviews r join bookings b on b.id = r.booking_id group by b.room_id
            """, nativeQuery = true)
    List<Rating> ratings();

    @Query(value = """
            select cast(r.rating as integer) as rating, r.comment,
                   cast(r.created_at at time zone 'Asia/Qyzylorda' as date) as date
            from reviews r join bookings b on b.id = r.booking_id
            where b.room_id = :roomId order by r.created_at desc, r.booking_id desc
            """, nativeQuery = true)
    List<Review> reviews(Long roomId);

    @Query(value = """
            select r.booking_id from reviews r join bookings b on b.id = r.booking_id
            where b.user_id = :userId
            """, nativeQuery = true)
    List<Long> reviewedBookings(Long userId);

    @Modifying
    @Query(value = """
            insert into reviews(booking_id, rating, comment) values (:bookingId, :rating, :comment)
            on conflict (booking_id) do nothing
            """, nativeQuery = true)
    int addReview(Long bookingId, int rating, String comment);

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
