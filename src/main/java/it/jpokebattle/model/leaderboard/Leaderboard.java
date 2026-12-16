package it.jpokebattle.model.leaderboard;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/**
 * Leaderboard of the {@value #MAX_ENTRIES} best results, sorted by wins
 * (on equal wins, the most recent result comes first).
 */
public class Leaderboard {

    public static final int MAX_ENTRIES = 10;

    static final Comparator<LeaderboardEntry> ORDER = Comparator
            .comparingInt(LeaderboardEntry::wins).reversed()
            .thenComparing(LeaderboardEntry::date, Comparator.reverseOrder());

    private final List<LeaderboardEntry> entries = new ArrayList<>();

    public Leaderboard() {
    }

    /** @param initial results already saved (they may be more than ten or unsorted) */
    public Leaderboard(Collection<LeaderboardEntry> initial) {
        entries.addAll(initial);
        normalize();
    }

    /**
     * Adds a result.
     *
     * @param entry the result
     * @return {@code true} if the result made it into the top ten
     */
    public boolean add(LeaderboardEntry entry) {
        entries.add(entry);
        normalize();
        return entries.contains(entry);
    }

    /** @return the results in leaderboard order (read only) */
    public List<LeaderboardEntry> getEntries() {
        return List.copyOf(entries);
    }

    private void normalize() {
        entries.sort(ORDER);
        while (entries.size() > MAX_ENTRIES) {
            entries.removeLast();
        }
    }
}
