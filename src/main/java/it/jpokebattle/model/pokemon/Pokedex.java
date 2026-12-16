package it.jpokebattle.model.pokemon;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import it.jpokebattle.model.type.Type;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Catalog of all the species and moves in the game, loaded from the JSON files in the resources
 * ({@code /it/jpokebattle/data/breeds.json} and {@code moves.json}).
 * <p>
 * The data is validated while loading: a reference to a missing move or evolution makes the game fail
 * at startup, instead of causing errors in the middle of a match.
 */
public final class Pokedex {

    private static final String BREEDS_RESOURCE = "/it/jpokebattle/data/breeds.json";
    private static final String MOVES_RESOURCE = "/it/jpokebattle/data/moves.json";

    private final Map<String, Breed> breeds;
    private final Map<String, Move> moves;

    private Pokedex(Map<String, Breed> breeds, Map<String, Move> moves) {
        this.breeds = Collections.unmodifiableMap(breeds);
        this.moves = Collections.unmodifiableMap(moves);
    }

    /** @return the Pokédex with the game data, loaded only once */
    public static Pokedex getDefault() {
        return DefaultHolder.INSTANCE;
    }

    private static final class DefaultHolder {
        private static final Pokedex INSTANCE = loadDefault();

        private static Pokedex loadDefault() {
            try (InputStream breeds = Pokedex.class.getResourceAsStream(BREEDS_RESOURCE);
                 InputStream moves = Pokedex.class.getResourceAsStream(MOVES_RESOURCE)) {
                if (breeds == null || moves == null) {
                    throw new IllegalStateException("Game data files not found in the resources");
                }
                return load(breeds, moves);
            } catch (IOException e) {
                throw new UncheckedIOException("Unable to read the game data", e);
            }
        }
    }

    /**
     * Loads and validates the catalog.
     *
     * @param breedsJson content of {@code breeds.json}
     * @param movesJson  content of {@code moves.json}
     * @return the loaded Pokédex
     * @throws IOException              if the JSON cannot be read
     * @throws IllegalArgumentException if the data is inconsistent
     */
    public static Pokedex load(InputStream breedsJson, InputStream movesJson) throws IOException {
        ObjectMapper mapper = new ObjectMapper();
        Map<String, MoveJson> rawMoves = mapper.readValue(movesJson, new TypeReference<LinkedHashMap<String, MoveJson>>() { });
        Map<String, BreedJson> rawBreeds = mapper.readValue(breedsJson, new TypeReference<LinkedHashMap<String, BreedJson>>() { });

        Map<String, Move> moves = new LinkedHashMap<>();
        rawMoves.forEach((name, m) -> moves.put(name, new Move(name, m.type(), m.category(), m.power(),
                m.accuracy(), m.pp(), m.priority(), m.description(), m.effect())));

        Map<String, Breed> breeds = new LinkedHashMap<>();
        rawBreeds.forEach((name, b) -> {
            List<Move> starting = new ArrayList<>();
            for (String moveName : b.startingMoves()) {
                starting.add(resolveMove(moves, name, moveName));
            }
            Map<Integer, Move> learnset = new TreeMap<>();
            b.learnset().forEach((level, moveName) -> {
                if (level < 2 || level > Pokemon.MAX_LEVEL) {
                    throw new IllegalArgumentException(name + ": invalid learn level " + level);
                }
                learnset.put(level, resolveMove(moves, name, moveName));
            });
            int evolutionLevel = b.evolution() == null ? 0 : b.evolution().level();
            breeds.put(name, new Breed(name, b.types(), b.baseStats(), b.evYield(), starting, learnset, evolutionLevel));
        });

        rawBreeds.forEach((name, b) -> {
            if (b.evolution() != null) {
                Breed next = breeds.get(b.evolution().into());
                if (next == null) {
                    throw new IllegalArgumentException(name + ": unknown evolution " + b.evolution().into());
                }
                if (b.evolution().level() < 2 || b.evolution().level() > Pokemon.MAX_LEVEL) {
                    throw new IllegalArgumentException(name + ": invalid evolution level");
                }
                breeds.get(name).linkEvolution(next);
            }
        });
        return new Pokedex(breeds, moves);
    }

    private static Move resolveMove(Map<String, Move> moves, String breed, String moveName) {
        Move move = moves.get(moveName);
        if (move == null) {
            throw new IllegalArgumentException(breed + ": unknown move " + moveName);
        }
        return move;
    }

    /**
     * @param name name of the species
     * @return the species
     * @throws IllegalArgumentException if the species does not exist
     */
    public Breed getBreed(String name) {
        Breed breed = breeds.get(name);
        if (breed == null) {
            throw new IllegalArgumentException("Unknown species: " + name);
        }
        return breed;
    }

    /**
     * @param name name of the move
     * @return the move
     * @throws IllegalArgumentException if the move does not exist
     */
    public Move getMove(String name) {
        Move move = moves.get(name);
        if (move == null) {
            throw new IllegalArgumentException("Unknown move: " + name);
        }
        return move;
    }

    /** @return all the species, in the order of the JSON file */
    public List<Breed> getBreeds() {
        return List.copyOf(breeds.values());
    }

    /** @return all the moves */
    public Collection<Move> getMoves() {
        return moves.values();
    }

    /** Shape of a move in the JSON file (the name is the key). */
    record MoveJson(Type type, MoveCategory category, int power, int accuracy, int pp, int priority,
                    String description, StatEffect effect) {
    }

    /** Shape of a species in the JSON file (the name is the key). */
    record BreedJson(List<Type> types, Map<Stat, Integer> baseStats, EvYield evYield, EvolutionJson evolution,
                     List<String> startingMoves, Map<Integer, String> learnset) {
        BreedJson {
            startingMoves = startingMoves == null ? List.of() : startingMoves;
            learnset = learnset == null ? Map.of() : learnset;
        }
    }

    record EvolutionJson(int level, String into) {
    }
}
