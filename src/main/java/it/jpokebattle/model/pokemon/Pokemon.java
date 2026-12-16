package it.jpokebattle.model.pokemon;

import it.jpokebattle.model.type.Type;

import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.random.RandomGenerator;

/**
 * A single Pokémon: it has a species, a level, stats, current HP and up to four moves.
 * <p>
 * Stats are computed with the formula of the games:
 * {@code ((base + IV) * 2 + EV / 4) * level / 100 + 5}
 * (for HP, {@code level + 10} is added instead of 5). IVs are random between 0 and {@value #MAX_IV}.
 * <p>
 * Equality is identity: two Pokémon with the same values are still two different individuals.
 */
public class Pokemon {

    public static final int MIN_LEVEL = 1;
    public static final int MAX_LEVEL = 100;
    public static final int MAX_MOVES = 4;
    public static final int MAX_IV = 15;

    private Breed breed;
    private int level;
    private final Map<Stat, Integer> ivs;
    private final Map<Stat, Integer> evs;
    private final Map<Stat, Integer> stats = new EnumMap<>(Stat.class);
    private int currentHp;
    private final Map<Move, Integer> moves = new LinkedHashMap<>();
    private final StatStages stages = new StatStages();

    /**
     * Creates a Pokémon with random IVs and the moves its species knows at that level.
     *
     * @param breed species
     * @param level level (1–100)
     */
    public Pokemon(Breed breed, int level) {
        this(breed, level, RandomGenerator.getDefault());
    }

    /**
     * Like {@link #Pokemon(Breed, int)}, but with an explicit random generator (useful in tests).
     *
     * @param breed  species
     * @param level  level (1–100)
     * @param random generator for the IVs
     */
    public Pokemon(Breed breed, int level, RandomGenerator random) {
        this(breed, level, randomIvs(random), Map.of());
        for (Move move : breed.movesKnownAt(level)) {
            moves.put(move, move.pp());
        }
    }

    /**
     * Constructor used by subclasses and when restoring a save file.
     * The Pokémon starts at full HP and with no moves.
     *
     * @param breed species
     * @param level level
     * @param ivs   individual values for each stat
     * @param evs   effort values for each stat (missing ones are 0)
     */
    protected Pokemon(Breed breed, int level, Map<Stat, Integer> ivs, Map<Stat, Integer> evs) {
        this.breed = Objects.requireNonNull(breed, "breed");
        if (level < MIN_LEVEL || level > MAX_LEVEL) {
            throw new IllegalArgumentException("Invalid level: " + level);
        }
        this.level = level;
        this.ivs = new EnumMap<>(Stat.class);
        this.evs = new EnumMap<>(Stat.class);
        for (Stat stat : Stat.values()) {
            int iv = ivs.getOrDefault(stat, 0);
            if (iv < 0 || iv > MAX_IV) {
                throw new IllegalArgumentException("Invalid IV for " + stat + ": " + iv);
            }
            this.ivs.put(stat, iv);
            this.evs.put(stat, Math.max(0, evs.getOrDefault(stat, 0)));
        }
        recalculateStats();
        this.currentHp = stats.get(Stat.HP);
    }

    private static Map<Stat, Integer> randomIvs(RandomGenerator random) {
        Map<Stat, Integer> ivs = new EnumMap<>(Stat.class);
        for (Stat stat : Stat.values()) {
            ivs.put(stat, random.nextInt(MAX_IV + 1));
        }
        return ivs;
    }

    /**
     * The stat formula.
     *
     * @param stat  stat to compute
     * @param base  base stat of the species
     * @param iv    individual value
     * @param ev    effort value
     * @param level level
     * @return the value of the stat
     */
    public static int calculateStat(Stat stat, int base, int iv, int ev, int level) {
        int core = ((base + iv) * 2 + ev / 4) * level / 100;
        return stat == Stat.HP ? core + level + 10 : core + 5;
    }

    /**
     * Recomputes the stats (after a level up, an evolution or loading a save).
     * Damage already taken is kept: if max HP grows by 5, current HP grows by 5 too.
     */
    protected final void recalculateStats() {
        int oldMaxHp = stats.getOrDefault(Stat.HP, 0);
        for (Stat stat : Stat.values()) {
            stats.put(stat, calculateStat(stat, breed.getBaseStat(stat), ivs.get(stat), evs.get(stat), level));
        }
        int newMaxHp = stats.get(Stat.HP);
        if (oldMaxHp > 0 && currentHp > 0) {
            currentHp = Math.clamp((long) currentHp + newMaxHp - oldMaxHp, 1, newMaxHp);
        }
    }

    // ---------------------------------------------------------------- general data

    public String getName() {
        return breed.getName();
    }

    public Breed getBreed() {
        return breed;
    }

