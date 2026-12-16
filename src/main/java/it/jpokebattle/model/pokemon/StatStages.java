package it.jpokebattle.model.pokemon;

import java.util.EnumMap;
import java.util.Map;

/**
 * Temporary stat stages during a battle (from {@value #MIN} to {@value #MAX}).
 * <p>
 * The multipliers follow the rules of the games: for Attack, Defense, etc. a stage {@code s} is worth
 * {@code (2+s)/2} when positive and {@code 2/(2-s)} when negative; for accuracy and evasion it is worth
 * {@code (3+s)/3} or {@code 3/(3-s)}. A stat can therefore never drop below a quarter (or a third) of
 * its value: this prevents negative damage and divisions by zero.
 */
public class StatStages {

    public static final int MIN = -6;
    public static final int MAX = 6;

    private final Map<BattleStat, Integer> stages = new EnumMap<>(BattleStat.class);

    /** @return the current stage of the stat (0 if unchanged) */
    public int get(BattleStat stat) {
        return stages.getOrDefault(stat, 0);
    }

    /**
     * Changes the stage of a stat, staying within the limits.
     *
     * @param stat  the stat to change
     * @param delta requested change (positive or negative)
     * @return the change actually applied (0 if the stat was already at its limit)
     */
    public int change(BattleStat stat, int delta) {
        int current = get(stat);
        int updated = Math.clamp((long) current + delta, MIN, MAX);
        stages.put(stat, updated);
        return updated - current;
    }

    /** Resets every stat to stage 0. */
    public void reset() {
        stages.clear();
    }

    /** @return the multiplier to apply to the stat according to its stage */
    public double multiplier(BattleStat stat) {
        return stat == BattleStat.ACCURACY || stat == BattleStat.EVASION
                ? accuracyMultiplier(get(stat))
                : statMultiplier(get(stat));
    }

    /**
     * Multiplier for the "regular" stats (Attack, Defense, ...).
     *
     * @param stage stage between {@value #MIN} and {@value #MAX}
     * @return the matching multiplier
     */
    public static double statMultiplier(int stage) {
        int s = Math.clamp(stage, MIN, MAX);
        return s >= 0 ? (2.0 + s) / 2.0 : 2.0 / (2.0 - s);
    }

    /**
     * Multiplier for accuracy and evasion.
     *
     * @param stage stage between {@value #MIN} and {@value #MAX}
     * @return the matching multiplier
     */
    public static double accuracyMultiplier(int stage) {
        int s = Math.clamp(stage, MIN, MAX);
        return s >= 0 ? (3.0 + s) / 3.0 : 3.0 / (3.0 - s);
    }
}
