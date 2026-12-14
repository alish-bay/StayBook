package org.akusher.staybook.user.service;

import lombok.RequiredArgsConstructor;
import org.akusher.staybook.exception.ResourceNotFoundException;
import org.akusher.staybook.room.repository.RoomRepository;
import org.akusher.staybook.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional("userTransactionManager")
public class FavoriteService {
    private final UserRepository users;
    private final RoomRepository rooms;

    public List<Long> list(Long userId) {
        var ids = users.favoriteIds(userId);
        if (ids.isEmpty()) return ids;
        // Rooms live in a separate database and may have been deleted.
        var existing = rooms.existingIds(ids);
        return ids.stream().filter(existing::contains).toList();
    }

    public void save(Long userId, Long roomId) {
        if (!rooms.existsById(roomId)) throw new ResourceNotFoundException("Room not found");
        users.saveFavorite(userId, roomId);
    }

    public void remove(Long userId, Long roomId) {
        users.removeFavorite(userId, roomId);
    }
}
