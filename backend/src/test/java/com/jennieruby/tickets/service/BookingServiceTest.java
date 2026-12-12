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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock ConcertRepository concerts;
    @Mock SeatRepository seats;
    @Mock BookingRepository bookings;

    BookingService service;
    Concert concert;

    @BeforeEach
    void setUp() {
        service = new BookingService(concerts, seats, bookings, 4);
        concert = new Concert(1L, "Jennie", "Jennie - Ruby Live", "Seoul", "Seoul Dome Arena",
                LocalDateTime.of(2027, 3, 14, 19, 0), 80, 80);
    }

    private Seat vip(long id, int number) {
        return new Seat(id, 1L, "VIP", "A", number, new BigDecimal("12000.00"));
    }

    @Test
    void booksFreeSeatsAndAddsUpThePrice() {
        Seat a1 = vip(1, 1), a2 = vip(2, 2);
        when(concerts.findById(1L)).thenReturn(Optional.of(concert));
        when(seats.lockSeats(1L, List.of(1L, 2L))).thenReturn(List.of(a1, a2));
        when(bookings.save(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));

        // duplicate id 2 should be ignored, email normalised
        BookingResponse res = service.book(new BookingRequest(1L, " Test Fan ", "Fan@Example.com ", List.of(1L, 2L, 2L)));

        assertEquals(new BigDecimal("24000.00"), res.totalAmount());
        assertEquals("fan@example.com", res.email());
        assertEquals("CONFIRMED", res.status());
        assertEquals(List.of("VIP A1", "VIP A2"), res.seats());
        assertTrue(res.reference().matches("RBY-[A-Z0-9]{6}"));
        assertFalse(a1.isAvailable());
        assertFalse(a2.isAvailable());
        verify(seats).saveAll(List.of(a1, a2));
    }

    @Test
    void refusesSeatsSomeoneElseAlreadyBooked() {
        Seat a1 = vip(1, 1);
        a1.bookFor(99L);
        when(concerts.findById(1L)).thenReturn(Optional.of(concert));
        when(seats.lockSeats(1L, List.of(1L))).thenReturn(List.of(a1));

        ApiException ex = assertThrows(ApiException.class,
                () -> service.book(new BookingRequest(1L, "Test Fan", "fan@example.com", List.of(1L))));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        verify(bookings, never()).save(any());
    }

    @Test
    void refusesMoreSeatsThanTheLimit() {
        when(concerts.findById(1L)).thenReturn(Optional.of(concert));

        ApiException ex = assertThrows(ApiException.class,
                () -> service.book(new BookingRequest(1L, "Test Fan", "fan@example.com", List.of(1L, 2L, 3L, 4L, 5L))));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        verifyNoInteractions(seats);
    }

    @Test
    void refusesSeatsFromAnotherShow() {
        when(concerts.findById(1L)).thenReturn(Optional.of(concert));
        when(seats.lockSeats(1L, List.of(1L, 500L))).thenReturn(List.of(vip(1, 1)));

        ApiException ex = assertThrows(ApiException.class,
                () -> service.book(new BookingRequest(1L, "Test Fan", "fan@example.com", List.of(1L, 500L))));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    @Test
    void unknownConcertIsNotFound() {
        when(concerts.findById(9L)).thenReturn(Optional.empty());

        ApiException ex = assertThrows(ApiException.class,
                () -> service.book(new BookingRequest(9L, "Test Fan", "fan@example.com", List.of(1L))));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
    }

    @Test
    void cancelReleasesTheSeats() {
        Booking booking = new Booking("RBY-TEST01", 1L, "Test Fan", "fan@example.com", new BigDecimal("12000.00"));
        Seat a1 = vip(1, 1);
        a1.bookFor(booking.getId());
        when(bookings.findByReference("RBY-TEST01")).thenReturn(Optional.of(booking));
        when(seats.findByBookingId(booking.getId())).thenReturn(List.of(a1));
        when(concerts.findById(1L)).thenReturn(Optional.of(concert));

        BookingResponse res = service.cancel("RBY-TEST01");

        assertEquals("CANCELLED", res.status());
        assertTrue(a1.isAvailable());
        assertEquals(List.of("VIP A1"), res.seats());
    }

    @Test
    void cancellingTwiceIsAConflict() {
        Booking booking = new Booking("RBY-TEST02", 1L, "Test Fan", "fan@example.com", new BigDecimal("4500.00"));
        booking.cancel();
        when(bookings.findByReference("RBY-TEST02")).thenReturn(Optional.of(booking));

        ApiException ex = assertThrows(ApiException.class, () -> service.cancel("RBY-TEST02"));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    void stadiumSeatsCarryTheirBlockInTheLabel() {
        Seat stadium = new Seat(7L, 2L, "S", "U12", "C", 9, new BigDecimal("3500.00"));
        assertEquals("U12 C9", stadium.label());
        assertEquals("A1", vip(1, 1).label());
    }
}
