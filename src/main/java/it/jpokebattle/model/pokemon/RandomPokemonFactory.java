package it.jpokebattle.model.pokemon;

import java.util.random.RandomGenerator;

/** Creates Pokémon with a random level within {@value #SPREAD} levels of the fair level. */
public class RandomPokemonFactory extends PokemonFactory {

    public static final int SPREAD = 3;

    public RandomPokemonFactory(Pokedex pokedex, RandomGenerator random) {
        super(pokedex, random);
    }

    @Override
    protected int levelFor(int fairLevel) {
        return fairLevel + random.nextInt(-SPREAD, SPREAD + 1);
    }
}
