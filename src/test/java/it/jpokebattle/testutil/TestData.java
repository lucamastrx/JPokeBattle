package it.jpokebattle.testutil;

import it.jpokebattle.model.player.BotPlayer;
import it.jpokebattle.model.player.HumanPlayer;
import it.jpokebattle.model.pokemon.Move;
import it.jpokebattle.model.pokemon.OwnedPokemon;
import it.jpokebattle.model.pokemon.Pokedex;
import it.jpokebattle.model.pokemon.Pokemon;

import java.util.List;

/** Shortcuts to create deterministic Pokémon and trainers (IV = 0) in tests. */
public final class TestData {

    public static final Pokedex POKEDEX = Pokedex.getDefault();
    private static final FixedRandom RANDOM = new FixedRandom();

    private TestData() {
    }

    public static OwnedPokemon owned(String breed, int level) {
        return new OwnedPokemon(POKEDEX.getBreed(breed), level, RANDOM);
    }

    public static Pokemon wild(String breed, int level) {
        return new Pokemon(POKEDEX.getBreed(breed), level, RANDOM);
    }

    public static Move move(String name) {
        return POKEDEX.getMove(name);
    }

    public static HumanPlayer human(OwnedPokemon... team) {
        return new HumanPlayer("Test", List.of(team));
    }

    public static BotPlayer bot(Pokemon... team) {
        return new BotPlayer("Bot", List.of(team));
    }

    /** Brings the PP of every move down to zero. */
    public static void drainPp(Pokemon pokemon) {
        for (Move move : pokemon.getMoves()) {
            while (pokemon.getPp(move) > 0) {
                pokemon.spendPp(move);
            }
        }
    }
}
