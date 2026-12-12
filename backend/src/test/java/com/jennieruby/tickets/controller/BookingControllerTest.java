package com.jennieruby.tickets.controller;

import com.jennieruby.tickets.dto.BookingResponse;
import com.jennieruby.tickets.exception.ApiException;
import com.jennieruby.tickets.service.BookingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BookingController.class)
class BookingControllerTest {

    @Autowired MockMvc mvc;
    @MockBean BookingService service;

    private BookingResponse sample() {
        return new BookingResponse("RBY-ABC123", 1L, "Jennie", "Jennie - Ruby Live", "Seoul", "Seoul Dome Arena",
                LocalDateTime.of(2027, 3, 14, 19, 0), "Test Fan", "fan@example.com",
                List.of("VIP A1"), new BigDecimal("12000.00"), "CONFIRMED", LocalDateTime.now());
    }

    @Test
    void createReturns201WithReference() throws Exception {
        when(service.book(any())).thenReturn(sample());

        mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"concertId\":1,\"customerName\":\"Test Fan\",\"email\":\"fan@example.com\",\"seatIds\":[1]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reference").value("RBY-ABC123"))
                .andExpect(jsonPath("$.seats[0]").value("VIP A1"));
    }

    @Test
    void badEmailAndNoSeatsReturn400() throws Exception {
        mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"concertId\":1,\"customerName\":\"Test Fan\",\"email\":\"not-an-email\",\"seatIds\":[]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("email")))
                .andExpect(jsonPath("$.message").value(containsString("seatIds")));

        verifyNoInteractions(service);
    }

    @Test
    void unknownReferenceReturns404() throws Exception {
        when(service.find("RBY-NOPE00")).thenThrow(ApiException.notFound("No booking with reference RBY-NOPE00"));

        mvc.perform(get("/api/bookings/RBY-NOPE00"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("No booking with reference RBY-NOPE00"));
    }
}
