package org.akusher.staybook.booking.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.akusher.staybook.auth.AuthService.Account;
import org.akusher.staybook.booking.service.BookingCheckout;
import org.akusher.staybook.booking.service.BookingService;
import org.akusher.staybook.dto.BookingRequestDto;
import org.akusher.staybook.dto.BookingResponseDto;
import org.akusher.staybook.dto.UserSummaryDto;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;
    private final BookingCheckout checkout;

    public record StatusUpdate(@NotNull @Pattern(regexp = "CONFIRMED|CANCELLED") String status) {}

    @GetMapping("/bookings/my")
    public List<BookingResponseDto> myBookings(@AuthenticationPrincipal Account account) {
        return bookingService.getBookingsByUserId(account.id());
    }

    @PutMapping("/bookings/{id}/cancel")
    public BookingResponseDto cancel(@PathVariable Long id, @AuthenticationPrincipal Account account) {
        return bookingService.cancelOwn(id, account.id());
    }

    @PutMapping("/admin/bookings/{id}/status")
    public BookingResponseDto changeStatus(@PathVariable Long id, @Valid @RequestBody StatusUpdate update) {
        return bookingService.changeStatus(id, update.status());
    }

    @GetMapping("/admin/metrics")
    public BookingService.Metrics metrics() {
        return bookingService.metrics();
    }

    @GetMapping({"/bookings", "/admin/bookings"})
    public ResponseEntity<List<BookingResponseDto>> getAllBookings() {
        return ResponseEntity.ok(bookingService.getAllBookings());
    }

    @GetMapping("/bookings/{id}")
    public ResponseEntity<BookingResponseDto> getBookingById(@PathVariable Long id) {
        return ResponseEntity.ok(bookingService.getBookingById(id));
    }

    @PostMapping("/bookings")
    public ResponseEntity<BookingResponseDto> createBooking(@Valid @RequestBody BookingRequestDto dto,
                                                             @AuthenticationPrincipal Account account) {
        BookingResponseDto created = checkout.reserve(account.id(), dto);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @DeleteMapping("/bookings/{id}")
    public ResponseEntity<Void> deleteBooking(@PathVariable Long id) {
        bookingService.changeStatus(id, "CANCELLED");
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/bookings/user/{userId}")
    public ResponseEntity<List<BookingResponseDto>> getBookingsByUserId(@PathVariable Long userId) {
        return ResponseEntity.ok(bookingService.getBookingsByUserId(userId));
    }

    @GetMapping("/users/{userId}/summary")
    public ResponseEntity<UserSummaryDto> getUserSummary(@PathVariable Long userId) {
        return ResponseEntity.ok(bookingService.getUserSummary(userId));
    }
}
