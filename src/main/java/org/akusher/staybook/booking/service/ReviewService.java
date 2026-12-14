package org.akusher.staybook.booking.service;

import lombok.RequiredArgsConstructor;
import org.akusher.staybook.booking.repository.BookingRepository;
import org.akusher.staybook.exception.BadRequestException;
import org.akusher.staybook.exception.DuplicateResourceException;
import org.akusher.staybook.exception.ResourceNotFoundException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(transactionManager = "bookingTransactionManager", readOnly = true)
public class ReviewService {
    private final BookingRepository bookings;

    public List<BookingRepository.Rating> ratings() {
        return bookings.ratings();
    }

    public List<BookingRepository.Review> reviews(Long roomId) {
        return bookings.reviews(roomId);
    }

    public List<Long> reviewedBookings(Long userId) {
        return bookings.reviewedBookings(userId);
    }

    @Transactional("bookingTransactionManager")
    public void publish(Long userId, Long bookingId, int rating, String comment) {
        var booking = bookings.lockForUpdate(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));
        if (!booking.getUserId().equals(userId)) {
            throw new AccessDeniedException("This reservation belongs to another guest");
        }
        if (!"CONFIRMED".equals(booking.getStatus()) || booking.getCheckOutDate().isAfter(StayDates.today())) {
            throw new BadRequestException("Only completed confirmed stays can be reviewed");
        }
        if (bookings.addReview(bookingId, rating, comment.strip()) == 0) {
            throw new DuplicateResourceException("This stay has already been reviewed");
        }
    }
}
