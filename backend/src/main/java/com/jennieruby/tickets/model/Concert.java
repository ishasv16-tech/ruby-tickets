package com.jennieruby.tickets.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "concerts")
public class Concert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String artist;
    private String title;
    private String city;
    private String venue;
    private LocalDateTime showDate;
    private int totalSeats;
    private int availableSeats;   // maintained by the trg_seat_availability trigger

    protected Concert() { }

    public Concert(Long id, String artist, String title, String city, String venue,
                   LocalDateTime showDate, int totalSeats, int availableSeats) {
        this.id = id;
        this.artist = artist;
        this.title = title;
        this.city = city;
        this.venue = venue;
        this.showDate = showDate;
        this.totalSeats = totalSeats;
        this.availableSeats = availableSeats;
    }

    public Long getId() { return id; }
    public String getArtist() { return artist; }
    public String getTitle() { return title; }
    public String getCity() { return city; }
    public String getVenue() { return venue; }
    public LocalDateTime getShowDate() { return showDate; }
    public int getTotalSeats() { return totalSeats; }
    public int getAvailableSeats() { return availableSeats; }
}