    /** Changes species (evolution). The stats must be recomputed right after. */
    protected void setBreed(Breed breed) {
        this.breed = Objects.requireNonNull(breed, "breed");
    }

    public List<Type> getTypes() {
        return breed.getTypes();
    }

    public int getLevel() {
        return level;
    }

    protected void setLevel(int level) {
        if (level < MIN_LEVEL || level > MAX_LEVEL) {
            throw new IllegalArgumentException("Invalid level: " + level);
        }
        this.level = level;
    }

    // ---------------------------------------------------------------- stats

    /** @return the value of the stat without the temporary battle changes */
    public int getStat(Stat stat) {
        return stats.get(stat);
    }

    /**
     * @param stat stat (Attack, Defense, Sp. Attack, Sp. Defense or Speed)
     * @return the value used in battle, i.e. the stat multiplied by its stage (at least 1)
     */
    public int getEffectiveStat(BattleStat stat) {
        if (stat.stat() == null) {
            throw new IllegalArgumentException(stat + " is not a numeric stat");
        }
        return (int) Math.max(1, Math.floor(getStat(stat.stat()) * stages.multiplier(stat)));
    }

    public int getIv(Stat stat) {
        return ivs.get(stat);
    }

    public int getEv(Stat stat) {
        return evs.get(stat);
    }

    /** Changes the EVs of a stat; the limits are checked by {@link OwnedPokemon}. */
    protected void setEv(Stat stat, int value) {
        evs.put(stat, value);
    }

    /** @return the temporary stat changes in the current battle */
    public StatStages getStages() {
        return stages;
    }

    // ---------------------------------------------------------------- hit points

    public int getMaxHp() {
        return getStat(Stat.HP);
    }

    public int getCurrentHp() {
        return currentHp;
    }

    /** Sets the current HP (used when restoring a save file). */
    protected void setCurrentHp(int hp) {
        this.currentHp = Math.clamp(hp, 0, getMaxHp());
    }

    /** @return {@code true} if the Pokémon has fainted (0 HP) */
    public boolean isFainted() {
        return currentHp <= 0;
    }

    /**
     * Removes HP from the Pokémon without going below zero.
     *
     * @param amount damage to deal (not negative)
     * @return the HP actually lost
     */
    public int takeDamage(int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Damage cannot be negative");
        }
        int lost = Math.min(amount, currentHp);
        currentHp -= lost;
        return lost;
    }

    /** Fully heals the Pokémon: HP and PP restored, stat changes reset. */
    public void heal() {
        currentHp = getMaxHp();
        moves.replaceAll((move, pp) -> move.pp());
        stages.reset();
    }

    // ---------------------------------------------------------------- moves

    /** @return the known moves, in the order they were learned */
    public List<Move> getMoves() {
        return List.copyOf(moves.keySet());
    }

    /** @return move → remaining PP (read only) */
    public Map<Move, Integer> getMovesWithPp() {
        return Collections.unmodifiableMap(moves);
    }

    public boolean knowsMove(Move move) {
        return moves.containsKey(move);
    }

    /** @return the remaining PP of the move (0 if the Pokémon does not know it) */
    public int getPp(Move move) {
        return moves.getOrDefault(move, 0);
    }

    /** @return the moves that still have PP */
    public List<Move> getUsableMoves() {
        return moves.entrySet().stream().filter(e -> e.getValue() > 0).map(Map.Entry::getKey).toList();
    }

    /**
     * Spends one PP of the move.
     *
     * @param move move to use
     * @throws IllegalStateException if the Pokémon does not know the move or has no PP left
     */
    public void spendPp(Move move) {
        int pp = getPp(move);
        if (pp <= 0) {
            throw new IllegalStateException(getName() + " cannot use " + move.name());
        }
        moves.put(move, pp - 1);
    }

    /**
     * Adds a move with the given PP.
     *
     * @param move move
     * @param pp   current PP
     * @throws IllegalStateException if the Pokémon already knows four moves
     */
    protected void addMove(Move move, int pp) {
        if (!moves.containsKey(move) && moves.size() >= MAX_MOVES) {
            throw new IllegalStateException(getName() + " already knows " + MAX_MOVES + " moves");
        }
        moves.put(move, Math.clamp(pp, 0, move.pp()));
    }

    protected void removeMove(Move move) {
        moves.remove(move);
    }

    // ---------------------------------------------------------------- rewards

    /**
     * Experience points earned by whoever defeats this Pokémon: they grow with the strength of the
     * species and with the level.
     *
     * @return experience points (at least 1)
     */
    public int getExperienceYield() {
        return Math.max(1, breed.getTotalBaseStats() * level / 14);
    }

    @Override
    public String toString() {
        return getName() + " Lv." + level + " (" + currentHp + "/" + getMaxHp() + " HP)";
    }
}
