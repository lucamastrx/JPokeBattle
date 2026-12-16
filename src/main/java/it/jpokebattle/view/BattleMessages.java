package it.jpokebattle.view;

import it.jpokebattle.model.battle.BattleEvent;
import it.jpokebattle.model.player.HumanPlayer;
import it.jpokebattle.model.pokemon.Pokemon;

import java.util.ArrayList;
import java.util.List;

/**
 * Turns {@link BattleEvent}s into lines for the battle log, in the style of the games
 * ("The opposing Squirtle used Tackle!"). The model holds no user-facing text: it all lives here.
 */
public final class BattleMessages {

    private final HumanPlayer human;

    /** @param human the player, to tell their Pokémon apart from the opponent's */
    public BattleMessages(HumanPlayer human) {
        this.human = human;
    }

    /**
     * @param events events of a turn
     * @return the lines to show, in the order they happened
     */
    public List<String> describe(List<BattleEvent> events) {
        List<String> lines = new ArrayList<>();
        for (BattleEvent event : events) {
            lines.addAll(describe(event));
        }
        return lines;
    }

    private List<String> describe(BattleEvent event) {
        return switch (event) {
            case BattleEvent.BattleStarted e -> List.of(
                    e.opponent().getName() + " would like to battle!",
                    e.opponent().getName() + " sent out " + e.firstPokemon().getName() + "!");
            case BattleEvent.MoveUsed e -> List.of(e.move().isStruggle()
                    ? capitalize(who(e.user())) + " has no PP left and used Struggle!"
                    : capitalize(who(e.user())) + " used " + e.move().name() + "!");
            case BattleEvent.MoveMissed e -> List.of(capitalize(who(e.user())) + "'s attack missed!");
            case BattleEvent.NoEffect e -> List.of("It doesn't affect " + who(e.target()) + "...");
            case BattleEvent.DamageDealt e -> damage(e);
            case BattleEvent.Recoil e -> List.of(capitalize(who(e.user())) + " took " + e.damage() + " HP of recoil damage!");
            case BattleEvent.StatChanged e -> List.of(statChange(e));
            case BattleEvent.Fainted e -> List.of(capitalize(who(e.pokemon())) + " fainted!");
            case BattleEvent.PokemonSwitched e -> List.of(e.player() == human
                    ? "Go! " + e.pokemon().getName() + "!"
                    : e.player().getName() + " sent out " + e.pokemon().getName() + "!");
            case BattleEvent.ExperienceGained e -> List.of(e.pokemon().getName() + " gained " + e.amount() + " Exp. Points!");
            case BattleEvent.LevelUp e -> List.of(e.pokemon().getName() + " grew to Lv. " + e.level() + "!");
            case BattleEvent.MoveLearned e -> List.of(e.pokemon().getName() + " learned " + e.move().name() + "!");
            case BattleEvent.MoveLearnPending e -> List.of(e.pokemon().getName() + " wants to learn " + e.move().name() + "...");
            case BattleEvent.Evolved e -> List.of("Congratulations! Your " + e.from().getName() + " evolved into "
                    + e.to().getName() + "!");
            case BattleEvent.SwitchRequired e -> List.of();
            case BattleEvent.BattleWon e -> List.of("You defeated " + e.opponent().getName() + "!");
            case BattleEvent.BattleLost e -> List.of("You have no more Pokémon that can fight...");
        };
    }

    private List<String> damage(BattleEvent.DamageDealt e) {
        List<String> lines = new ArrayList<>();
        if (e.critical()) {
            lines.add("A critical hit!");
        }
        if (e.effectiveness() > 1) {
            lines.add("It's super effective!");
        } else if (e.effectiveness() < 1) {
            lines.add("It's not very effective...");
        }
        lines.add(capitalize(who(e.target())) + " lost " + e.damage() + " HP.");
        return lines;
    }

    private String statChange(BattleEvent.StatChanged e) {
        String subject = capitalize(who(e.pokemon())) + "'s " + e.stat().displayName();
        if (e.applied() == 0) {
            return subject + (e.requested() > 0 ? " won't go any higher!" : " won't go any lower!");
        }
        if (e.applied() > 0) {
            return subject + (e.applied() >= 2 ? " rose sharply!" : " rose!");
        }
        return subject + (e.applied() <= -2 ? " harshly fell!" : " fell!");
    }

    /** @return the name of the Pokémon, as "the opposing ..." if it belongs to the opponent */
    private String who(Pokemon pokemon) {
        return human.getTeam().contains(pokemon) ? pokemon.getName() : "the opposing " + pokemon.getName();
    }

    private static String capitalize(String text) {
        return text.isEmpty() ? text : Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }
}
