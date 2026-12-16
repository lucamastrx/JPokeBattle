package it.jpokebattle.model.pokemon;

import java.util.List;
import java.util.Objects;
import java.util.random.RandomGenerator;

/**
 * Abstract factory for the opponents' Pokémon (Factory Method pattern).
 * <p>
 * The species is picked at random; the level starts from a "fair level", the one that gives the Pokémon
 * the same strength (level × sum of base stats) as the player's team: this way a Garchomp appears at a
 * lower level than a Squirtle. Each subclass then raises or lowers the fair level to make the opponent
 * harder or easier.
 */
public abstract class PokemonFactory {

    protected final Pokedex pokedex;
    protected final RandomGenerator random;

    protected PokemonFactory(Pokedex pokedex, RandomGenerator random) {
        this.pokedex = Objects.requireNonNull(pokedex, "pokedex");
        this.random = Objects.requireNonNull(random, "random");
    }

    /**
     * Creates an opposing Pokémon.
     *
     * @param referencePower reference strength: average of level × sum of base stats over the
     *                       player's Pokémon (see {@link #powerOf(Pokemon)})
     * @return the new Pokémon
     */
    public Pokemon createPokemon(double referencePower) {
        Breed breed = randomBreed();
        int fairLevel = (int) Math.round(referencePower / breed.getTotalBaseStats());
        return new Pokemon(breed, clampLevel(levelFor(fairLevel)), random);
    }

    /**
     * @param pokemon a Pokémon
     * @return its approximate strength: level × sum of base stats
     */
    public static double powerOf(Pokemon pokemon) {
        return (double) pokemon.getLevel() * pokemon.getBreed().getTotalBaseStats();
    }

    /**
     * @param fairLevel level that would make the Pokémon as strong as the player's team
     * @return the level of the Pokémon to create (it will be clamped between 2 and 100)
     */
    protected abstract int levelFor(int fairLevel);

    /** @return a species picked at random from the Pokédex */
    protected Breed randomBreed() {
        List<Breed> breeds = pokedex.getBreeds();
        return breeds.get(random.nextInt(breeds.size()));
    }

    private static int clampLevel(int level) {
        return Math.clamp(level, 2, Pokemon.MAX_LEVEL);
    }
}
