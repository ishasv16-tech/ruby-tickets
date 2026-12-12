package com.jennieruby.tickets.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record BookingRequest(
        @NotNull Long concertId,
        @NotBlank @Size(max = 80) String customerName,
        @NotBlank @Email @Size(max = 120) String email,
        @NotEmpty List<@NotNull Long> seatIds) {
}
