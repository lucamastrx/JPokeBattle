package it.jpokebattle.model.player;

import it.jpokebattle.model.pokemon.HighLevelPokemonFactory;
import it.jpokebattle.model.pokemon.Pokedex;
import it.jpokebattle.model.pokemon.Pokemon;
import it.jpokebattle.model.pokemon.PokemonFactory;
import it.jpokebattle.model.pokemon.RandomPokemonFactory;
import it.jpokebattle.model.pokemon.SameAverageLevelRandomPokemonFactory;
import it.jpokebattle.model.team.Team;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.random.RandomGenerator;

/**
 * Creates the opposing trainers. For each opponent it picks a {@link PokemonFactory}:
 * 70% slightly weaker than the player, 20% a random nearby level, 10% a higher level.
 */
public class BotPlayerFactory {

    private static final String[] NAMES = {"Paolo", "Luca", "Giulia", "Maria", "Francesco", "Matteo", "Mattia"};
    private static final String[] ROLES = {"Chef", "Teacher", "Doctor", "Engineer", "Artist",
            "Bully", "Ace Trainer", "Champion"};

    static final double SAME_LEVEL_PROBABILITY = 0.7;
    static final double RANDOM_LEVEL_PROBABILITY = 0.2;

    private final RandomGenerator random;
    private final PokemonFactory sameLevel;
    private final PokemonFactory randomLevel;
    private final PokemonFactory highLevel;

    public BotPlayerFactory(Pokedex pokedex, RandomGenerator random) {
        this.random = Objects.requireNonNull(random, "random");
        this.sameLevel = new SameAverageLevelRandomPokemonFactory(pokedex, random);
        this.randomLevel = new RandomPokemonFactory(pokedex, random);
        this.highLevel = new HighLevelPokemonFactory(pokedex, random);
    }

    /**
     * Creates a new opponent.
     *
     * @param referencePower average strength of the player's Pokémon (see {@link PokemonFactory#powerOf})
     * @param maxTeamSize    maximum number of Pokémon of the opponent (usually as many as the player has)
     * @return the opponent
     */
    public BotPlayer createPlayer(double referencePower, int maxTeamSize) {
        int size = 1 + random.nextInt(Math.clamp(maxTeamSize, 1, Team.MAX_SIZE));
        PokemonFactory factory = chooseFactory();
        List<Pokemon> team = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            team.add(factory.createPokemon(referencePower));
        }
        return new BotPlayer(randomName(), team);
    }

    PokemonFactory chooseFactory() {
        double roll = random.nextDouble();
        if (roll < SAME_LEVEL_PROBABILITY) {
            return sameLevel;
        }
        if (roll < SAME_LEVEL_PROBABILITY + RANDOM_LEVEL_PROBABILITY) {
            return randomLevel;
        }
        return highLevel;
    }

    private String randomName() {
        return ROLES[random.nextInt(ROLES.length)] + " " + NAMES[random.nextInt(NAMES.length)];
    }
}
