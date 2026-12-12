package org.akusher.staybook.room.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.akusher.staybook.dto.RoomRequestDto;
import org.akusher.staybook.dto.RoomResponseDto;
import org.akusher.staybook.room.service.RoomService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping({"/api/rooms", "/api/admin/rooms"})
@RequiredArgsConstructor
public class RoomController {

    private final RoomService roomService;

    @GetMapping
    public ResponseEntity<List<RoomResponseDto>> getAllRooms() {
        return ResponseEntity.ok(roomService.getAllRooms());
    }

    @GetMapping("/available")
    public List<RoomResponseDto> available(@RequestParam LocalDate checkInDate,
                                           @RequestParam LocalDate checkOutDate,
                                           @RequestParam(defaultValue = "1") int guests,
                                           @RequestParam(required = false) String roomType,
                                           @RequestParam(defaultValue = "0") BigDecimal minPrice,
                                           @RequestParam(required = false) BigDecimal maxPrice,
                                           @RequestParam(required = false) List<String> amenities) {
        return roomService.available(checkInDate, checkOutDate, guests, roomType, minPrice, maxPrice, amenities);
    }

    @GetMapping("/{id}")
    public ResponseEntity<RoomResponseDto> getRoomById(@PathVariable Long id) {
        return ResponseEntity.ok(roomService.getRoomById(id));
    }

    @PostMapping
    public ResponseEntity<RoomResponseDto> createRoom(@Valid @RequestBody RoomRequestDto dto) {
        RoomResponseDto created = roomService.createRoom(dto);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<RoomResponseDto> updateRoom(
            @PathVariable Long id,
            @Valid @RequestBody RoomRequestDto dto) {
        return ResponseEntity.ok(roomService.updateRoom(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteRoom(@PathVariable Long id) {
        roomService.deleteRoom(id);
        return ResponseEntity.noContent().build();
    }
}
