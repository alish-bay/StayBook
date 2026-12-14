package org.akusher.staybook.booking.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.akusher.staybook.auth.AuthService.Account;
import org.akusher.staybook.booking.repository.BookingRepository;
import org.akusher.staybook.booking.service.ReviewService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
public class ReviewController {
    private final ReviewService reviews;

    public record Feedback(@NotNull @Min(1) @Max(5) @Digits(integer = 1, fraction = 0) BigDecimal rating,
                           @NotBlank @Size(max = 1000) String comment) {}

    @GetMapping("/ratings")
    public List<BookingRepository.Rating> ratings() {
        return reviews.ratings();
    }

    @GetMapping("/rooms/{roomId}/reviews")
    public List<BookingRepository.Review> list(@PathVariable Long roomId) {
        return reviews.reviews(roomId);
    }

    @GetMapping("/reviews/my")
    public List<Long> mine(@AuthenticationPrincipal Account account) {
        return reviews.reviewedBookings(account.id());
    }

    @PostMapping("/bookings/{id}/review")
    @ResponseStatus(HttpStatus.CREATED)
    public void publish(@AuthenticationPrincipal Account account, @PathVariable Long id,
                        @Valid @RequestBody Feedback feedback) {
        reviews.publish(account.id(), id, feedback.rating().intValueExact(), feedback.comment());
    }
}
