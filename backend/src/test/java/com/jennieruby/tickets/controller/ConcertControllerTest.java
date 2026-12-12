package com.jennieruby.tickets.controller;

import com.jennieruby.tickets.model.Concert;
import com.jennieruby.tickets.model.Seat;
import com.jennieruby.tickets.repository.ConcertRepository;
import com.jennieruby.tickets.repository.SeatRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ConcertController.class)
class ConcertControllerTest {

    @Autowired MockMvc mvc;
    @MockBean ConcertRepository concerts;
    @MockBean SeatRepository seats;

    private Concert show(long id, String artist, int totalSeats) {
        return new Concert(id, artist, artist + " live", "Seoul", "Arena",
                LocalDateTime.of(2027, 6, 12, 18, 0), totalSeats, totalSeats);
    }

    @Test
    void smallShowReturnsItsWholeSeatMap() throws Exception {
        when(concerts.findById(5L)).thenReturn(Optional.of(show(5, "BLACKPINK", 25)));
        when(seats.findByConcertIdOrderByRowLabelAscSeatNumberAsc(5L))
                .thenReturn(List.of(new Seat(1L, 5L, "VIP", "A", 1, new BigDecimal("25000.00"))));

        mvc.perform(get("/api/concerts/5/seats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].rowLabel").value("A"))
                .andExpect(jsonPath("$[0].bookingId").doesNotExist());
    }

    @Test
    void stadiumShowMustBeLoadedOneBlockAtATime() throws Exception {
        when(concerts.findById(6L)).thenReturn(Optional.of(show(6, "BTS", 50_000)));

        mvc.perform(get("/api/concerts/6/seats"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("block")));
    }

    @Test
    void stadiumBlockReturnsOnlyThatBlocksSeats() throws Exception {
        when(concerts.findById(6L)).thenReturn(Optional.of(show(6, "BTS", 50_000)));
        when(seats.findByConcertIdAndBlockNameOrderByRowLabelAscSeatNumberAsc(6L, "F1"))
                .thenReturn(List.of(new Seat(10L, 6L, "VIP", "F1", "A", 1, new BigDecimal("15000.00"))));

        mvc.perform(get("/api/concerts/6/seats").param("block", "F1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].blockName").value("F1"));
        verify(seats).findByConcertIdAndBlockNameOrderByRowLabelAscSeatNumberAsc(6L, "F1");
    }

    @Test
    void unknownConcertIsNotFound() throws Exception {
        when(concerts.findById(99L)).thenReturn(Optional.empty());

        mvc.perform(get("/api/concerts/99/blocks")).andExpect(status().isNotFound());
    }
}
