package it.jpokebattle.model.battle;

import it.jpokebattle.model.player.Player;
import it.jpokebattle.model.pokemon.Pokemon;

import java.util.List;
import java.util.Objects;

/**
 * The "switch Pokémon" action. It always goes before moves; the Pokémon that is called back loses the
 * stat changes it gathered in battle.
 *
 * @param <T> type of Pokémon in the team
 */
public class SwitchPokemonAction<T extends Pokemon> implements Action {

    /** Priority of a switch: higher than that of any move. */
    public static final int PRIORITY = 6;

    private final Player<T> actor;
    private final T substitute;

    /**
     * @param actor      trainer
     * @param substitute the Pokémon to send out
     * @throws IllegalArgumentException if the Pokémon cannot be sent out
     */
    public SwitchPokemonAction(Player<T> actor, T substitute) {
        this.actor = Objects.requireNonNull(actor, "actor");
        this.substitute = Objects.requireNonNull(substitute, "substitute");
        if (!actor.getTeam().contains(substitute)) {
            throw new IllegalArgumentException(substitute.getName() + " is not part of the team");
        }
        if (substitute.isFainted()) {
            throw new IllegalArgumentException(substitute.getName() + " has fainted");
        }
        if (actor.getActivePokemon() == substitute) {
            throw new IllegalArgumentException(substitute.getName() + " is already in battle");
        }
    }

    @Override
    public Player<?> actor() {
        return actor;
    }

    @Override
    public int priority() {
        return PRIORITY;
    }

    @Override
    public boolean canExecute() {
        return !substitute.isFainted();
    }

    @Override
    public void execute(Battle battle, List<BattleEvent> events) {
        actor.getActivePokemon().getStages().reset();
        actor.getTeam().setActivePokemon(substitute);
        events.add(new BattleEvent.PokemonSwitched(actor, substitute));
    }
}
