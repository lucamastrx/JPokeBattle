package it.jpokebattle.model.pokemon;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StatStagesTest {

    @Test
    void stagesAreClamped() {
        StatStages stages = new StatStages();
        assertEquals(-2, stages.change(BattleStat.DEFENSE, -2));
        assertEquals(-4, stages.change(BattleStat.DEFENSE, -10));
        assertEquals(StatStages.MIN, stages.get(BattleStat.DEFENSE));
        assertEquals(0, stages.change(BattleStat.DEFENSE, -1));
    }

    @Test
    void multipliersMatchTheGames() {
        assertEquals(1.0, StatStages.statMultiplier(0));
        assertEquals(1.5, StatStages.statMultiplier(1));
        assertEquals(4.0, StatStages.statMultiplier(6));
        assertEquals(0.25, StatStages.statMultiplier(-6));
        assertEquals(2.0 / 3.0, StatStages.statMultiplier(-1), 1e-9);
        assertEquals(1.0 / 3.0, StatStages.accuracyMultiplier(-6), 1e-9);
        assertEquals(3.0, StatStages.accuracyMultiplier(6));
    }

    @Test
    void resetClearsEverything() {
        StatStages stages = new StatStages();
        stages.change(BattleStat.ATTACK, 3);
        stages.change(BattleStat.EVASION, -1);
        stages.reset();
        assertEquals(0, stages.get(BattleStat.ATTACK));
        assertEquals(1.0, stages.multiplier(BattleStat.EVASION));
    }
}
