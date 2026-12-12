package com.jennieruby.tickets.controller;

import com.jennieruby.tickets.exception.ApiException;
import com.jennieruby.tickets.model.Concert;
import com.jennieruby.tickets.model.Seat;
import com.jennieruby.tickets.repository.ConcertRepository;
import com.jennieruby.tickets.repository.SeatRepository;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ConcertController {

    /** Shows bigger than this must be loaded one block at a time. */
    static final int MAX_FULL_SEAT_MAP = 500;

    private final ConcertRepository concerts;
    private final SeatRepository seats;

    public ConcertController(ConcertRepository concerts, SeatRepository seats) {
        this.concerts = concerts;
        this.seats = seats;
    }

    @GetMapping("/concerts")
    public List<Concert> all() {
        return concerts.findAll(Sort.by("showDate"));
    }

    @GetMapping("/concerts/{id}")
    public Concert one(@PathVariable Long id) {
        return find(id);
    }

    @GetMapping("/concerts/{id}/blocks")
    public List<SeatRepository.BlockRow> blocks(@PathVariable Long id) {
        find(id);
        return seats.blockSummary(id);
    }

    @GetMapping("/concerts/{id}/seats")
    public List<Seat> seats(@PathVariable Long id, @RequestParam(required = false) String block) {
        Concert concert = find(id);
        if (block != null) {
            return seats.findByConcertIdAndBlockNameOrderByRowLabelAscSeatNumberAsc(id, block);
        }
        if (concert.getTotalSeats() > MAX_FULL_SEAT_MAP) {
            throw ApiException.badRequest("This show has " + concert.getTotalSeats()
                    + " seats. Ask for one block at a time with ?block=NAME (see /blocks).");
        }
        return seats.findByConcertIdOrderByRowLabelAscSeatNumberAsc(id);
    }

    @GetMapping("/stats")
    public List<ConcertRepository.SalesRow> stats() {
        return concerts.salesSummary();
    }

    private Concert find(Long id) {
        return concerts.findById(id).orElseThrow(() -> ApiException.notFound("No concert with id " + id));
    }
}
