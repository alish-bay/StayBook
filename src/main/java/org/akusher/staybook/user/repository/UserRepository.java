package org.akusher.staybook.user.repository;

import jakarta.persistence.LockModeType;
import org.akusher.staybook.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    @Query(value = "select room_id from favorites where user_id = :userId order by saved_at desc, room_id", nativeQuery = true)
    List<Long> favoriteIds(Long userId);

    @Modifying
    @Query(value = "insert into favorites(user_id, room_id) values (:userId, :roomId) on conflict do nothing", nativeQuery = true)
    void saveFavorite(Long userId, Long roomId);

    @Modifying
    @Query(value = "delete from favorites where user_id = :userId and room_id = :roomId", nativeQuery = true)
    void removeFavorite(Long userId, Long roomId);

    @Modifying
    @Query(value = "delete from access_tokens where user_id = :id", nativeQuery = true)
    void revokeSessions(Long id);

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, Long id);

    @Lock(LockModeType.PESSIMISTIC_READ)
    Optional<User> findByEmail(String email);

    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("select item from User item where item.id = :id")
    Optional<User> lockForBooking(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select item from User item where item.id = :id")
    Optional<User> lockForWrite(Long id);
}
