package org.akusher.staybook.room.service;

import lombok.RequiredArgsConstructor;
import org.akusher.staybook.booking.repository.BookingRepository;
import org.akusher.staybook.booking.service.StayDates;
import org.akusher.staybook.dto.RoomRequestDto;
import org.akusher.staybook.dto.RoomResponseDto;
import org.akusher.staybook.exception.BadRequestException;
import org.akusher.staybook.exception.DuplicateResourceException;
import org.akusher.staybook.exception.ResourceNotFoundException;
import org.akusher.staybook.room.entity.Room;
import org.akusher.staybook.room.repository.CategoryRepository;
import org.akusher.staybook.room.repository.RoomRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class RoomService {

    private final RoomRepository roomRepository;
    private final BookingRepository bookingRepository;
    private final CategoryRepository categories;

    public List<RoomResponseDto> available(LocalDate arrival, LocalDate departure, int guests,
                                           String roomType, BigDecimal minPrice, BigDecimal maxPrice,
                                           List<String> amenities) {
        StayDates.validate(arrival, departure);
        if (guests < 1 || minPrice.signum() < 0 || (maxPrice != null && minPrice.compareTo(maxPrice) > 0)) {
            throw new BadRequestException("Invalid guest count or price range");
        }
        String type = roomType == null || roomType.isBlank() ? null : roomType.strip().toUpperCase(Locale.ROOT);
        var occupied = bookingRepository.occupiedRooms(arrival, departure);
        return roomRepository.search(guests, type, minPrice, maxPrice).stream()
                .filter(room -> !occupied.contains(room.getId()))
                .filter(room -> amenities == null || List.of(room.getAmenities()).containsAll(amenities))
                .map(this::mapToResponse)
                .toList();
    }

    private void applyDetails(Room room, RoomRequestDto dto) {
        if (dto.getDescription() != null) {
            room.setDescription(dto.getDescription().strip());
        }
        if (dto.getImages() != null) {
            room.setImages(dto.getImages().toArray(String[]::new));
        }
        if (dto.getAmenities() != null) {
            room.setAmenities(dto.getAmenities().toArray(String[]::new));
        }
    }

    @Transactional(transactionManager = "roomTransactionManager", readOnly = true)
    public List<RoomResponseDto> getAllRooms() {
        return roomRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(transactionManager = "roomTransactionManager", readOnly = true)
    public RoomResponseDto getRoomById(Long id) {
        Room room = roomRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Room not found with id: " + id));
        return mapToResponse(room);
    }

    @Transactional(transactionManager = "roomTransactionManager")
    public RoomResponseDto createRoom(RoomRequestDto dto) {
        String trimmedRoomNumber = dto.getRoomNumber().trim();
        if (roomRepository.existsByRoomNumber(trimmedRoomNumber)) {
            throw new DuplicateResourceException("Room with number '" + trimmedRoomNumber + "' already exists");
        }

        Room room = Room.builder()
                .roomNumber(trimmedRoomNumber)
                .roomType(dto.getRoomType().trim().toUpperCase(Locale.ROOT))
                .pricePerNight(dto.getPricePerNight())
                .capacity(dto.getCapacity())
                .isActive(dto.getIsActive() != null ? dto.getIsActive() : true)
                .build();

        applyDetails(room, dto);
        categories.ensureCategory(room.getRoomType());
        Room savedRoom = roomRepository.save(room);
        return mapToResponse(savedRoom);
    }

    @Transactional(transactionManager = "roomTransactionManager")
    public RoomResponseDto updateRoom(Long id, RoomRequestDto dto) {
        Room room = roomRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Room not found with id: " + id));

        String trimmedRoomNumber = dto.getRoomNumber().trim();
        if (roomRepository.existsByRoomNumberAndIdNot(trimmedRoomNumber, id)) {
            throw new DuplicateResourceException("Room with number '" + trimmedRoomNumber + "' already exists");
        }

        room.setRoomNumber(trimmedRoomNumber);
        String type = dto.getRoomType().trim().toUpperCase(Locale.ROOT);
        categories.ensureCategory(type);
        room.setRoomType(type);
        room.setPricePerNight(dto.getPricePerNight());
        room.setCapacity(dto.getCapacity());
        if (dto.getIsActive() != null) {
            room.setIsActive(dto.getIsActive());
        }

        applyDetails(room, dto);
        Room updatedRoom = roomRepository.save(room);
        return mapToResponse(updatedRoom);
    }

    @Transactional(transactionManager = "roomTransactionManager")
    public void deleteRoom(Long id) {
        Room room = roomRepository.lockForDelete(id)
                .orElseThrow(() -> new ResourceNotFoundException("Room not found with id: " + id));
        if (bookingRepository.existsByRoomId(id)) {
            throw new DuplicateResourceException("Room has booking history. Set isActive to false instead");
        }
        roomRepository.delete(room);
    }

    private RoomResponseDto mapToResponse(Room room) {
        return RoomResponseDto.builder()
                .id(room.getId())
                .roomNumber(room.getRoomNumber())
                .roomType(room.getRoomType())
                .pricePerNight(room.getPricePerNight())
                .capacity(room.getCapacity())
                .isActive(room.getIsActive())
                .description(room.getDescription())
                .images(room.getImages())
                .amenities(room.getAmenities())
                .build();
    }
}
