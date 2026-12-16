package it.jpokebattle.testutil;

import it.jpokebattle.model.GameStorage;
import it.jpokebattle.model.leaderboard.LeaderboardEntry;
import it.jpokebattle.model.pokemon.OwnedPokemon;
import it.jpokebattle.model.pokemon.Pokedex;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** In-memory storage to test {@code GameSession} without files. */
public class InMemoryStorage implements GameStorage {

    public List<OwnedPokemon> savedTeam;
    public final List<LeaderboardEntry> savedLeaderboard = new ArrayList<>();
    public int teamSaves;

    @Override
    public Optional<List<OwnedPokemon>> loadTeam(Pokedex pokedex) {
        return Optional.ofNullable(savedTeam);
    }

    @Override
    public void saveTeam(List<OwnedPokemon> team) {
        savedTeam = List.copyOf(team);
        teamSaves++;
    }

    @Override
    public List<LeaderboardEntry> loadLeaderboard() {
        return List.copyOf(savedLeaderboard);
    }

    @Override
    public void saveLeaderboard(List<LeaderboardEntry> entries) {
        savedLeaderboard.clear();
        savedLeaderboard.addAll(entries);
    }
}
