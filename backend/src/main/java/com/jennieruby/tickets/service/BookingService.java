package com.jennieruby.tickets.service;

import com.jennieruby.tickets.dto.BookingRequest;
import com.jennieruby.tickets.dto.BookingResponse;
import com.jennieruby.tickets.exception.ApiException;
import com.jennieruby.tickets.model.Booking;
import com.jennieruby.tickets.model.Concert;
import com.jennieruby.tickets.model.Seat;
import com.jennieruby.tickets.repository.BookingRepository;
import com.jennieruby.tickets.repository.ConcertRepository;
import com.jennieruby.tickets.repository.SeatRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.util.List;

@Service
public class BookingService {

    private static final String REF_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private final SecureRandom random = new SecureRandom();

    private final ConcertRepository concerts;
    private final SeatRepository seats;
    private final BookingRepository bookings;
    private final int maxSeats;

    public BookingService(ConcertRepository concerts, SeatRepository seats, BookingRepository bookings,
                          @Value("${app.max-seats-per-booking:4}") int maxSeats) {
        this.concerts = concerts;
        this.seats = seats;
        this.bookings = bookings;
        this.maxSeats = maxSeats;
    }

    /** One ACID transaction: lock seats, check them, save the booking, mark seats booked. */
    @Transactional
    public BookingResponse book(BookingRequest request) {
        Concert concert = findConcert(request.concertId());

        List<Long> ids = request.seatIds().stream().distinct().toList();
        if (ids.size() > maxSeats) {
            throw ApiException.badRequest("You can book up to " + maxSeats + " seats at a time");
        }

        List<Seat> locked = seats.lockSeats(concert.getId(), ids);
        if (locked.size() != ids.size()) {
            throw ApiException.badRequest("Some of those seats are not part of this show");
        }

        List<String> taken = locked.stream().filter(s -> !s.isAvailable()).map(Seat::label).toList();
        if (!taken.isEmpty()) {
            throw ApiException.conflict("Already taken: " + String.join(", ", taken) + ". Pick other seats.");
        }

        BigDecimal total = locked.stream().map(Seat::getPrice).reduce(BigDecimal.ZERO, BigDecimal::add);
        Booking booking = bookings.save(new Booking(
                newReference(), concert.getId(),
                request.customerName().trim(), request.email().trim().toLowerCase(), total));

        locked.forEach(seat -> seat.bookFor(booking.getId()));
        seats.saveAll(locked);
        return BookingResponse.of(booking, concert, locked);
    }

    @Transactional
    public BookingResponse cancel(String reference) {
        Booking booking = findBooking(reference);
        if (booking.getStatus() == Booking.Status.CANCELLED) {
            throw ApiException.conflict("Booking " + reference + " is already cancelled");
        }
        List<Seat> held = seats.findByBookingId(booking.getId());
        held.forEach(Seat::release);
        booking.cancel();
        seats.saveAll(held);
        bookings.save(booking);
        return BookingResponse.of(booking, findConcert(booking.getConcertId()), held);
    }

    @Transactional(readOnly = true)
    public BookingResponse find(String reference) {
        return toResponse(findBooking(reference));
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> findByEmail(String email) {
        return bookings.findByEmailOrderByCreatedAtDesc(email.trim().toLowerCase())
                .stream().map(this::toResponse).toList();
    }

    private BookingResponse toResponse(Booking booking) {
        return BookingResponse.of(booking, findConcert(booking.getConcertId()), seats.findByBookingId(booking.getId()));
    }

    private Concert findConcert(Long id) {
        return concerts.findById(id).orElseThrow(() -> ApiException.notFound("No concert with id " + id));
    }

    private Booking findBooking(String reference) {
        return bookings.findByReference(reference)
                .orElseThrow(() -> ApiException.notFound("No booking with reference " + reference));
    }

    private String newReference() {
        StringBuilder sb = new StringBuilder("RBY-");
        for (int i = 0; i < 6; i++) {
            sb.append(REF_CHARS.charAt(random.nextInt(REF_CHARS.length())));
        }
        return sb.toString();
    }
}
