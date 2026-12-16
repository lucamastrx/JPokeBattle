package it.jpokebattle.model.leaderboard;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LeaderboardTest {

    private static final LocalDateTime T0 = LocalDateTime.of(2024, 9, 13, 21, 0);

    private static LeaderboardEntry entry(int wins, int minutes) {
        return new LeaderboardEntry(T0.plusMinutes(minutes), wins, List.of("Charmander"));
    }

    @Test
    void keepsOnlyTheTenBestResults() {
        List<LeaderboardEntry> initial = new ArrayList<>();
        for (int i = 0; i < 15; i++) {
            initial.add(entry(i, i));
        }
        Leaderboard leaderboard = new Leaderboard(initial);
        assertEquals(Leaderboard.MAX_ENTRIES, leaderboard.getEntries().size());
        assertEquals(14, leaderboard.getEntries().getFirst().wins());
        assertEquals(5, leaderboard.getEntries().getLast().wins());
        assertFalse(leaderboard.add(entry(1, 100)));
        assertTrue(leaderboard.add(entry(20, 100)));
        assertEquals(20, leaderboard.getEntries().getFirst().wins());
    }

    @Test
    void tiesShowTheMostRecentFirst() {
        Leaderboard leaderboard = new Leaderboard();
        leaderboard.add(entry(3, 0));
        leaderboard.add(entry(3, 10));
        assertEquals(T0.plusMinutes(10), leaderboard.getEntries().getFirst().date());
    }
}
