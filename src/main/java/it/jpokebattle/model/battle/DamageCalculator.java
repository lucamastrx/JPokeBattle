package it.jpokebattle.model.battle;

import it.jpokebattle.model.pokemon.BattleStat;
import it.jpokebattle.model.pokemon.Move;
import it.jpokebattle.model.pokemon.Pokemon;
import it.jpokebattle.model.pokemon.StatEffect;
import it.jpokebattle.model.pokemon.StatStages;
import it.jpokebattle.model.type.TypeEffectiveness;

import java.util.Objects;
import java.util.random.RandomGenerator;

/**
 * The numeric rules of a battle: chance to hit and damage calculation.
 * <p>
 * Damage formula (as in the games):
 * {@code (floor(floor(floor(2·L/5 + 2) · Power · A / D) / 50) + 2) × STAB × effectiveness × critical × random}
 * where A and D are Attack and Defense (or their special versions) already multiplied by the in-battle
 * stages, STAB is 1.5 when the move's type is one of the user's types, a critical hit doubles the damage
 * with probability 1/16 and the random factor is between 0.85 and 1.
 */
public class DamageCalculator {

    static final double CRITICAL_CHANCE = 1.0 / 16;
    static final double CRITICAL_MULTIPLIER = 2.0;
    static final double STAB = 1.5;
    static final double MIN_RANDOM_FACTOR = 0.85;

    private final RandomGenerator random;

    public DamageCalculator(RandomGenerator random) {
        this.random = Objects.requireNonNull(random, "random");
    }

    /**
     * Result of the damage calculation.
     *
     * @param damage        HP to remove
     * @param effectiveness type multiplier (0 = no effect)
     * @param critical      whether it was a critical hit
     */
    public record Result(int damage, double effectiveness, boolean critical) { }

    /**
     * Computes the damage of a move (without applying it).
     *
     * @param attacker who uses the move
     * @param move     the move
     * @param defender who receives it
     * @return the result; the damage is at least 1 if the move has an effect
     */
    public Result calculate(Pokemon attacker, Move move, Pokemon defender) {
        if (!move.isDamaging()) {
            return new Result(0, 1.0, false);
        }
        double effectiveness = TypeEffectiveness.of(move.type(), defender.getTypes());
        if (effectiveness == 0) {
            return new Result(0, 0, false);
        }
        boolean critical = random.nextDouble() < CRITICAL_CHANCE;
        int attack = attacker.getEffectiveStat(move.isSpecial() ? BattleStat.SP_ATTACK : BattleStat.ATTACK);
        int defense = defender.getEffectiveStat(move.isSpecial() ? BattleStat.SP_DEFENSE : BattleStat.DEFENSE);

        double levelFactor = Math.floor(2.0 * attacker.getLevel() / 5 + 2);
        double base = Math.floor(Math.floor(levelFactor * move.power() * attack / defense) / 50) + 2;
        double stab = attacker.getTypes().contains(move.type()) ? STAB : 1.0;
        double randomFactor = MIN_RANDOM_FACTOR + random.nextDouble() * (1 - MIN_RANDOM_FACTOR);
        double damage = base * stab * effectiveness * (critical ? CRITICAL_MULTIPLIER : 1.0) * randomFactor;
        return new Result(Math.max(1, (int) Math.floor(damage)), effectiveness, critical);
    }

    /**
     * Decides whether a move hits. Status moves that only affect the user always hit; the others hit with
     * probability {@code accuracy × multiplier(attacker's accuracy stage − target's evasion stage)}.
     *
     * @param attacker who uses the move
     * @param move     the move
     * @param defender the target
     * @return {@code true} if the move hits
     */
    public boolean rollHit(Pokemon attacker, Move move, Pokemon defender) {
        return random.nextDouble() < hitChance(attacker, move, defender);
    }

    /**
     * @param attacker who uses the move
     * @param move     the move
     * @param defender the target
     * @return the chance to hit, between 0 and 1
     */
    public static double hitChance(Pokemon attacker, Move move, Pokemon defender) {
        StatEffect effect = move.effect();
        if (!move.isDamaging() && effect != null && effect.target() == StatEffect.Target.SELF) {
            return 1.0;
        }
        int stage = attacker.getStages().get(BattleStat.ACCURACY) - defender.getStages().get(BattleStat.EVASION);
        return Math.min(1.0, move.accuracy() / 100.0 * StatStages.accuracyMultiplier(stage));
    }
}
