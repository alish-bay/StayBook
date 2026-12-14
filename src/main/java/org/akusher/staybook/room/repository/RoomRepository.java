package org.akusher.staybook.room.repository;

import jakarta.persistence.LockModeType;
import org.akusher.staybook.room.entity.Room;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface RoomRepository extends JpaRepository<Room, Long> {

    @Query("select r.id from Room r where r.id in :ids")
    java.util.Set<Long> existingIds(List<Long> ids);

    @Query("""
            select r from Room r where r.isActive = true and r.capacity >= :guests
              and (:roomType is null or r.roomType = :roomType)
              and (:minPrice is null or r.pricePerNight >= :minPrice)
              and (:maxPrice is null or r.pricePerNight <= :maxPrice)
            order by r.pricePerNight, r.roomNumber
            """)
    List<Room> search(int guests, String roomType, BigDecimal minPrice, BigDecimal maxPrice);

    boolean existsByRoomNumber(String roomNumber);

    boolean existsByRoomNumberAndIdNot(String roomNumber, Long id);

    Optional<Room> findByRoomNumber(String roomNumber);

    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("select item from Room item where item.id = :id")
    Optional<Room> lockForBooking(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select item from Room item where item.id = :id")
    Optional<Room> lockForDelete(Long id);
}
