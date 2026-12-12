package org.akusher.staybook.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoomRequestDto {

    @NotBlank(message = "Room number is required")
    @Size(max = 50)
    private String roomNumber;

    @NotBlank(message = "Room type is required (e.g., STANDARD, DELUXE, SUITE)")
    @Size(max = 50)
    private String roomType;

    @NotNull(message = "Price per night is required")
    @DecimalMin(value = "0.0", inclusive = false, message = "Price per night must be greater than zero")
    @Digits(integer = 8, fraction = 2)
    private BigDecimal pricePerNight;

    @NotNull(message = "Capacity is required")
    @Min(value = 1, message = "Capacity must be at least 1 person")
    private Integer capacity;

    private Boolean isActive;

    @Size(max = 2000)
    private String description;

    @Size(max = 40)
    private List<@NotBlank @Size(max = 80) String> amenities;

    @Size(max = 20)
    private List<@NotBlank @Size(max = 2048) @Pattern(regexp = "https?://[^ ]+") String> images;
}
