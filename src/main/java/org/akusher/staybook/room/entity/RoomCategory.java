package org.akusher.staybook.room.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;

@Getter
@Entity
@Table(name = "room_categories")
public class RoomCategory {
    @Id
    private String name;
}
