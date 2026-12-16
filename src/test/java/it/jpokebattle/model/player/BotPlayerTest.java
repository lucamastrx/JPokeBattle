package it.jpokebattle.model.player;

import it.jpokebattle.model.pokemon.BattleStat;
import it.jpokebattle.model.pokemon.Move;
import it.jpokebattle.model.pokemon.Pokemon;
import org.junit.jupiter.api.Test;

import static it.jpokebattle.testutil.TestData.bot;
import static it.jpokebattle.testutil.TestData.drainPp;
import static it.jpokebattle.testutil.TestData.move;
import static it.jpokebattle.testutil.TestData.wild;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class BotPlayerTest {

    @Test
    void prefersSuperEffectiveMoves() {
        // Squirtle lv10 knows Tackle (Normal) and Bubble (Water): against Charmander it picks Bubble
        BotPlayer bot = bot(wild("Squirtle", 10));
        assertEquals(move("Bubble"), bot.chooseMove(wild("Charmander", 10)));
    }

    @Test
    void avoidsMovesWithoutPp() {
        Pokemon squirtle = wild("Squirtle", 10);
        BotPlayer bot = bot(squirtle);
        while (squirtle.getPp(move("Bubble")) > 0) {
            squirtle.spendPp(move("Bubble"));
        }
        assertEquals(move("Tackle"), bot.chooseMove(wild("Charmander", 10)));
    }

    @Test
    void usesStruggleWhenOutOfPp() {
        Pokemon squirtle = wild("Squirtle", 10);
        drainPp(squirtle);
        assertSame(Move.STRUGGLE, bot(squirtle).chooseMove(wild("Charmander", 10)));
    }

    @Test
    void weakensMuchStrongerOpponents() {
        // Charmander lv5 knows Scratch and Growl (which lowers Attack): against an opponent
        // 25 levels higher it first tries to weaken it.
        BotPlayer bot = bot(wild("Charmander", 5));
        Pokemon strong = wild("Blastoise", 30);
        assertEquals(move("Growl"), bot.chooseMove(strong));
        strong.getStages().change(BattleStat.ATTACK, -2);
        assertEquals(move("Scratch"), bot.chooseMove(strong), "with the Attack already lowered it goes back to attacking");
    }

    @Test
    void replacementIsTheBestCounter() {
        Pokemon fainted = wild("Bulbasaur", 10);
        Pokemon squirtle = wild("Squirtle", 10);
        Pokemon pikachu = wild("Pikachu", 10);
        BotPlayer bot = bot(fainted, squirtle, pikachu);
        fainted.takeDamage(1000);
        // against Gyarados (Water/Flying) Pikachu's Electric moves are 4 times as effective
        assertSame(pikachu, bot.chooseReplacement(wild("Gyarados", 10)));
        squirtle.takeDamage(1000);
        pikachu.takeDamage(1000);
        assertNull(bot.chooseReplacement(wild("Gyarados", 10)));
    }
}
