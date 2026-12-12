package com.jennieruby.tickets.controller;

import com.jennieruby.tickets.dto.BookingRequest;
import com.jennieruby.tickets.dto.BookingResponse;
import com.jennieruby.tickets.service.BookingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService service;

    public BookingController(BookingService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<BookingResponse> create(@Valid @RequestBody BookingRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.book(request));
    }

    @GetMapping("/{reference}")
    public BookingResponse get(@PathVariable String reference) {
        return service.find(reference);
    }

    @GetMapping
    public List<BookingResponse> byEmail(@RequestParam String email) {
        return service.findByEmail(email);
    }

    @DeleteMapping("/{reference}")
    public BookingResponse cancel(@PathVariable String reference) {
        return service.cancel(reference);
    }
}
