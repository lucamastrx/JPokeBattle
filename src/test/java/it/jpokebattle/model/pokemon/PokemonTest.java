package it.jpokebattle.model.pokemon;

import org.junit.jupiter.api.Test;

import java.util.List;

import static it.jpokebattle.testutil.TestData.drainPp;
import static it.jpokebattle.testutil.TestData.move;
import static it.jpokebattle.testutil.TestData.wild;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PokemonTest {

    @Test
    void statsFollowTheFormula() {
        // Charmander: base HP 39, base Attack 52; IV = 0 thanks to FixedRandom
        Pokemon charmander = wild("Charmander", 10);
        assertEquals(39 * 2 * 10 / 100 + 10 + 10, charmander.getMaxHp());
        assertEquals(52 * 2 * 10 / 100 + 5, charmander.getStat(Stat.ATTACK));
        assertEquals(charmander.getMaxHp(), charmander.getCurrentHp());
    }

    @Test
    void evsIncreaseStats() {
        assertEquals(Pokemon.calculateStat(Stat.ATTACK, 100, 0, 0, 50) + 31,
                Pokemon.calculateStat(Stat.ATTACK, 100, 0, 252, 50));
    }

    @Test
    void newPokemonKnowsAtMostFourMoves() {
        // At level 30 Beartic could know 7 moves: it keeps the two oldest and the two most recent
        Pokemon beartic = wild("Beartic", 30);
        List<String> moves = beartic.getMoves().stream().map(Move::name).toList();
        assertEquals(4, moves.size());
        Breed breed = beartic.getBreed();
        assertEquals(breed.getStartingMoves().get(0).name(), moves.get(0));
        assertEquals(breed.getStartingMoves().get(1).name(), moves.get(1));
        assertEquals(breed.getLearnset().get(30).name(), moves.get(3));
    }

    @Test
    void lowLevelPokemonKnowsOnlyStartingMoves() {
        Pokemon squirtle = wild("Squirtle", 5);
        assertEquals(List.of(move("Tackle"), move("Tail Whip")), squirtle.getMoves());
        assertEquals(move("Tackle").pp(), squirtle.getPp(move("Tackle")));
    }

    @Test
    void damageNeverGoesBelowZero() {
        Pokemon squirtle = wild("Squirtle", 5);
        int hp = squirtle.getCurrentHp();
        assertEquals(hp, squirtle.takeDamage(hp + 100));
        assertEquals(0, squirtle.getCurrentHp());
        assertTrue(squirtle.isFainted());
        assertThrows(IllegalArgumentException.class, () -> squirtle.takeDamage(-1));
    }

    @Test
    void healRestoresHpPpAndStages() {
        Pokemon squirtle = wild("Squirtle", 5);
        squirtle.takeDamage(10);
        squirtle.spendPp(move("Tackle"));
        squirtle.getStages().change(BattleStat.ATTACK, -2);
        squirtle.heal();
        assertEquals(squirtle.getMaxHp(), squirtle.getCurrentHp());
        assertEquals(move("Tackle").pp(), squirtle.getPp(move("Tackle")));
        assertEquals(0, squirtle.getStages().get(BattleStat.ATTACK));
    }

    @Test
    void cannotUseMovesWithoutPp() {
        Pokemon squirtle = wild("Squirtle", 5);
        drainPp(squirtle);
        assertTrue(squirtle.getUsableMoves().isEmpty());
        assertThrows(IllegalStateException.class, () -> squirtle.spendPp(move("Tackle")));
        assertThrows(IllegalStateException.class, () -> squirtle.spendPp(move("Ember")));
    }

    @Test
    void effectiveStatNeverDropsToZero() {
        Pokemon squirtle = wild("Squirtle", 2);
        squirtle.getStages().change(BattleStat.DEFENSE, -12);
        assertEquals(squirtle.getStat(Stat.DEFENSE) / 4, squirtle.getEffectiveStat(BattleStat.DEFENSE));
        assertTrue(squirtle.getEffectiveStat(BattleStat.DEFENSE) >= 1);
        assertThrows(IllegalArgumentException.class, () -> squirtle.getEffectiveStat(BattleStat.EVASION));
    }

    @Test
    void invalidLevelsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> wild("Squirtle", 0));
        assertThrows(IllegalArgumentException.class, () -> wild("Squirtle", 101));
        assertFalse(wild("Squirtle", 100).isFainted());
    }
}
