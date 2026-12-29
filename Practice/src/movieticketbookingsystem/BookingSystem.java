package movieticketbookingsystem;

import java.time.LocalDateTime;
import java.util.*;

/*
    Requirements:
    1. Users can search by movie and get showtimes.
    2. Users can browse movies at a theatre.
    3. Users can book seats (can book multiple seats in single transaction) and get reservation
        confirmation id.
    4. Users can cancel reservation.
    5. System should handle concurrent bookings.
    6. Seat layout is standard for all screens across all theatres.

    Core Entities:
    1. BookingSystem - Orchestrator
                       Maintains Theatres and booking flow
    2. Theatre - Maintains Showtimes
    3. Showtime - Maintains screen, movie, time, reservations
    4. Movie - Record with title and other metadata
    5. Reservation - Record with Showtime backreference for O(1) lookup in cancellation flow

    NOTE: Screen and Seat can be strings as they dont have any lifecycle/state for the given requirements

    APIs

    1. searchMovies(title) -> List<Showtime>
    2. getShowtimesAtTheatre(theatre) -> List<Showtime>
    3. book(showtime, seats) -> reservationId
    4. cancel(reservationId)


 */
public class BookingSystem {
    private final List<Theater> theaters;
    private final Map<String, Movie> moviesById;
    private final Map<String, List<Showtime>> showtimesByMovieId;
    private final Map<String, Showtime> showtimesById;
    private final Map<String, Reservation> reservationsById;

    public BookingSystem(List<Theater> theaters) {
        this.theaters = theaters;
        this.moviesById = new HashMap<>();
        this.showtimesByMovieId = new HashMap<>();
        this.showtimesById = new HashMap<>();
        this.reservationsById = new HashMap<>();

        for (Theater theater : theaters) {
            for (Showtime showtime : theater.getShowtimes()) {
                Movie movie = showtime.getMovie();
                moviesById.put(movie.getId(), movie);
                showtimesById.put(showtime.getId(), showtime);

                showtimesByMovieId
                        .computeIfAbsent(movie.getId(), k -> new ArrayList<>())
                        .add(showtime);
            }
        }
    }

    public List<Showtime> searchMovies(String title) {
        if (title == null || title.isEmpty()) {
            return new ArrayList<>();
        }

        List<Showtime> results = new ArrayList<>();
        String searchLower = title.toLowerCase();
        LocalDateTime now = LocalDateTime.now();

        for (Movie movie : moviesById.values()) {
            if (movie.getTitle().toLowerCase().contains(searchLower)) {
                List<Showtime> movieShowtimes = showtimesByMovieId.get(movie.getId());
                if (movieShowtimes != null) {
                    for (Showtime showtime : movieShowtimes) {
                        if (showtime.getDatetime().isAfter(now)) {
                            results.add(showtime);
                        }
                    }
                }
            }
        }

        return results;
    }

    public List<Showtime> getShowtimesAtTheater(Theater theater) {
        if (theater == null) {
            return new ArrayList<>();
        }

        List<Showtime> results = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();

        for (Showtime showtime : theater.getShowtimes()) {
            if (showtime.getDatetime().isAfter(now)) {
                results.add(showtime);
            }
        }

        return results;
    }

    public Reservation book(String showtimeId, List<String> seatIds) {
        if (showtimeId == null || seatIds == null || seatIds.isEmpty()) {
            throw new IllegalArgumentException("Invalid booking request");
        }

        Showtime showtime = showtimesById.get(showtimeId);
        if (showtime == null) {
            throw new NoSuchElementException("Showtime not found: " + showtimeId);
        }

        Reservation reservation = new Reservation(
                UUID.randomUUID().toString(),
                showtime,
                seatIds
        );

        showtime.book(reservation);

        reservationsById.put(reservation.getConfirmationId(), reservation);

        return reservation;
    }

    public void cancelReservation(String confirmationId) {
        if (confirmationId == null || confirmationId.isEmpty()) {
            throw new IllegalArgumentException("Invalid confirmation ID");
        }

        Reservation reservation = reservationsById.get(confirmationId);
        if (reservation == null) {
            throw new NoSuchElementException("Reservation not found: " + confirmationId);
        }

        Showtime showtime = reservation.getShowtime();
        showtime.cancel(reservation);

        reservationsById.remove(confirmationId);
    }
}

