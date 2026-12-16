package it.jpokebattle.model.type;

import java.util.Collection;
import java.util.EnumMap;
import java.util.Map;

/**
 * Type effectiveness chart (attacking type → defending type).
 * <p>
 * The values follow the official chart of generations 2–5 (17 types, no Fairy type):
 * {@code 2.0} = super effective, {@code 0.5} = not very effective, {@code 0.0} = no effect.
 * Pairs missing from the chart are worth {@code 1.0}.
 */
public final class TypeEffectiveness {

    private static final Map<Type, Map<Type, Double>> CHART = new EnumMap<>(Type.class);

    static {
        // Normal
        set(Type.NORMAL, Type.ROCK, 0.5);
        set(Type.NORMAL, Type.GHOST, 0.0);
        set(Type.NORMAL, Type.STEEL, 0.5);

        // Fighting
        set(Type.FIGHTING, Type.NORMAL, 2.0);
        set(Type.FIGHTING, Type.FLYING, 0.5);
        set(Type.FIGHTING, Type.POISON, 0.5);
        set(Type.FIGHTING, Type.ROCK, 2.0);
        set(Type.FIGHTING, Type.BUG, 0.5);
        set(Type.FIGHTING, Type.GHOST, 0.0);
        set(Type.FIGHTING, Type.PSYCHIC, 0.5);
        set(Type.FIGHTING, Type.ICE, 2.0);
        set(Type.FIGHTING, Type.STEEL, 2.0);
        set(Type.FIGHTING, Type.DARK, 2.0);

        // Flying
        set(Type.FLYING, Type.FIGHTING, 2.0);
        set(Type.FLYING, Type.ROCK, 0.5);
        set(Type.FLYING, Type.BUG, 2.0);
        set(Type.FLYING, Type.GRASS, 2.0);
        set(Type.FLYING, Type.ELECTRIC, 0.5);
        set(Type.FLYING, Type.STEEL, 0.5);

        // Poison
        set(Type.POISON, Type.POISON, 0.5);
        set(Type.POISON, Type.GROUND, 0.5);
        set(Type.POISON, Type.ROCK, 0.5);
        set(Type.POISON, Type.GHOST, 0.5);
        set(Type.POISON, Type.GRASS, 2.0);
        set(Type.POISON, Type.STEEL, 0.0);

        // Ground
        set(Type.GROUND, Type.FLYING, 0.0);
        set(Type.GROUND, Type.POISON, 2.0);
        set(Type.GROUND, Type.ROCK, 2.0);
        set(Type.GROUND, Type.BUG, 0.5);
        set(Type.GROUND, Type.FIRE, 2.0);
        set(Type.GROUND, Type.GRASS, 0.5);
        set(Type.GROUND, Type.ELECTRIC, 2.0);
        set(Type.GROUND, Type.STEEL, 2.0);

        // Rock
        set(Type.ROCK, Type.FIGHTING, 0.5);
        set(Type.ROCK, Type.FLYING, 2.0);
        set(Type.ROCK, Type.GROUND, 0.5);
        set(Type.ROCK, Type.BUG, 2.0);
        set(Type.ROCK, Type.FIRE, 2.0);
        set(Type.ROCK, Type.ICE, 2.0);
        set(Type.ROCK, Type.STEEL, 0.5);

        // Bug
        set(Type.BUG, Type.FIGHTING, 0.5);
        set(Type.BUG, Type.FLYING, 0.5);
        set(Type.BUG, Type.POISON, 0.5);
        set(Type.BUG, Type.GHOST, 0.5);
        set(Type.BUG, Type.FIRE, 0.5);
        set(Type.BUG, Type.GRASS, 2.0);
        set(Type.BUG, Type.PSYCHIC, 2.0);
        set(Type.BUG, Type.STEEL, 0.5);
        set(Type.BUG, Type.DARK, 2.0);

        // Ghost
        set(Type.GHOST, Type.NORMAL, 0.0);
        set(Type.GHOST, Type.GHOST, 2.0);
        set(Type.GHOST, Type.PSYCHIC, 2.0);
        set(Type.GHOST, Type.STEEL, 0.5);
        set(Type.GHOST, Type.DARK, 0.5);

        // Fire
        set(Type.FIRE, Type.ROCK, 0.5);
        set(Type.FIRE, Type.BUG, 2.0);
        set(Type.FIRE, Type.FIRE, 0.5);
        set(Type.FIRE, Type.WATER, 0.5);
        set(Type.FIRE, Type.GRASS, 2.0);
        set(Type.FIRE, Type.ICE, 2.0);
        set(Type.FIRE, Type.DRAGON, 0.5);
        set(Type.FIRE, Type.STEEL, 2.0);

        // Water
        set(Type.WATER, Type.GROUND, 2.0);
        set(Type.WATER, Type.ROCK, 2.0);
        set(Type.WATER, Type.FIRE, 2.0);
        set(Type.WATER, Type.WATER, 0.5);
        set(Type.WATER, Type.GRASS, 0.5);
        set(Type.WATER, Type.DRAGON, 0.5);

        // Grass
        set(Type.GRASS, Type.FLYING, 0.5);
        set(Type.GRASS, Type.POISON, 0.5);
        set(Type.GRASS, Type.GROUND, 2.0);
        set(Type.GRASS, Type.ROCK, 2.0);
        set(Type.GRASS, Type.BUG, 0.5);
        set(Type.GRASS, Type.FIRE, 0.5);
        set(Type.GRASS, Type.WATER, 2.0);
        set(Type.GRASS, Type.GRASS, 0.5);
        set(Type.GRASS, Type.DRAGON, 0.5);
        set(Type.GRASS, Type.STEEL, 0.5);

        // Electric
        set(Type.ELECTRIC, Type.FLYING, 2.0);
        set(Type.ELECTRIC, Type.GROUND, 0.0);
        set(Type.ELECTRIC, Type.WATER, 2.0);
        set(Type.ELECTRIC, Type.GRASS, 0.5);
        set(Type.ELECTRIC, Type.ELECTRIC, 0.5);
        set(Type.ELECTRIC, Type.DRAGON, 0.5);

        // Psychic
        set(Type.PSYCHIC, Type.FIGHTING, 2.0);
        set(Type.PSYCHIC, Type.POISON, 2.0);
        set(Type.PSYCHIC, Type.PSYCHIC, 0.5);
        set(Type.PSYCHIC, Type.STEEL, 0.5);
        set(Type.PSYCHIC, Type.DARK, 0.0);

        // Ice
        set(Type.ICE, Type.FLYING, 2.0);
        set(Type.ICE, Type.GROUND, 2.0);
        set(Type.ICE, Type.FIRE, 0.5);
        set(Type.ICE, Type.WATER, 0.5);
        set(Type.ICE, Type.GRASS, 2.0);
        set(Type.ICE, Type.ICE, 0.5);
        set(Type.ICE, Type.DRAGON, 2.0);
        set(Type.ICE, Type.STEEL, 0.5);

        // Dragon
        set(Type.DRAGON, Type.DRAGON, 2.0);
        set(Type.DRAGON, Type.STEEL, 0.5);

        // Steel
        set(Type.STEEL, Type.ROCK, 2.0);
        set(Type.STEEL, Type.FIRE, 0.5);
        set(Type.STEEL, Type.WATER, 0.5);
        set(Type.STEEL, Type.ELECTRIC, 0.5);
        set(Type.STEEL, Type.ICE, 2.0);
        set(Type.STEEL, Type.STEEL, 0.5);

        // Dark
        set(Type.DARK, Type.FIGHTING, 0.5);
        set(Type.DARK, Type.GHOST, 2.0);
        set(Type.DARK, Type.PSYCHIC, 2.0);
        set(Type.DARK, Type.STEEL, 0.5);
        set(Type.DARK, Type.DARK, 0.5);
    }

    private TypeEffectiveness() {
    }

    private static void set(Type attacker, Type defender, double value) {
        CHART.computeIfAbsent(attacker, t -> new EnumMap<>(Type.class)).put(defender, value);
    }

    /**
     * Effectiveness of an attack against a single type.
     *
     * @param attacker type of the move
     * @param defender type of the Pokémon hit by the move
     * @return the damage multiplier
     */
    public static double of(Type attacker, Type defender) {
        return CHART.getOrDefault(attacker, Map.of()).getOrDefault(defender, 1.0);
    }

    /**
     * Effectiveness of an attack against a Pokémon with one or two types: the multipliers of the
     * single types are multiplied together (e.g. Ground against Fire/Flying = 2.0 × 0.0 = 0.0).
     *
     * @param attacker      type of the move
     * @param defenderTypes types of the Pokémon hit by the move
     * @return the overall damage multiplier
     */
    public static double of(Type attacker, Collection<Type> defenderTypes) {
        double result = 1.0;
        for (Type defender : defenderTypes) {
            result *= of(attacker, defender);
        }
        return result;
    }
}
