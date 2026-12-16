package it.jpokebattle.model.pokemon;

import it.jpokebattle.model.type.Type;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;

/**
 * A Pokémon species (e.g. Charmander): the data shared by every individual, that is types, base stats,
 * learnable moves and evolution. Species are created by {@link Pokedex}.
 */
public final class Breed {

    private final String name;
    private final List<Type> types;
    private final Map<Stat, Integer> baseStats;
    private final EvYield evYield;
    private final List<Move> startingMoves;
    private final NavigableMap<Integer, Move> learnset;
    private final int evolutionLevel;
    private Breed evolvesInto;

    Breed(String name, List<Type> types, Map<Stat, Integer> baseStats, EvYield evYield,
          List<Move> startingMoves, Map<Integer, Move> learnset, int evolutionLevel) {
        this.name = Objects.requireNonNull(name, "name");
        if (types == null || types.isEmpty() || types.size() > 2) {
            throw new IllegalArgumentException(name + ": a species must have one or two types");
        }
        for (Stat stat : Stat.values()) {
            Integer value = baseStats.get(stat);
            if (value == null || value <= 0) {
                throw new IllegalArgumentException(name + ": missing or invalid base stat: " + stat);
            }
        }
        if (startingMoves.isEmpty()) {
            throw new IllegalArgumentException(name + ": at least one starting move is required");
        }
        this.types = List.copyOf(types);
        this.baseStats = Collections.unmodifiableMap(new EnumMap<>(baseStats));
        this.evYield = Objects.requireNonNull(evYield, "evYield");
        this.startingMoves = List.copyOf(startingMoves);
        this.learnset = Collections.unmodifiableNavigableMap(new TreeMap<>(learnset));
        this.evolutionLevel = evolutionLevel;
    }

    /** Links the species to its evolution: called only by {@link Pokedex} while loading. */
    void linkEvolution(Breed next) {
        this.evolvesInto = next;
    }

    public String getName() {
        return name;
    }

    public List<Type> getTypes() {
        return types;
    }

    public int getBaseStat(Stat stat) {
        return baseStats.get(stat);
    }

    /** @return the sum of the six base stats, used to estimate how strong the species is */
    public int getTotalBaseStats() {
        return baseStats.values().stream().mapToInt(Integer::intValue).sum();
    }

    public EvYield getEvYield() {
        return evYield;
    }

    public List<Move> getStartingMoves() {
        return startingMoves;
    }

    /** @return the moves learned by levelling up, sorted by level */
    public NavigableMap<Integer, Move> getLearnset() {
        return learnset;
    }

    /** @return the move the species learns exactly at this level, if any */
    public Optional<Move> getMoveLearnedAt(int level) {
        return Optional.ofNullable(learnset.get(level));
    }

    /** @return the species it evolves into, if any */
    public Optional<Breed> getEvolution() {
        return Optional.ofNullable(evolvesInto);
    }

    /** @return the evolution level, or 0 if the species does not evolve */
    public int getEvolutionLevel() {
        return evolvesInto == null ? 0 : evolutionLevel;
    }

    /**
     * Computes the moves known by a newly created individual at a given level.
     * It takes the starting moves plus those learned up to that level; if there are more than four,
     * it keeps the two oldest and the two most recent.
     *
     * @param level level of the individual
     * @return one to four moves
     */
    public List<Move> movesKnownAt(int level) {
        List<Move> known = new ArrayList<>();
        for (Move move : startingMoves) {
            if (!known.contains(move)) {
                known.add(move);
            }
        }
        for (Move move : learnset.headMap(level, true).values()) {
            if (!known.contains(move)) {
                known.add(move);
            }
        }
        int size = known.size();
        if (size <= Pokemon.MAX_MOVES) {
            return List.copyOf(known);
        }
        return List.of(known.get(0), known.get(1), known.get(size - 2), known.get(size - 1));
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof Breed other && name.equals(other.name);
    }

    @Override
    public int hashCode() {
        return name.hashCode();
    }

    @Override
    public String toString() {
        return name;
    }
}
