package com.jennieruby.tickets.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "seats")
public class Seat {

    public enum Status { AVAILABLE, BOOKED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long concertId;
    private String section;
    private String blockName = "MAIN";
    private String rowLabel;
    private int seatNumber;
    private BigDecimal price;

    @Enumerated(EnumType.STRING)
    private Status status = Status.AVAILABLE;

    @JsonIgnore
    private Long bookingId;

    protected Seat() { }

    public Seat(Long id, Long concertId, String section, String rowLabel, int seatNumber, BigDecimal price) {
        this(id, concertId, section, "MAIN", rowLabel, seatNumber, price);
    }

    public Seat(Long id, Long concertId, String section, String blockName, String rowLabel, int seatNumber, BigDecimal price) {
        this.id = id;
        this.blockName = blockName;
        this.concertId = concertId;
        this.section = section;
        this.rowLabel = rowLabel;
        this.seatNumber = seatNumber;
        this.price = price;
    }

    public boolean isAvailable() {
        return status == Status.AVAILABLE;
    }

    public void bookFor(Long bookingId) {
        if (!isAvailable()) {
            throw new IllegalStateException("Seat " + label() + " is already booked");
        }
        this.status = Status.BOOKED;
        this.bookingId = bookingId;
    }

    public void release() {
        this.status = Status.AVAILABLE;
        this.bookingId = null;
    }

    public String label() {
        String seat = rowLabel + seatNumber;
        return "MAIN".equals(blockName) ? seat : blockName + " " + seat;
    }

    public Long getId() { return id; }
    public Long getConcertId() { return concertId; }
    public String getSection() { return section; }
    public String getBlockName() { return blockName; }
    public String getRowLabel() { return rowLabel; }
    public int getSeatNumber() { return seatNumber; }
    public BigDecimal getPrice() { return price; }
    public Status getStatus() { return status; }
    public Long getBookingId() { return bookingId; }
}
