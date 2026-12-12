package org.akusher.staybook.booking.service;

import org.akusher.staybook.dto.BookingRequestDto;
import org.akusher.staybook.dto.BookingResponseDto;
import org.akusher.staybook.exception.ResourceNotFoundException;
import org.akusher.staybook.room.repository.RoomRepository;
import org.akusher.staybook.user.repository.UserRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class BookingCheckout {
    private final UserRepository users;
    private final RoomRepository rooms;
    private final BookingService bookings;
    private final TransactionTemplate roomTransaction;

    public BookingCheckout(UserRepository users, RoomRepository rooms, BookingService bookings,
                           @Qualifier("roomTransactionManager") PlatformTransactionManager manager) {
        this.users = users;
        this.rooms = rooms;
        this.bookings = bookings;
        this.roomTransaction = new TransactionTemplate(manager);
    }

    // Hold shared locks in both source databases until the booking database commits.
    @Transactional("userTransactionManager")
    public BookingResponseDto reserve(Long userId, BookingRequestDto request) {
        var user = users.lockForBooking(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (!"USER".equals(user.getRole())) {
            throw new AccessDeniedException("Guest account required");
        }
        return roomTransaction.execute(transaction -> {
            var room = rooms.lockForBooking(request.roomId())
                    .orElseThrow(() -> new ResourceNotFoundException("Room not found"));
            return bookings.createBooking(user, room, request);
        });
    }
}
