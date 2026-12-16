package it.jpokebattle.model.battle;

import it.jpokebattle.model.pokemon.BattleStat;
import it.jpokebattle.model.pokemon.Pokemon;
import it.jpokebattle.testutil.FixedRandom;
import org.junit.jupiter.api.Test;

import static it.jpokebattle.testutil.TestData.move;
import static it.jpokebattle.testutil.TestData.wild;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DamageCalculatorTest {

    private final DamageCalculator calculator = new DamageCalculator(new FixedRandom(0.5));

    @Test
    void immuneTargetTakesNoDamage() {
        DamageCalculator.Result result = calculator.calculate(wild("Garchomp", 30), move("Bulldoze"), wild("Charizard", 30));
        assertEquals(0, result.damage());
        assertEquals(0.0, result.effectiveness());
    }

    @Test
    void statusMovesDealNoDamage() {
        assertEquals(0, calculator.calculate(wild("Squirtle", 10), move("Tail Whip"), wild("Charmander", 10)).damage());
    }

    @Test
    void damageIsAlwaysAtLeastOne() {
        DamageCalculator.Result result = calculator.calculate(wild("Squirtle", 2), move("Tackle"), wild("Blastoise", 100));
        assertEquals(1, result.damage());
        assertFalse(result.critical());
    }

    @Test
    void loweredDefenseIncreasesDamageWithoutCrashing() {
        // In the original code two Leers could bring Defense down to 0 and cause a division by zero.
        Pokemon attacker = wild("Charmander", 10);
        Pokemon target = wild("Squirtle", 10);
        int normal = calculator.calculate(attacker, move("Scratch"), target).damage();
        target.getStages().change(BattleStat.DEFENSE, -6);
        int lowered = calculator.calculate(attacker, move("Scratch"), target).damage();
        assertTrue(lowered > normal, lowered + " should be > " + normal);
    }

    @Test
    void superEffectiveMovesHitHarder() {
        Pokemon squirtle = wild("Squirtle", 20);
        int vsFire = calculator.calculate(squirtle, move("Water Gun"), wild("Charmander", 20)).damage();
        int vsGrass = calculator.calculate(squirtle, move("Water Gun"), wild("Bulbasaur", 20)).damage();
        assertTrue(vsFire > vsGrass * 2, vsFire + " vs " + vsGrass);
    }

    @Test
    void criticalHitsDoubleDamage() {
        DamageCalculator critical = new DamageCalculator(new FixedRandom(0.0));
        DamageCalculator.Result result = critical.calculate(wild("Charmander", 30), move("Scratch"), wild("Squirtle", 30));
        assertTrue(result.critical());
        // with FixedRandom(0.0) the random factor is at its minimum too (0.85)
        DamageCalculator.Result normal = new DamageCalculator(new FixedRandom(0.07))
                .calculate(wild("Charmander", 30), move("Scratch"), wild("Squirtle", 30));
        assertFalse(normal.critical());
        assertTrue(result.damage() > normal.damage() * 1.7);
    }

    @Test
    void hitChanceUsesAccuracyAndEvasion() {
        Pokemon user = wild("Pikachu", 20);
        Pokemon target = wild("Squirtle", 20);
        assertEquals(1.0, DamageCalculator.hitChance(user, move("Tackle"), target));
        assertEquals(0.75, DamageCalculator.hitChance(user, move("Iron Tail"), target), 1e-9);
        target.getStages().change(BattleStat.EVASION, 3);
        assertEquals(0.5, DamageCalculator.hitChance(user, move("Tackle"), target), 1e-9);
        // moves that boost their user cannot miss
        assertEquals(1.0, DamageCalculator.hitChance(user, move("Agility"), target));
    }
}
