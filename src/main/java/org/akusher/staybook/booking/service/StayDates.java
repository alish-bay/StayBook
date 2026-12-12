package org.akusher.staybook.booking.service;

import org.akusher.staybook.exception.BadRequestException;

import java.time.LocalDate;
import java.time.ZoneId;

public final class StayDates {
    private StayDates() {}

    public static LocalDate today() {
        return LocalDate.now(ZoneId.of("Asia/Qyzylorda"));
    }

    public static void validate(LocalDate arrival, LocalDate departure) {
        if (!departure.isAfter(arrival)) {
            throw new BadRequestException("Check-out date must be strictly after check-in date");
        }
        if (arrival.isBefore(today())) {
            throw new BadRequestException("Check-in cannot be in the past");
        }
    }
}
