package com.jennieruby.tickets.repository;

import com.jennieruby.tickets.model.Seat;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SeatRepository extends JpaRepository<Seat, Long> {

    List<Seat> findByConcertIdOrderByRowLabelAscSeatNumberAsc(Long concertId);

    List<Seat> findByConcertIdAndBlockNameOrderByRowLabelAscSeatNumberAsc(Long concertId, String blockName);

    /** One row per block: lets a 50,000-seat stadium show a block map without loading every seat. */
    interface BlockRow {
        String getBlockName();
        String getSection();
        Number getPrice();
        Number getTotal();
        Number getAvailable();
    }

    @Query(value = """
            SELECT block_name AS blockName, MIN(section) AS section, MIN(price) AS price,
                   COUNT(*) AS total, SUM(status = 'AVAILABLE') AS available
            FROM seats
            WHERE concert_id = :concertId
            GROUP BY block_name
            ORDER BY MIN(id)
            """, nativeQuery = true)
    List<BlockRow> blockSummary(@Param("concertId") Long concertId);

    List<Seat> findByBookingId(Long bookingId);

    /** SELECT ... FOR UPDATE: two fans clicking the same seat can't both get it. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Seat s WHERE s.concertId = :concertId AND s.id IN :ids")
    List<Seat> lockSeats(@Param("concertId") Long concertId, @Param("ids") List<Long> ids);
}
