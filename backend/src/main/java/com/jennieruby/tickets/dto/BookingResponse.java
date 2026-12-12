package com.jennieruby.tickets.dto;

import com.jennieruby.tickets.model.Booking;
import com.jennieruby.tickets.model.Concert;
import com.jennieruby.tickets.model.Seat;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record BookingResponse(
        String reference,
        Long concertId,
        String artist,
        String concertTitle,
        String city,
        String venue,
        LocalDateTime showDate,
        String customerName,
        String email,
        List<String> seats,
        BigDecimal totalAmount,
        String status,
        LocalDateTime createdAt) {

    public static BookingResponse of(Booking booking, Concert concert, List<Seat> seats) {
        return new BookingResponse(
                booking.getReference(),
                concert.getId(),
                concert.getArtist(),
                concert.getTitle(),
                concert.getCity(),
                concert.getVenue(),
                concert.getShowDate(),
                booking.getCustomerName(),
                booking.getEmail(),
                seats.stream().map(s -> s.getSection() + " " + s.label()).toList(),
                booking.getTotalAmount(),
                booking.getStatus().name(),
                booking.getCreatedAt());
    }
}
