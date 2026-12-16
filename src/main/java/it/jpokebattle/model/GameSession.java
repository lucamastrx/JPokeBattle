package it.jpokebattle.model;

import it.jpokebattle.model.battle.Battle;
import it.jpokebattle.model.leaderboard.Leaderboard;
import it.jpokebattle.model.leaderboard.LeaderboardEntry;
import it.jpokebattle.model.player.BotPlayer;
import it.jpokebattle.model.player.BotPlayerFactory;
import it.jpokebattle.model.player.HumanPlayer;
import it.jpokebattle.model.pokemon.Pokedex;
import it.jpokebattle.model.pokemon.Pokemon;
import it.jpokebattle.model.pokemon.PokemonFactory;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;
import java.util.random.RandomGenerator;

/**
 * Game state for the whole life of the application: the player, the leaderboard and the ongoing series of
 * battles. A series starts from the menu and goes on, battle after battle, until the player loses or
 * forfeits; the team is not healed between battles.
 */
public class GameSession {

    private final GameStorage storage;
    private final RandomGenerator random;
    private final Clock clock;
    private final BotPlayerFactory botFactory;
    private final HumanPlayer player;
    private final Leaderboard leaderboard;

    private boolean seriesActive;
    private int winStreak;
    private Battle currentBattle;
    private LeaderboardEntry lastResult;

    /**
     * Loads team and leaderboard from the save file; without a save file it starts with the starter team.
     *
     * @param pokedex catalog of species and moves
     * @param storage where progress is read and written
     * @param random  random generator
     * @param clock   clock for the leaderboard dates
     */
    public GameSession(Pokedex pokedex, GameStorage storage, RandomGenerator random, Clock clock) {
        Objects.requireNonNull(pokedex, "pokedex");
        this.storage = Objects.requireNonNull(storage, "storage");
        this.random = Objects.requireNonNull(random, "random");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.botFactory = new BotPlayerFactory(pokedex, random);
        this.player = storage.loadTeam(pokedex)
                .map(team -> new HumanPlayer(HumanPlayer.DEFAULT_NAME, team))
                .orElseGet(() -> HumanPlayer.withStarterTeam(pokedex));
        this.leaderboard = new Leaderboard(storage.loadLeaderboard());
    }

    /**
     * Starts a new series and prepares its first battle.
     *
     * @return the first battle
     */
    public Battle startSeries() {
        if (player.getTeam().allFainted()) {
            // Should not happen (the team is healed after a defeat), but a save file edited by hand
            // could contain only fainted Pokémon.
            player.getTeam().healAll();
        }
        seriesActive = true;
        winStreak = 0;
        return nextBattle();
    }

    /**
     * Prepares the next battle of the series with a new opponent.
     *
     * @return the new battle
     */
    public Battle nextBattle() {
        requireSeries();
        double referencePower = player.getTeam().getPokemonList().stream()
                .mapToDouble(PokemonFactory::powerOf).average().orElse(0);
        // Difficulty grows with the series: at first the opponent has a single Pokémon,
        // then one more every two wins, up to as many as the player has.
        int maxOpponentTeam = Math.min(player.getTeam().size(), 1 + winStreak / 2);
        BotPlayer opponent = botFactory.createPlayer(referencePower, maxOpponentTeam);
        currentBattle = new Battle(player, opponent, random);
        return currentBattle;
    }

    /**
     * Records the win of the current battle and saves the progress.
     * <p>
     * Edge case: if the player's last Pokémon fainted together with the opponent's (Struggle recoil),
     * the battle is won but the team cannot go on, so the series ends here. In that case
     * {@link #isSeriesActive()} becomes {@code false}.
     */
    public void recordWin() {
        requireSeries();
        if (currentBattle == null || currentBattle.getState() != Battle.State.WON) {
            throw new IllegalStateException("The current battle has not been won");
        }
        winStreak++;
        if (player.getTeam().allFainted()) {
            endSeries();
        } else {
            save();
        }
    }

    /**
     * Ends the series (defeat or forfeit), adds the result to the leaderboard and saves.
     *
     * @return the recorded result
     */
    public LeaderboardEntry endSeries() {
        requireSeries();
        LeaderboardEntry entry = new LeaderboardEntry(LocalDateTime.now(clock), winStreak,
                player.getTeam().getPokemonList().stream().map(Pokemon::getName).toList());
        leaderboard.add(entry);
        lastResult = entry;
        storage.saveLeaderboard(leaderboard.getEntries());
        seriesActive = false;
        currentBattle = null;
        save();
        return entry;
    }

    /** Heals the whole team and saves. */
    public void healTeam() {
        player.getTeam().healAll();
        save();
    }

    /** Saves the team. */
    public void save() {
        storage.saveTeam(player.getTeam().getPokemonList());
    }

    private void requireSeries() {
        if (!seriesActive) {
            throw new IllegalStateException("No series of battles in progress");
        }
    }

    public HumanPlayer getPlayer() {
        return player;
    }

    public Leaderboard getLeaderboard() {
        return leaderboard;
    }

    public boolean isSeriesActive() {
        return seriesActive;
    }

    /** @return the battles won in a row in the current series */
    public int getWinStreak() {
        return winStreak;
    }

    /** @return the result of the last finished series, if any */
    public Optional<LeaderboardEntry> getLastResult() {
        return Optional.ofNullable(lastResult);
    }

    /** @return the ongoing battle, or {@code null} outside a series */
    public Battle getCurrentBattle() {
        return currentBattle;
    }
}
