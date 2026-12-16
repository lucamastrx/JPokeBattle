package it.jpokebattle.model.battle;

import it.jpokebattle.model.battle.BattleEvent.BattleLost;
import it.jpokebattle.model.battle.BattleEvent.BattleWon;
import it.jpokebattle.model.battle.BattleEvent.Evolved;
import it.jpokebattle.model.battle.BattleEvent.ExperienceGained;
import it.jpokebattle.model.battle.BattleEvent.Fainted;
import it.jpokebattle.model.battle.BattleEvent.LevelUp;
import it.jpokebattle.model.battle.BattleEvent.MoveLearnPending;
import it.jpokebattle.model.battle.BattleEvent.MoveMissed;
import it.jpokebattle.model.battle.BattleEvent.MoveUsed;
import it.jpokebattle.model.battle.BattleEvent.NoEffect;
import it.jpokebattle.model.battle.BattleEvent.PokemonSwitched;
import it.jpokebattle.model.battle.BattleEvent.Recoil;
import it.jpokebattle.model.battle.BattleEvent.StatChanged;
import it.jpokebattle.model.battle.BattleEvent.SwitchRequired;
import it.jpokebattle.model.player.BotPlayer;
import it.jpokebattle.model.player.HumanPlayer;
import it.jpokebattle.model.pokemon.BattleStat;
import it.jpokebattle.model.pokemon.Move;
import it.jpokebattle.model.pokemon.OwnedPokemon;
import it.jpokebattle.model.pokemon.Pokemon;
import it.jpokebattle.testutil.FixedRandom;
import org.junit.jupiter.api.Test;

import java.util.List;

