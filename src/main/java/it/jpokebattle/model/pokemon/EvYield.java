package it.jpokebattle.model.pokemon;

import java.util.Objects;

/**
 * Effort values (EVs) that a Pokémon gives to whoever defeats it.
 *
 * @param stat   the stat that receives the EVs
 * @param amount how many EVs are given
 */
public record EvYield(Stat stat, int amount) {

    public EvYield {
        Objects.requireNonNull(stat, "stat");
        if (amount < 0) {
            throw new IllegalArgumentException("The EV yield cannot be negative");
        }
    }
}
