package it.jpokebattle.model.pokemon;

import it.jpokebattle.model.type.Type;

import java.util.Objects;

/**
 * A move that a Pokémon can use in battle. It is an immutable value loaded from {@code moves.json}.
 *
 * @param name        name of the move (unique identifier)
 * @param type        type of the move
 * @param category    physical, special or status
 * @param power       power (0 for status moves)
 * @param accuracy    accuracy as a percentage (1–100)
 * @param pp          maximum number of uses
 * @param priority    priority: moves with a higher priority act first
 * @param description text description
 * @param effect      secondary effect on stats, or {@code null}
 */
public record Move(String name, Type type, MoveCategory category, int power, int accuracy, int pp,
                   int priority, String description, StatEffect effect) {

    /**
     * Last-resort move used when a Pokémon has run out of PP for all its moves:
     * it deals damage, but the user takes recoil equal to half the damage dealt.
     */
    public static final Move STRUGGLE = new Move("Struggle", Type.NORMAL, MoveCategory.PHYSICAL, 50, 100, 1, 0,
            "Used only when no PP are left. The user takes recoil damage.", null);

    public Move {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(category, "category");
        if (accuracy < 1 || accuracy > 100) {
            throw new IllegalArgumentException(name + ": invalid accuracy " + accuracy);
        }
        if (pp < 1) {
            throw new IllegalArgumentException(name + ": invalid PP " + pp);
        }
        if ((category == MoveCategory.STATUS) != (power == 0)) {
            throw new IllegalArgumentException(name + ": only status moves have power 0");
        }
        description = description == null ? "" : description;
    }

    /** @return {@code true} if the move deals damage */
    public boolean isDamaging() {
        return power > 0;
    }

    /** @return {@code true} if the move uses the special stats */
    public boolean isSpecial() {
        return category == MoveCategory.SPECIAL;
    }

    /** @return {@code true} if this is the last-resort move {@link #STRUGGLE} */
    public boolean isStruggle() {
        return this == STRUGGLE;
    }

    @Override
    public String toString() {
        return name;
    }
}
