package it.jpokebattle.model.pokemon;

import java.util.random.RandomGenerator;

/** Creates Pokémon one level below the fair level: beatable opponents, the most common case. */
public class SameAverageLevelRandomPokemonFactory extends PokemonFactory {

    public SameAverageLevelRandomPokemonFactory(Pokedex pokedex, RandomGenerator random) {
        super(pokedex, random);
    }

    @Override
    protected int levelFor(int fairLevel) {
        return fairLevel - 1;
    }
}