import static it.jpokebattle.testutil.TestData.bot;
import static it.jpokebattle.testutil.TestData.drainPp;
import static it.jpokebattle.testutil.TestData.human;
import static it.jpokebattle.testutil.TestData.move;
import static it.jpokebattle.testutil.TestData.owned;
import static it.jpokebattle.testutil.TestData.wild;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BattleTest {

    private static Battle battle(HumanPlayer human, BotPlayer bot) {
        return new Battle(human, bot, new FixedRandom(0.5));
    }

    /** Level 30 Garchomp with 1 HP and minimum Speed: the player's Pokémon beats it with the first hit. */
    private static Pokemon weakenedGarchomp() {
        Pokemon garchomp = wild("Garchomp", 30);
        garchomp.takeDamage(garchomp.getMaxHp() - 1);
        garchomp.getStages().change(BattleStat.SPEED, -6);
        return garchomp;
    }

    private static <T extends BattleEvent> List<T> eventsOf(List<BattleEvent> events, Class<T> type) {
        return events.stream().filter(type::isInstance).map(type::cast).toList();
    }

    @Test
    void fasterPokemonMovesFirst() {
        OwnedPokemon charmander = owned("Charmander", 10);
        Pokemon squirtle = wild("Squirtle", 10);
        Battle battle = battle(human(charmander), bot(squirtle));
        List<MoveUsed> moves = eventsOf(battle.useMove(move("Scratch")), MoveUsed.class);
        assertEquals(2, moves.size());
        assertSame(charmander, moves.get(0).user());
        assertSame(squirtle, moves.get(1).user());
    }

    @Test
    void priorityBeatsSpeed() {
        OwnedPokemon beartic = owned("Beartic", 10);   // base Speed 50, Aqua Jet has priority +1
        Pokemon charmander = wild("Charmander", 10);  // base Speed 65
        Battle battle = battle(human(beartic), bot(charmander));
        List<MoveUsed> moves = eventsOf(battle.useMove(move("Aqua Jet")), MoveUsed.class);
        assertSame(beartic, moves.getFirst().user());
    }

    @Test
    void faintedPokemonDoesNotAttack() {
        OwnedPokemon charizard = owned("Charizard", 60);
        Pokemon bulbasaur = wild("Bulbasaur", 5);
        Battle battle = battle(human(charizard), bot(bulbasaur));
        List<BattleEvent> events = battle.useMove(move("Flame Thrower"));
        assertEquals(1, eventsOf(events, MoveUsed.class).size());
        assertEquals(1, eventsOf(events, BattleWon.class).size());
        assertEquals(Battle.State.WON, battle.getState());
        assertTrue(battle.isOver());
        assertThrows(IllegalStateException.class, () -> battle.useMove(move("Flame Thrower")));
    }

    @Test
    void botSendsNextPokemonAfterKo() {
        OwnedPokemon charizard = owned("Charizard", 60);
        Pokemon first = wild("Bulbasaur", 5);
        Pokemon second = wild("Squirtle", 5);
        Battle battle = battle(human(charizard), bot(first, second));
        List<BattleEvent> events = battle.useMove(move("Flame Thrower"));
        List<PokemonSwitched> switches = eventsOf(events, PokemonSwitched.class);
        assertEquals(1, switches.size());
        assertSame(second, switches.getFirst().pokemon());
        assertSame(second, battle.getBot().getActivePokemon());
        assertEquals(1, eventsOf(events, MoveUsed.class).size(), "the new Pokémon does not attack in the turn it comes in");
        assertEquals(Battle.State.IN_PROGRESS, battle.getState());
    }

    @Test
    void playerMustReplaceFaintedPokemon() {
        OwnedPokemon bulbasaur = owned("Bulbasaur", 5);
        OwnedPokemon squirtle = owned("Squirtle", 5);
        Battle battle = battle(human(bulbasaur, squirtle), bot(wild("Charizard", 60)));
        List<BattleEvent> events = battle.useMove(move("Tackle"));
        assertEquals(1, eventsOf(events, SwitchRequired.class).size());
        assertEquals(1, eventsOf(events, MoveUsed.class).size(), "Bulbasaur, being slower, faints before acting");
        assertEquals(Battle.State.SWITCH_REQUIRED, battle.getState());
        assertThrows(IllegalStateException.class, () -> battle.useMove(move("Tackle")));
        assertThrows(IllegalArgumentException.class, () -> battle.switchPokemon(bulbasaur));

        List<BattleEvent> afterSwitch = battle.switchPokemon(squirtle);
        assertEquals(List.of(new PokemonSwitched(battle.getHuman(), squirtle)), afterSwitch,
                "after a knockout the switch is free: the opponent does not attack");
        assertEquals(Battle.State.IN_PROGRESS, battle.getState());
    }

    @Test
    void losingTheLastPokemonEndsTheBattle() {
        Battle battle = battle(human(owned("Bulbasaur", 5)), bot(wild("Charizard", 60)));
        List<BattleEvent> events = battle.useMove(move("Tackle"));
        assertEquals(1, eventsOf(events, BattleLost.class).size());
        assertEquals(Battle.State.LOST, battle.getState());
    }

    @Test
    void voluntarySwitchHappensBeforeTheOpponentMoves() {
        OwnedPokemon charmander = owned("Charmander", 10);
        OwnedPokemon squirtle = owned("Squirtle", 10);
        Pokemon enemy = wild("Pikachu", 10);
        Battle battle = battle(human(charmander, squirtle), bot(enemy));
        charmander.getStages().change(BattleStat.ATTACK, 2);
        List<BattleEvent> events = battle.switchPokemon(squirtle);
        assertTrue(events.getFirst() instanceof PokemonSwitched);
        assertEquals(0, charmander.getStages().get(BattleStat.ATTACK), "the Pokémon called back loses its stat changes");
        assertSame(squirtle, eventsOf(events, BattleEvent.DamageDealt.class).getFirst().target());
        assertThrows(IllegalArgumentException.class, () -> battle.switchPokemon(squirtle));
    }

    @Test
    void movesWithoutPpCannotBeUsed() {
        OwnedPokemon charmander = owned("Charmander", 10);
        Battle battle = battle(human(charmander), bot(wild("Squirtle", 10)));
        assertThrows(IllegalArgumentException.class, () -> battle.useMove(move("Water Gun")));
        assertThrows(IllegalArgumentException.class, () -> battle.useMove(Move.STRUGGLE));
        drainPp(charmander);
        assertThrows(IllegalArgumentException.class, () -> battle.useMove(move("Scratch")));
        List<BattleEvent> events = battle.useMove(Move.STRUGGLE);
        assertEquals(1, eventsOf(events, Recoil.class).size());
    }

    @Test
    void statMovesChangeStages() {
        OwnedPokemon charmander = owned("Charmander", 10);
        Pokemon squirtle = wild("Squirtle", 10);
        Battle battle = battle(human(charmander), bot(squirtle));
        List<StatChanged> changes = eventsOf(battle.useMove(move("Growl")), StatChanged.class);
        assertEquals(new StatChanged(squirtle, BattleStat.ATTACK, -1, -1), changes.getFirst());
        assertEquals(-1, squirtle.getStages().get(BattleStat.ATTACK));
    }

    @Test
    void immuneTargetsTakeNoDamage() {
        OwnedPokemon garchomp = owned("Garchomp", 20);   // knows Bulldoze (Ground)
        Pokemon charizard = wild("Charizard", 30);       // Fire/Flying: immune to Ground
        Battle battle = battle(human(garchomp), bot(charizard));
        List<BattleEvent> events = battle.useMove(move("Bulldoze"));
        assertEquals(1, eventsOf(events, NoEffect.class).size());
    }

    @Test
    void lowAccuracyMovesCanMiss() {
        OwnedPokemon pikachu = owned("Pikachu", 30);
        Battle battle = new Battle(human(pikachu), bot(wild("Squirtle", 30)), new FixedRandom(0.8));
        List<BattleEvent> events = battle.useMove(move("Iron Tail")); // accuracy 75
        assertSame(pikachu, eventsOf(events, MoveMissed.class).getFirst().user());
    }

    @Test
    void winnerGainsExperienceAndLevels() {
        OwnedPokemon charmander = owned("Charmander", 10);
        Pokemon garchomp = weakenedGarchomp();
        Battle battle = battle(human(charmander), bot(garchomp));
        List<BattleEvent> events = battle.useMove(move("Scratch"));
        assertEquals(1, eventsOf(events, Fainted.class).size());
        assertEquals(garchomp.getExperienceYield(), eventsOf(events, ExperienceGained.class).getFirst().amount());
        assertEquals(List.of(11, 12, 13), eventsOf(events, LevelUp.class).stream().map(LevelUp::level).toList());
        assertEquals(13, charmander.getLevel());
        assertEquals(3, charmander.getEv(it.jpokebattle.model.pokemon.Stat.ATTACK));
    }

    @Test
    void levelUpCanTriggerEvolution() {
        OwnedPokemon charmander = owned("Charmander", 15);
        Pokemon garchomp = weakenedGarchomp();
        Battle battle = battle(human(charmander), bot(garchomp));
        List<Evolved> evolutions = eventsOf(battle.useMove(move("Scratch")), Evolved.class);
        assertEquals(1, evolutions.size());
        assertEquals("Charmander", evolutions.getFirst().from().getName());
        assertEquals("Charmeleon", charmander.getName());
    }

    @Test
    void fullMovesetAsksThePlayer() {
        OwnedPokemon beartic = owned("Beartic", 20);
        Pokemon garchomp = weakenedGarchomp();
        Battle battle = battle(human(beartic), bot(garchomp));
        Move attack = beartic.getMoves().stream().filter(Move::isDamaging).findFirst().orElseThrow();
        List<MoveLearnPending> pending = eventsOf(battle.useMove(attack), MoveLearnPending.class);
        assertEquals(1, pending.size());
        assertEquals(beartic.getBreed().getLearnset().get(21), pending.getFirst().move());
        assertFalse(beartic.knowsMove(pending.getFirst().move()), "the move is learned only after the player's choice");
    }

    @Test
    void battleStartsWithAnAvailablePokemon() {
        OwnedPokemon fainted = owned("Bulbasaur", 5);
        OwnedPokemon healthy = owned("Squirtle", 5);
        fainted.takeDamage(1000);
        Battle battle = battle(human(fainted, healthy), bot(wild("Pikachu", 5)));
        assertSame(healthy, battle.getHuman().getActivePokemon());
        assertEquals(1, battle.start().size());
        OwnedPokemon alone = owned("Bulbasaur", 5);
        alone.takeDamage(1000);
        assertThrows(IllegalArgumentException.class, () -> battle(human(alone), bot(wild("Pikachu", 5))));
    }
}
