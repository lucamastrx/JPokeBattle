package it.jpokebattle.model;

import it.jpokebattle.model.leaderboard.LeaderboardEntry;
import it.jpokebattle.model.pokemon.OwnedPokemon;
import it.jpokebattle.model.pokemon.Pokedex;

import java.util.List;
import java.util.Optional;

/**
 * Where progress is saved. The model only knows this interface; the file-based implementation lives in
 * {@code it.jpokebattle.persistence}. Implementations do not throw exceptions: a failed save must not
 * stop the game.
 */
public interface GameStorage {

    /**
     * @param pokedex catalog used to rebuild species and moves
     * @return the saved team, or empty if there is none (or it cannot be read)
     */
    Optional<List<OwnedPokemon>> loadTeam(Pokedex pokedex);

    /** @param team the team to save */
    void saveTeam(List<OwnedPokemon> team);

    /** @return the saved results (empty list if there are none) */
    List<LeaderboardEntry> loadLeaderboard();

    /** @param entries the results to save */
    void saveLeaderboard(List<LeaderboardEntry> entries);
}
