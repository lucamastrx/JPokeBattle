package it.jpokebattle.model.pokemon;

import java.util.Objects;

/**
 * Secondary effect of a move: raises or lowers a stat of the user or of the opposing Pokémon by some stages.
 *
 * @param target who receives the effect
 * @param stat   the stat that changes
 * @param stages by how many stages (negative = lowered)
 */
public record StatEffect(Target target, BattleStat stat, int stages) {

    /** Who receives the effect. */
    public enum Target {
        /** The Pokémon using the move. */
        SELF,
        /** The opposing Pokémon. */
        OPPONENT
    }

    public StatEffect {
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(stat, "stat");
        if (stages == 0) {
            throw new IllegalArgumentException("An effect must change the stat by at least one stage");
        }
    }
}
