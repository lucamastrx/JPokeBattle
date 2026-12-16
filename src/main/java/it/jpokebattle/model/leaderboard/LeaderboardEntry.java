package it.jpokebattle.model.leaderboard;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * The result of a series of battles.
 *
 * @param date date and time the series ended
 * @param wins number of battles won in a row
 * @param team names of the Pokémon in the team
 */
public record LeaderboardEntry(LocalDateTime date, int wins, List<String> team) {

    public LeaderboardEntry {
        Objects.requireNonNull(date, "date");
        if (wins < 0) {
            throw new IllegalArgumentException("Wins cannot be negative");
        }
        team = team == null ? List.of() : List.copyOf(team);
    }
}
