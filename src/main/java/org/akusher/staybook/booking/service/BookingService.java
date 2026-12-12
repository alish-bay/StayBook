package org.akusher.staybook.booking.service;

import lombok.RequiredArgsConstructor;
import org.akusher.staybook.booking.entity.Booking;
import org.akusher.staybook.booking.repository.BookingRepository;
import org.akusher.staybook.dto.*;
import org.akusher.staybook.exception.BadRequestException;
import org.akusher.staybook.exception.DuplicateResourceException;
import org.akusher.staybook.exception.ResourceNotFoundException;
import org.akusher.staybook.room.entity.Room;
import org.akusher.staybook.room.repository.RoomRepository;
import org.akusher.staybook.user.entity.User;
import org.akusher.staybook.user.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BookingService {

    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;
    private final RoomRepository roomRepository;

    @Transactional(transactionManager = "bookingTransactionManager", readOnly = true)
    public List<BookingResponseDto> getAllBookings() {
        return bookingRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(transactionManager = "bookingTransactionManager", readOnly = true)
    public BookingResponseDto getBookingById(Long id) {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + id));
        return mapToResponse(booking);
    }

    public List<BookingResponseDto> getBookingsByUserId(Long userId) {
        // Cross-database verification: ensure user exists in staybook_user_db
        if (!userRepository.existsById(userId)) {
            throw new ResourceNotFoundException("User not found with id: " + userId);
        }

        return bookingRepository.findByUserId(userId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(transactionManager = "bookingTransactionManager")
    public BookingResponseDto createBooking(User user, Room room, BookingRequestDto request) {
        StayDates.validate(request.checkInDate(), request.checkOutDate());
        if (!room.getIsActive()) {
            throw new BadRequestException("Room is under maintenance");
        }
        if (request.guests() < 1 || request.guests() > room.getCapacity()) {
            throw new BadRequestException("Guest count must be between 1 and " + room.getCapacity());
        }
        if (bookingRepository.occupiedRooms(request.checkInDate(), request.checkOutDate()).contains(room.getId())) {
            throw new DuplicateResourceException("Room is already reserved for these dates");
        }

        long nights = ChronoUnit.DAYS.between(request.checkInDate(), request.checkOutDate());
        BigDecimal total = room.getPricePerNight().multiply(BigDecimal.valueOf(nights));
        if (total.compareTo(new BigDecimal("99999999.99")) > 0) {
            throw new BadRequestException("Total exceeds the supported price range");
        }
        Booking booking = Booking.builder()
                .userId(user.getId())
                .roomId(room.getId())
                .checkInDate(request.checkInDate())
                .checkOutDate(request.checkOutDate())
                .guests(request.guests())
                .contactName(contact(request.contactName(), user.getFirstName() + " " + user.getLastName()))
                .contactEmail(contact(request.contactEmail(), user.getEmail()))
                .contactPhone(contact(request.contactPhone(), user.getPhone()))
                .specialRequests(request.specialRequests())
                .totalPrice(total)
                .status("PENDING")
                .build();
        // The PostgreSQL exclusion constraint also covers concurrent inserts after the availability check.
        return mapToResponse(bookingRepository.saveAndFlush(booking));
    }

    private String contact(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.strip();
    }

    @Transactional("bookingTransactionManager")
    public BookingResponseDto cancelOwn(Long id, Long userId) {
        Booking booking = lockBooking(id);
        if (!booking.getUserId().equals(userId)) {
            throw new AccessDeniedException("This reservation belongs to another guest");
        }
        if (!booking.getCheckInDate().isAfter(StayDates.today())) {
            throw new BadRequestException("Guests can only cancel upcoming stays");
        }
        booking.setStatus("CANCELLED");
        return mapToResponse(booking);
    }

    @Transactional("bookingTransactionManager")
    public BookingResponseDto changeStatus(Long id, String status) {
        Booking booking = lockBooking(id);
        if (booking.getStatus().equals(status)) {
            return mapToResponse(booking);
        }
        if ("CANCELLED".equals(booking.getStatus()) || booking.getCheckInDate().isBefore(StayDates.today())) {
            throw new DuplicateResourceException("Cannot change a cancelled or past reservation");
        }
        if (!"CONFIRMED".equals(status) && !"CANCELLED".equals(status)) {
            throw new BadRequestException("Expected CONFIRMED or CANCELLED");
        }
        booking.setStatus(status);
        return mapToResponse(booking);
    }

    private Booking lockBooking(Long id) {
        return bookingRepository.lockForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + id));
    }

    public record Metrics(long totalBookings, long availableRooms, BigDecimal revenue) {}

    public Metrics metrics() {
        var today = StayDates.today();
        var occupied = bookingRepository.occupiedRooms(today, today.plusDays(1));
        long available = roomRepository.findAll().stream()
                .filter(room -> room.getIsActive() && !occupied.contains(room.getId()))
                .count();
        return new Metrics(bookingRepository.count(), available, bookingRepository.confirmedRevenue());
    }

    @Transactional(readOnly = true)
    public UserSummaryDto getUserSummary(Long userId) {
        // 1. Fetch user from staybook_user_db
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

        // 2. Fetch all bookings for this user from staybook_booking_db
        List<Booking> userBookings = bookingRepository.findByUserId(userId);

        List<BookingDetailsDto> bookingDetailsList = new ArrayList<>();
        BigDecimal totalAmountSpent = BigDecimal.ZERO;
        long totalNightsStayed = 0;
        int confirmedBookings = 0;

        // 3. For each booking, fetch corresponding room details from staybook_room_db
        for (Booking booking : userBookings) {
            long nights = ChronoUnit.DAYS.between(booking.getCheckInDate(), booking.getCheckOutDate());
            if (nights <= 0) {
                nights = 1;
            }

            Room room = roomRepository.findById(booking.getRoomId()).orElse(null);

            RoomSummaryDto roomSummary = null;
            if (room != null) {
                roomSummary = RoomSummaryDto.builder()
                        .roomId(room.getId())
                        .roomNumber(room.getRoomNumber())
                        .roomType(room.getRoomType())
                        .pricePerNight(room.getPricePerNight())
                        .capacity(room.getCapacity())
                        .build();
            }

            BookingDetailsDto detailsDto = BookingDetailsDto.builder()
                    .bookingId(booking.getId())
                    .checkInDate(booking.getCheckInDate())
                    .checkOutDate(booking.getCheckOutDate())
                    .numberOfNights(nights)
                    .totalPrice(booking.getTotalPrice())
                    .status(booking.getStatus())
                    .createdAt(booking.getCreatedAt())
                    .room(roomSummary)
                    .build();

            bookingDetailsList.add(detailsDto);

            if ("CONFIRMED".equalsIgnoreCase(booking.getStatus())) {
                totalAmountSpent = totalAmountSpent.add(booking.getTotalPrice());
                totalNightsStayed += nights;
                confirmedBookings++;
            }
        }

        BigDecimal averageBookingCost = BigDecimal.ZERO;
        if (confirmedBookings > 0) {
            averageBookingCost = totalAmountSpent.divide(BigDecimal.valueOf(confirmedBookings), 2, RoundingMode.HALF_UP);
        }

        return UserSummaryDto.builder()
                .userId(user.getId())
                .fullName(user.getFirstName() + " " + user.getLastName())
                .email(user.getEmail())
                .phone(user.getPhone())
                .role(user.getRole())
                .totalBookings(userBookings.size())
                .confirmedBookings(confirmedBookings)
                .totalNightsStayed(totalNightsStayed)
                .totalAmountSpent(totalAmountSpent)
                .averageBookingCost(averageBookingCost)
                .bookings(bookingDetailsList)
                .build();
    }

    private BookingResponseDto mapToResponse(Booking booking) {
        return BookingResponseDto.builder()
                .id(booking.getId())
                .userId(booking.getUserId())
                .numberOfNights(ChronoUnit.DAYS.between(booking.getCheckInDate(), booking.getCheckOutDate()))
                .guests(booking.getGuests())
                .contactName(booking.getContactName())
                .contactEmail(booking.getContactEmail())
                .contactPhone(booking.getContactPhone())
                .specialRequests(booking.getSpecialRequests())
                .roomId(booking.getRoomId())
                .checkInDate(booking.getCheckInDate())
                .checkOutDate(booking.getCheckOutDate())
                .totalPrice(booking.getTotalPrice())
                .status(booking.getStatus())
                .createdAt(booking.getCreatedAt())
                .build();
    }
}
