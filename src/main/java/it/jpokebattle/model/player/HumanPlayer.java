package it.jpokebattle.model.player;

import it.jpokebattle.model.pokemon.OwnedPokemon;
import it.jpokebattle.model.pokemon.Pokedex;

import java.util.List;

/** The human player: the team is made of {@link OwnedPokemon} that grow by battling. */
public class HumanPlayer extends Player<OwnedPokemon> {

    /** Name used for the player. */
    public static final String DEFAULT_NAME = "Player";
    /** Level of the starter Pokémon. */
    public static final int STARTER_LEVEL = 10;
    /** Species of the starter Pokémon. */
    public static final List<String> STARTERS = List.of("Charmander", "Bulbasaur", "Squirtle");

    public HumanPlayer(String name, List<OwnedPokemon> team) {
        super(name, team);
    }

    /**
     * Creates a player with the starter team (Charmander, Bulbasaur and Squirtle).
     *
     * @param pokedex catalog the species are taken from
     * @return the new player
     */
    public static HumanPlayer withStarterTeam(Pokedex pokedex) {
        List<OwnedPokemon> team = STARTERS.stream()
                .map(name -> new OwnedPokemon(pokedex.getBreed(name), STARTER_LEVEL))
                .toList();
        return new HumanPlayer(DEFAULT_NAME, team);
    }
}
