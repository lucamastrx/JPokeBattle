package it.jpokebattle.persistence;

import it.jpokebattle.model.pokemon.Move;
import it.jpokebattle.model.pokemon.OwnedPokemon;
import it.jpokebattle.model.pokemon.Pokedex;
import it.jpokebattle.model.pokemon.Stat;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * How an {@link OwnedPokemon} is written to the save file: only plain data (species and move names,
 * numbers), so the file stays readable and independent of the Java classes.
 *
 * @param breed      name of the species
 * @param level      level
 * @param experience total experience
 * @param currentHp  current HP
 * @param ivs        individual values
 * @param evs        effort values
 * @param moves      move name → remaining PP
 */
record SavedPokemon(String breed, int level, int experience, int currentHp,
                    Map<Stat, Integer> ivs, Map<Stat, Integer> evs, Map<String, Integer> moves) {

    static SavedPokemon from(OwnedPokemon pokemon) {
        Map<Stat, Integer> ivs = new EnumMap<>(Stat.class);
        Map<Stat, Integer> evs = new EnumMap<>(Stat.class);
        for (Stat stat : Stat.values()) {
            ivs.put(stat, pokemon.getIv(stat));
            evs.put(stat, pokemon.getEv(stat));
        }
        Map<String, Integer> moves = new LinkedHashMap<>();
        pokemon.getMovesWithPp().forEach((move, pp) -> moves.put(move.name(), pp));
        return new SavedPokemon(pokemon.getBreed().getName(), pokemon.getLevel(), pokemon.getExperience(),
                pokemon.getCurrentHp(), ivs, evs, moves);
    }

    OwnedPokemon toPokemon(Pokedex pokedex) {
        Map<Move, Integer> resolvedMoves = new LinkedHashMap<>();
        moves.forEach((name, pp) -> resolvedMoves.put(pokedex.getMove(name), pp));
        return OwnedPokemon.restore(pokedex.getBreed(breed), level, experience, ivs, evs, currentHp, resolvedMoves);
    }
}
