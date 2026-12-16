package it.jpokebattle.model;

import it.jpokebattle.model.battle.Battle;
import it.jpokebattle.model.leaderboard.LeaderboardEntry;
import it.jpokebattle.model.player.HumanPlayer;
import it.jpokebattle.model.pokemon.BattleStat;
import it.jpokebattle.model.pokemon.Move;
import it.jpokebattle.model.pokemon.OwnedPokemon;
import it.jpokebattle.model.pokemon.Pokemon;
import it.jpokebattle.testutil.InMemoryStorage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.SplittableRandom;

import static it.jpokebattle.testutil.TestData.POKEDEX;
import static it.jpokebattle.testutil.TestData.owned;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameSessionTest {

    private InMemoryStorage storage;
    private GameSession session;

    @BeforeEach
    void setUp() {
        storage = new InMemoryStorage();
        session = newSession();
    }

    private GameSession newSession() {
        return new GameSession(POKEDEX, storage, new SplittableRandom(7),
                Clock.fixed(Instant.parse("2026-01-01T10:00:00Z"), ZoneOffset.UTC));
    }

    @Test
    void newGameStartsWithTheStarters() {
        List<String> names = session.getPlayer().getTeam().getPokemonList().stream().map(Pokemon::getName).toList();
        assertEquals(HumanPlayer.STARTERS, names);
        assertTrue(session.getPlayer().getTeam().getPokemonList().stream()
                .allMatch(p -> p.getLevel() == HumanPlayer.STARTER_LEVEL));
    }

    @Test
    void savedTeamIsLoaded() {
        storage.savedTeam = List.of(owned("Pikachu", 30));
        assertEquals("Pikachu", newSession().getPlayer().getActivePokemon().getName());
    }

    @Test
    void seriesLifecycle() {
        assertThrows(IllegalStateException.class, session::nextBattle);
        Battle first = session.startSeries();
        assertTrue(session.isSeriesActive());
        assertSame(first, session.getCurrentBattle());
        assertThrows(IllegalStateException.class, session::recordWin, "the battle has not been won yet");

        Battle second = session.nextBattle();
        assertNotSame(first, second);
        assertTrue(second.getBot().getTeam().size() <= session.getPlayer().getTeam().size());

        LeaderboardEntry entry = session.endSeries();
        assertEquals(0, entry.wins());
        assertEquals(List.of("Charmander", "Bulbasaur", "Squirtle"), entry.team());
        assertFalse(session.isSeriesActive());
        assertNull(session.getCurrentBattle());
        assertEquals(List.of(entry), storage.savedLeaderboard);
        assertTrue(storage.teamSaves > 0);
    }

    @Test
    void winningWithAnExhaustedTeamEndsTheSeries() {
        Battle battle = session.startSeries();
        // at the start of a series the opponent has a single Pokémon
        assertEquals(1, battle.getBot().getTeam().size());
        Pokemon enemy = battle.getBot().getActivePokemon();
        enemy.takeDamage(enemy.getCurrentHp() - 1);
        enemy.getStages().change(BattleStat.SPEED, -6);
        OwnedPokemon active = session.getPlayer().getActivePokemon();
        session.getPlayer().getTeam().getPokemonList().stream().filter(p -> p != active).forEach(p -> p.takeDamage(1000));
        active.takeDamage(active.getCurrentHp() - 1);
        active.getMoves().forEach(m -> { while (active.getPp(m) > 0) { active.spendPp(m); } });

        battle.useMove(Move.STRUGGLE); // knocks out the opponent, but the recoil also knocks out the player
        assertEquals(Battle.State.WON, battle.getState());
        assertTrue(session.getPlayer().getTeam().allFainted());

        session.recordWin();
        assertFalse(session.isSeriesActive());
        assertEquals(1, session.getLastResult().orElseThrow().wins());
    }

    @Test
    void healingRestoresTheTeamAndSaves() {
        OwnedPokemon active = session.getPlayer().getActivePokemon();
        active.takeDamage(5);
        session.healTeam();
        assertEquals(active.getMaxHp(), active.getCurrentHp());
        assertEquals(1, storage.teamSaves);
    }

    @Test
    void startingASeriesWithAFaintedTeamHealsIt() {
        session.getPlayer().getTeam().getPokemonList().forEach(p -> p.takeDamage(1000));
        session.startSeries();
        assertFalse(session.getPlayer().getTeam().allFainted());
    }
}
