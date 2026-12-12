package com.jennieruby.tickets.model;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "bookings")
public class Booking {

    public enum Status { CONFIRMED, CANCELLED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String reference;
    private Long concertId;
    private String customerName;
    private String email;
    private BigDecimal totalAmount;

    @Enumerated(EnumType.STRING)
    private Status status = Status.CONFIRMED;

    private LocalDateTime createdAt = LocalDateTime.now();

    protected Booking() { }

    public Booking(String reference, Long concertId, String customerName, String email, BigDecimal totalAmount) {
        this.reference = reference;
        this.concertId = concertId;
        this.customerName = customerName;
        this.email = email;
        this.totalAmount = totalAmount;
    }

    public void cancel() {
        if (status == Status.CANCELLED) {
            throw new IllegalStateException("Booking " + reference + " is already cancelled");
        }
        status = Status.CANCELLED;
    }

    public Long getId() { return id; }
    public String getReference() { return reference; }
    public Long getConcertId() { return concertId; }
    public String getCustomerName() { return customerName; }
    public String getEmail() { return email; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public Status getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
