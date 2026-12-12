package com.jennieruby.tickets.repository;

import com.jennieruby.tickets.model.Concert;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ConcertRepository extends JpaRepository<Concert, Long> {

    /** One row per show, read from the v_concert_sales view. */
    interface SalesRow {
        Number getConcertId();
        String getArtist();
        String getCity();
        Number getSoldSeats();
        Number getAvailableSeats();
        Number getRevenue();
    }

    @Query(value = """
            SELECT concert_id AS concertId, artist, city, sold_seats AS soldSeats,
                   available_seats AS availableSeats, revenue
            FROM v_concert_sales
            ORDER BY show_date
            """, nativeQuery = true)
    List<SalesRow> salesSummary();
}
