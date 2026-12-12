package org.akusher.staybook.dto;

import jakarta.validation.constraints.*;
import lombok.Builder;

import java.time.LocalDate;

@Builder
public record BookingRequestDto(
        @NotNull @Positive Long roomId,
        @NotNull LocalDate checkInDate,
        @NotNull LocalDate checkOutDate,
        @NotNull @Positive Integer guests,
        @Size(max = 201) String contactName,
        @Email @Size(max = 150) String contactEmail,
        @Size(max = 50) String contactPhone,
        @Size(max = 1000) String specialRequests
) {}
