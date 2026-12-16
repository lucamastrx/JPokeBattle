package it.jpokebattle.model.battle;

import it.jpokebattle.model.player.Player;

import java.util.List;

/**
 * An action chosen by a trainer for the turn (Command pattern). The {@link Battle} collects the actions
 * of both trainers, sorts them by priority and Speed, and then executes them.
 */
public interface Action {

    /** @return the trainer performing the action */
    Player<?> actor();

    /** @return the priority: actions with a higher priority are executed first */
    int priority();

    /**
     * @return {@code false} if the action no longer makes sense
     *         (e.g. the Pokémon that was going to attack fainted before its turn)
     */
    boolean canExecute();

    /**
     * Executes the action.
     *
     * @param battle the ongoing battle
     * @param events list the produced events are added to
     */
    void execute(Battle battle, List<BattleEvent> events);
}
