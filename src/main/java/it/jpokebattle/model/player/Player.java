package it.jpokebattle.model.player;

import it.jpokebattle.model.pokemon.Pokemon;
import it.jpokebattle.model.team.Team;

import java.util.List;

/**
 * A generic trainer with a name and a team.
 *
 * @param <T> type of Pokémon in the team
 */
public abstract class Player<T extends Pokemon> {

    private final String name;
    private final Team<T> team;

    protected Player(String name, List<T> pokemon) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("The player's name cannot be blank");
        }
        this.name = name;
        this.team = new Team<>(pokemon);
    }

    public String getName() {
        return name;
    }

    public Team<T> getTeam() {
        return team;
    }

    /** @return the Pokémon currently in battle */
    public T getActivePokemon() {
        return team.getActivePokemon();
    }
}
