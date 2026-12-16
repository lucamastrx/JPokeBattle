package it.jpokebattle.model.team;

import it.jpokebattle.model.pokemon.Pokemon;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * A trainer's team: one to {@value #MAX_SIZE} Pokémon, one of which is in battle.
 *
 * @param <T> type of Pokémon in the team (e.g. {@code OwnedPokemon} for the player)
 */
public class Team<T extends Pokemon> {

    public static final int MAX_SIZE = 6;

    private final List<T> members;
    private T activePokemon;

    /**
     * @param members the Pokémon of the team; the first one goes into battle
     * @throws IllegalArgumentException if the team is empty, too large or contains duplicates
     */
    public Team(List<T> members) {
        if (members == null || members.isEmpty() || members.size() > MAX_SIZE) {
            throw new IllegalArgumentException("A team must have 1 to " + MAX_SIZE + " Pokémon");
        }
        if (members.stream().distinct().count() != members.size()) {
            throw new IllegalArgumentException("The same Pokémon cannot appear twice in a team");
        }
        this.members = new ArrayList<>(members);
        this.activePokemon = members.getFirst();
    }

    /** @return the Pokémon in battle */
    public T getActivePokemon() {
        return activePokemon;
    }

    /**
     * Sends a team member into battle.
     *
     * @param pokemon team member
     * @throws IllegalArgumentException if the Pokémon is not part of the team
     */
    public void setActivePokemon(T pokemon) {
        if (!members.contains(pokemon)) {
            throw new IllegalArgumentException(pokemon + " is not part of the team");
        }
        this.activePokemon = pokemon;
    }

    public boolean contains(Pokemon pokemon) {
        return members.contains(pokemon);
    }

    /** @return all the members, in order (read only) */
    public List<T> getPokemonList() {
        return List.copyOf(members);
    }

    /** @return the members that have not fainted */
    public List<T> getAvailablePokemon() {
        return members.stream().filter(p -> !p.isFainted()).toList();
    }

    /** @return the first member that has not fainted, if any */
    public Optional<T> getFirstAvailable() {
        return members.stream().filter(p -> !p.isFainted()).findFirst();
    }

    /** @return {@code true} if every member has fainted */
    public boolean allFainted() {
        return members.stream().allMatch(Pokemon::isFainted);
    }

    /** Heals every member. */
    public void healAll() {
        members.forEach(Pokemon::heal);
    }

    public int size() {
        return members.size();
    }
}
