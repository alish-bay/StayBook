package org.akusher.staybook.room.repository;

import org.akusher.staybook.room.entity.RoomCategory;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface CategoryRepository extends Repository<RoomCategory, String> {
    @Modifying
    @Query(value = "insert into room_categories(name) values (:name) on conflict do nothing", nativeQuery = true)
    void ensureCategory(String name);
}
