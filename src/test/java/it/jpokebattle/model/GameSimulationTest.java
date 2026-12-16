package it.jpokebattle.model;

import it.jpokebattle.model.battle.Battle;
import it.jpokebattle.model.battle.BattleEvent;
import it.jpokebattle.model.player.HumanPlayer;
import it.jpokebattle.model.pokemon.Move;
import it.jpokebattle.model.pokemon.OwnedPokemon;
import it.jpokebattle.model.pokemon.Pokemon;
import it.jpokebattle.model.type.TypeEffectiveness;
import it.jpokebattle.testutil.InMemoryStorage;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.util.Comparator;
import java.util.List;
import java.util.SplittableRandom;

import static it.jpokebattle.testutil.TestData.POKEDEX;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Automatically plays many complete series (player choices included) and checks that the rules stay
 * consistent: no exceptions, HP and PP within limits, at most four moves, valid states.
 */
class GameSimulationTest {

    private static final int SERIES = 60;
    private static final int MAX_TURNS_PER_BATTLE = 500;

    @Test
    void manySeriesRunWithoutBreakingTheRules() {
        SplittableRandom random = new SplittableRandom(2024);
        InMemoryStorage storage = new InMemoryStorage();
        GameSession session = new GameSession(POKEDEX, storage, random, Clock.systemUTC());
        int battles = 0;
        int wins = 0;
        for (int s = 0; s < SERIES; s++) {
            Battle battle = session.startSeries();
            while (true) {
                battles++;
                playUntilOver(battle, random);
                if (battle.getState() == Battle.State.LOST) {
                    session.endSeries();
                    session.healTeam();
                    break;
                }
                wins++;
                session.recordWin();
                if (!session.isSeriesActive()) {
                    session.healTeam(); // win with an exhausted team: the series ended by itself
                    break;
                }
                if (session.getWinStreak() >= 15) {
                    session.endSeries();
                    break;
                }
                battle = session.nextBattle();
            }
        }
        assertTrue(battles > SERIES);
        assertTrue(wins > 0, "the player must be able to win some battles");
        assertEquals(Math.min(SERIES, 10), session.getLeaderboard().getEntries().size());
    }

    private static void playUntilOver(Battle battle, SplittableRandom random) {
        HumanPlayer human = battle.getHuman();
        for (int turn = 0; turn < MAX_TURNS_PER_BATTLE && !battle.isOver(); turn++) {
            List<BattleEvent> events;
            if (battle.getState() == Battle.State.SWITCH_REQUIRED) {
                events = battle.switchPokemon(human.getTeam().getAvailablePokemon().getFirst());
            } else if (random.nextInt(10) == 0 && human.getTeam().getAvailablePokemon().size() > 1) {
                OwnedPokemon other = human.getTeam().getAvailablePokemon().stream()
                        .filter(p -> p != human.getActivePokemon()).findFirst().orElseThrow();
                events = battle.switchPokemon(other);
            } else {
                events = battle.useMove(bestMove(human.getActivePokemon(), battle.getBot().getActivePokemon()));
            }
            for (BattleEvent event : events) {
                if (event instanceof BattleEvent.MoveLearnPending pending) {
                    // the simulated player forgets its weakest move
                    Move weakest = pending.pokemon().getMoves().stream()
                            .min(Comparator.comparingInt(Move::power)).orElseThrow();
                    pending.pokemon().replaceMove(weakest, pending.move());
                }
            }
            checkInvariants(battle);
        }
        assertTrue(battle.isOver(), "a battle should not last more than " + MAX_TURNS_PER_BATTLE + " turns");
    }

    private static Move bestMove(Pokemon user, Pokemon target) {
        return user.getUsableMoves().stream()
                .max(Comparator.comparingDouble(m -> m.power() * TypeEffectiveness.of(m.type(), target.getTypes())))
                .orElse(Move.STRUGGLE);
    }

    private static void checkInvariants(Battle battle) {
        for (Pokemon p : List.<Pokemon>copyOf(battle.getHuman().getTeam().getPokemonList())) {
            checkPokemon(p);
        }
        for (Pokemon p : battle.getBot().getTeam().getPokemonList()) {
            checkPokemon(p);
        }
        if (battle.getState() == Battle.State.IN_PROGRESS) {
            assertTrue(!battle.getHuman().getActivePokemon().isFainted(), "a fainted Pokémon is in battle");
            assertTrue(!battle.getBot().getActivePokemon().isFainted(), "the opponent has a fainted Pokémon in battle");
        }
    }

    private static void checkPokemon(Pokemon p) {
        assertTrue(p.getCurrentHp() >= 0 && p.getCurrentHp() <= p.getMaxHp(), "HP out of bounds: " + p);
        assertTrue(!p.getMoves().isEmpty() && p.getMoves().size() <= Pokemon.MAX_MOVES, "invalid number of moves: " + p);
        p.getMovesWithPp().forEach((move, pp) -> assertTrue(pp >= 0 && pp <= move.pp(), "invalid PP: " + move));
        assertTrue(p.getLevel() >= 1 && p.getLevel() <= 100);
    }
}
