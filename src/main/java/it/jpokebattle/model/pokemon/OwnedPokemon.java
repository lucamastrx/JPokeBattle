package it.jpokebattle.model.pokemon;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.random.RandomGenerator;

/**
 * A Pokémon that belongs to the player: besides battling, it gains experience and EVs, levels up,
 * learns new moves and evolves.
 * <p>
 * Experience is cumulative and follows the "medium fast" curve of the games: reaching level
 * {@code n} takes {@code n³} points in total.
 */
public class OwnedPokemon extends Pokemon {

    /** Maximum EVs for a single stat. */
    public static final int MAX_EV_PER_STAT = 252;
    /** Maximum total EVs. */
    public static final int MAX_TOTAL_EVS = 510;

    private int experience;

    /**
     * Creates a player's Pokémon with random IVs.
     *
     * @param breed species
     * @param level starting level
     */
    public OwnedPokemon(Breed breed, int level) {
        this(breed, level, RandomGenerator.getDefault());
    }

    /**
     * Creates a player's Pokémon with an explicit random generator (useful in tests).
     *
     * @param breed  species
     * @param level  starting level
     * @param random generator for the IVs
     */
    public OwnedPokemon(Breed breed, int level, RandomGenerator random) {
        super(breed, level, random);
        this.experience = experienceForLevel(level);
    }

    private OwnedPokemon(Breed breed, int level, Map<Stat, Integer> ivs, Map<Stat, Integer> evs) {
        super(breed, level, ivs, evs);
        this.experience = experienceForLevel(level);
    }

    /**
     * Rebuilds a Pokémon from the data of a save file.
     *
     * @param breed      species
     * @param level      level
     * @param experience total experience
     * @param ivs        individual values
     * @param evs        effort values
     * @param currentHp  current HP
     * @param moves      known moves with their remaining PP (one to four)
     * @return the restored Pokémon
     */
    public static OwnedPokemon restore(Breed breed, int level, int experience, Map<Stat, Integer> ivs,
                                       Map<Stat, Integer> evs, int currentHp, Map<Move, Integer> moves) {
        if (moves.isEmpty() || moves.size() > MAX_MOVES) {
            throw new IllegalArgumentException("A Pokémon must know 1 to " + MAX_MOVES + " moves");
        }
        OwnedPokemon pokemon = new OwnedPokemon(breed, level, ivs, evs);
        pokemon.experience = Math.clamp(experience, experienceForLevel(level), experienceForLevel(MAX_LEVEL));
        pokemon.setCurrentHp(currentHp);
        moves.forEach(pokemon::addMove);
        return pokemon;
    }

    // ---------------------------------------------------------------- experience and levels

    /**
     * @param level level
     * @return the total experience needed to reach that level
     */
    public static int experienceForLevel(int level) {
        return level <= MIN_LEVEL ? 0 : level * level * level;
    }

    public int getExperience() {
        return experience;
    }

    /** @return the points still needed for the next level (0 at the maximum level) */
    public int getExperienceToNextLevel() {
        return getLevel() >= MAX_LEVEL ? 0 : experienceForLevel(getLevel() + 1) - experience;
    }

    /**
     * Adds experience. It does not level up: for that, call {@link #levelUp()} while
     * {@link #canLevelUp()} returns {@code true}, so the caller can handle moves and evolutions
     * one level at a time.
     *
     * @param amount experience points (not negative)
     */
    public void gainExperience(int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Experience cannot be negative");
        }
        experience = (int) Math.min((long) experience + amount, experienceForLevel(MAX_LEVEL));
    }

    /** @return {@code true} if the gathered experience is enough for the next level */
    public boolean canLevelUp() {
        return getLevel() < MAX_LEVEL && experience >= experienceForLevel(getLevel() + 1);
    }

    /**
     * Goes up one level and recomputes the stats.
     *
     * @throws IllegalStateException if the experience is not enough
     */
    public void levelUp() {
        if (!canLevelUp()) {
            throw new IllegalStateException(getName() + " does not have enough experience");
        }
        setLevel(getLevel() + 1);
        recalculateStats();
    }

    // ---------------------------------------------------------------- EVs

    /** @return the sum of the EVs of all stats */
    public int getTotalEvs() {
        int total = 0;
        for (Stat stat : Stat.values()) {
            total += getEv(stat);
        }
        return total;
    }

    /**
     * Adds the EVs given by a defeated Pokémon, within the limits of
     * {@value #MAX_EV_PER_STAT} per stat and {@value #MAX_TOTAL_EVS} in total.
     * As in the games, they affect the stats from the next level up.
     *
     * @param yield EVs given
     * @return the EVs actually added
     */
    public int gainEvs(EvYield yield) {
        Objects.requireNonNull(yield, "yield");
        int current = getEv(yield.stat());
        int added = Math.min(yield.amount(), Math.min(MAX_EV_PER_STAT - current, MAX_TOTAL_EVS - getTotalEvs()));
        added = Math.max(0, added);
        setEv(yield.stat(), current + added);
        return added;
    }

    // ---------------------------------------------------------------- moves

    /** @return the move the species learns at the current level, if the Pokémon does not know it yet */
    public Optional<Move> getMoveToLearn() {
        return getBreed().getMoveLearnedAt(getLevel()).filter(move -> !knowsMove(move));
    }

    /**
     * Learns a move if there is room for it.
     *
     * @param move move to learn
     * @return {@code true} if the move was learned, {@code false} if the Pokémon already knows four moves
     *         (in that case the player must choose one to forget with {@link #replaceMove})
     */
    public boolean learnMove(Move move) {
        if (knowsMove(move)) {
            return false;
        }
        if (getMoves().size() >= MAX_MOVES) {
            return false;
        }
        addMove(move, move.pp());
        return true;
    }

    /**
     * Forgets a move to learn another one.
     *
     * @param forgotten move to forget (must be known)
     * @param learned   new move
     */
    public void replaceMove(Move forgotten, Move learned) {
        if (!knowsMove(forgotten)) {
            throw new IllegalArgumentException(getName() + " does not know " + forgotten.name());
        }
        if (knowsMove(learned)) {
            throw new IllegalArgumentException(getName() + " already knows " + learned.name());
        }
        removeMove(forgotten);
        addMove(learned, learned.pp());
    }

    // ---------------------------------------------------------------- evolution

    /** @return {@code true} if the current level allows the evolution */
    public boolean canEvolve() {
        return getBreed().getEvolution().isPresent() && getLevel() >= getBreed().getEvolutionLevel();
    }

    /**
     * Evolves the Pokémon: it changes species and recomputes the stats with the new base stats.
     * Moves, level, experience and EVs stay the same.
     *
     * @return the previous species
     * @throws IllegalStateException if the Pokémon cannot evolve
     */
    public Breed evolve() {
        if (!canEvolve()) {
            throw new IllegalStateException(getName() + " cannot evolve");
        }
        Breed previous = getBreed();
        setBreed(previous.getEvolution().orElseThrow());
        recalculateStats();
        return previous;
    }
}
