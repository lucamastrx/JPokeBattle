package it.jpokebattle.model.pokemon;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static it.jpokebattle.testutil.TestData.POKEDEX;
import static it.jpokebattle.testutil.TestData.move;
import static it.jpokebattle.testutil.TestData.owned;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OwnedPokemonTest {

    @Test
    void startsWithTheExperienceOfItsLevel() {
        OwnedPokemon charmander = owned("Charmander", 10);
        assertEquals(1000, charmander.getExperience());
        assertEquals(11 * 11 * 11 - 1000, charmander.getExperienceToNextLevel());
        assertFalse(charmander.canLevelUp());
        assertThrows(IllegalStateException.class, charmander::levelUp);
    }

    @Test
    void levelsUpOneLevelAtATime() {
        OwnedPokemon charmander = owned("Charmander", 10);
        int attackBefore = charmander.getStat(Stat.ATTACK);
        charmander.gainExperience(13 * 13 * 13 - 1000); // enough to reach level 13
        int levels = 0;
        while (charmander.canLevelUp()) {
            charmander.levelUp();
            levels++;
        }
        assertEquals(3, levels);
        assertEquals(13, charmander.getLevel());
        assertTrue(charmander.getStat(Stat.ATTACK) > attackBefore);
    }

    @Test
    void levelUpKeepsDamageTaken() {
        OwnedPokemon charmander = owned("Charmander", 10);
        charmander.takeDamage(10);
        int missing = charmander.getMaxHp() - charmander.getCurrentHp();
        charmander.gainExperience(5000);
        charmander.levelUp();
        assertEquals(missing, charmander.getMaxHp() - charmander.getCurrentHp());
    }

    @Test
    void experienceIsCappedAtLevel100() {
        OwnedPokemon pokemon = owned("Charizard", 100);
        pokemon.gainExperience(Integer.MAX_VALUE);
        assertEquals(OwnedPokemon.experienceForLevel(100), pokemon.getExperience());
        assertFalse(pokemon.canLevelUp());
        assertEquals(0, pokemon.getExperienceToNextLevel());
    }

    @Test
    void evsRespectLimits() {
        OwnedPokemon pokemon = owned("Charmander", 10);
        for (int i = 0; i < 100; i++) {
            pokemon.gainEvs(new EvYield(Stat.ATTACK, 3));
        }
        assertEquals(OwnedPokemon.MAX_EV_PER_STAT, pokemon.getEv(Stat.ATTACK));
        pokemon.gainEvs(new EvYield(Stat.SPEED, 252));
        assertEquals(6, pokemon.gainEvs(new EvYield(Stat.HP, 10)));
        assertEquals(OwnedPokemon.MAX_TOTAL_EVS, pokemon.getTotalEvs());
        assertEquals(0, pokemon.gainEvs(new EvYield(Stat.DEFENSE, 3)));
    }

    @Test
    void learnsMoveWhenThereIsRoom() {
        OwnedPokemon charmander = owned("Charmander", 14); // knows Growl, Scratch and Ember
        assertEquals(3, charmander.getMoves().size());
        charmander.gainExperience(15 * 15 * 15 - charmander.getExperience());
        charmander.levelUp();
        assertEquals(move("Leer"), charmander.getMoveToLearn().orElseThrow());
        assertTrue(charmander.learnMove(move("Leer")));
        assertEquals(4, charmander.getMoves().size());
        assertFalse(charmander.getMoveToLearn().isPresent(), "a move already known must not be offered again");
        assertFalse(charmander.learnMove(move("Leer")));
    }

    @Test
    void replacingAMoveWhenFull() {
        OwnedPokemon beartic = owned("Beartic", 20);
        assertEquals(4, beartic.getMoves().size());
        Move newMove = beartic.getBreed().getLearnset().get(21);
        assertFalse(beartic.learnMove(newMove));
        Move forgotten = beartic.getMoves().getFirst();
        beartic.replaceMove(forgotten, newMove);
        assertTrue(beartic.knowsMove(newMove));
        assertFalse(beartic.knowsMove(forgotten));
        assertEquals(newMove.pp(), beartic.getPp(newMove));
        assertThrows(IllegalArgumentException.class, () -> beartic.replaceMove(forgotten, move("Ember")));
    }

    @Test
    void evolvesAndRecalculatesStats() {
        OwnedPokemon charmander = owned("Charmander", 15);
        charmander.takeDamage(5);
        charmander.gainExperience(16 * 16 * 16 - charmander.getExperience());
        charmander.levelUp();
        assertTrue(charmander.canEvolve());
        int attackBefore = charmander.getStat(Stat.ATTACK);
        Breed previous = charmander.evolve();
        assertEquals("Charmander", previous.getName());
        assertEquals("Charmeleon", charmander.getName());
        assertTrue(charmander.getStat(Stat.ATTACK) > attackBefore, "the stats must use the new species");
        assertEquals(5, charmander.getMaxHp() - charmander.getCurrentHp());
        assertFalse(charmander.canEvolve());
        assertThrows(IllegalStateException.class, charmander::evolve);
    }

    @Test
    void restoreRebuildsTheSamePokemon() {
        OwnedPokemon original = owned("Squirtle", 12);
        original.takeDamage(7);
        original.spendPp(move("Tackle"));
        original.gainEvs(new EvYield(Stat.DEFENSE, 4));
        Map<Stat, Integer> ivs = new LinkedHashMap<>();
        Map<Stat, Integer> evs = new LinkedHashMap<>();
        for (Stat stat : Stat.values()) {
            ivs.put(stat, original.getIv(stat));
            evs.put(stat, original.getEv(stat));
        }
        OwnedPokemon copy = OwnedPokemon.restore(POKEDEX.getBreed("Squirtle"), 12, original.getExperience(),
                ivs, evs, original.getCurrentHp(), original.getMovesWithPp());
        assertEquals(original.getCurrentHp(), copy.getCurrentHp());
        assertEquals(original.getMoves(), copy.getMoves());
        assertEquals(original.getPp(move("Tackle")), copy.getPp(move("Tackle")));
        assertEquals(4, copy.getEv(Stat.DEFENSE));
        assertThrows(IllegalArgumentException.class, () -> OwnedPokemon.restore(POKEDEX.getBreed("Squirtle"), 12, 0,
                ivs, evs, 10, Map.of()));
    }
}
