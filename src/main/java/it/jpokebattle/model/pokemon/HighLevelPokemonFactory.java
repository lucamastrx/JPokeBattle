package it.jpokebattle.model.pokemon;

import java.util.random.RandomGenerator;

/** Creates stronger Pokémon: {@value #BONUS} levels above the fair level. */
public class HighLevelPokemonFactory extends PokemonFactory {

    public static final int BONUS = 5;

    public HighLevelPokemonFactory(Pokedex pokedex, RandomGenerator random) {
        super(pokedex, random);
    }

    @Override
    protected int levelFor(int fairLevel) {
        return fairLevel + BONUS;
    }
}
