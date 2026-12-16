package it.jpokebattle.model.player;

import it.jpokebattle.model.pokemon.HighLevelPokemonFactory;
import it.jpokebattle.model.pokemon.Pokemon;
import it.jpokebattle.model.pokemon.PokemonFactory;
import it.jpokebattle.model.pokemon.RandomPokemonFactory;
import it.jpokebattle.model.pokemon.SameAverageLevelRandomPokemonFactory;
import it.jpokebattle.testutil.FixedRandom;
import org.junit.jupiter.api.Test;

import java.util.SplittableRandom;

import static it.jpokebattle.testutil.TestData.POKEDEX;
import static it.jpokebattle.testutil.TestData.owned;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BotPlayerFactoryTest {

    @Test
    void opponentsAreNeverMuchStrongerThanThePlayer() {
        BotPlayerFactory factory = new BotPlayerFactory(POKEDEX, new SplittableRandom(42));
        double playerPower = PokemonFactory.powerOf(owned("Squirtle", 10));
        for (int i = 0; i < 500; i++) {
            BotPlayer bot = factory.createPlayer(playerPower, 3);
            assertTrue(bot.getTeam().size() >= 1 && bot.getTeam().size() <= 3);
            for (Pokemon p : bot.getTeam().getPokemonList()) {
                // strength at most equal to the player's plus 5 levels ("high level" factory)
                double maxPower = playerPower + (HighLevelPokemonFactory.BONUS + 0.5) * p.getBreed().getTotalBaseStats();
                assertTrue(PokemonFactory.powerOf(p) <= maxPower, "opponent too strong: " + p);
            }
        }
    }

    @Test
    void strongerSpeciesAppearAtLowerLevels() {
        PokemonFactory factory = new SameAverageLevelRandomPokemonFactory(POKEDEX, new SplittableRandom(1));
        double power = PokemonFactory.powerOf(owned("Squirtle", 20));
        for (int i = 0; i < 200; i++) {
            Pokemon p = factory.createPokemon(power);
            int fairLevel = (int) Math.round(power / p.getBreed().getTotalBaseStats());
            assertEquals(Math.max(2, fairLevel - 1), p.getLevel());
        }
        assertTrue(Math.round(power / POKEDEX.getBreed("Garchomp").getTotalBaseStats()) < 20);
    }

    @Test
    void factoriesAreChosenWithTheDocumentedProbabilities() {
        assertEquals(SameAverageLevelRandomPokemonFactory.class,
                new BotPlayerFactory(POKEDEX, new FixedRandom(0.69)).chooseFactory().getClass());
        assertEquals(RandomPokemonFactory.class,
                new BotPlayerFactory(POKEDEX, new FixedRandom(0.75)).chooseFactory().getClass());
        assertEquals(HighLevelPokemonFactory.class,
                new BotPlayerFactory(POKEDEX, new FixedRandom(0.95)).chooseFactory().getClass());
    }

    @Test
    void levelsStayInRange() {
        assertEquals(2, new SameAverageLevelRandomPokemonFactory(POKEDEX, new FixedRandom()).createPokemon(-5).getLevel());
        assertEquals(100, new HighLevelPokemonFactory(POKEDEX, new FixedRandom()).createPokemon(1_000_000).getLevel());
    }
}
