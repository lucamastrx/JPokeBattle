package it.jpokebattle.model.battle;

import it.jpokebattle.model.player.Player;
import it.jpokebattle.model.pokemon.Move;
import it.jpokebattle.model.pokemon.Pokemon;
import it.jpokebattle.model.pokemon.StatEffect;

import java.util.List;
import java.util.Objects;

/** The "use a move" action of the Pokémon in battle. */
public class MoveAction implements Action {

    private final Player<?> actor;
    private final Pokemon user;
    private final Move move;

    /**
     * @param actor trainer
     * @param user  the Pokémon using the move (the one in battle when the move was chosen)
     * @param move  the move
     */
    public MoveAction(Player<?> actor, Pokemon user, Move move) {
        this.actor = Objects.requireNonNull(actor, "actor");
        this.user = Objects.requireNonNull(user, "user");
        this.move = Objects.requireNonNull(move, "move");
    }

    @Override
    public Player<?> actor() {
        return actor;
    }

    public Move move() {
        return move;
    }

    @Override
    public int priority() {
        return move.priority();
    }

    @Override
    public boolean canExecute() {
        return !user.isFainted() && actor.getActivePokemon() == user;
    }

    @Override
    public void execute(Battle battle, List<BattleEvent> events) {
        Pokemon target = battle.opponentOf(actor).getActivePokemon();
        DamageCalculator calculator = battle.getDamageCalculator();

        events.add(new BattleEvent.MoveUsed(user, move));
        if (!move.isStruggle()) {
            user.spendPp(move);
        }
        if (!calculator.rollHit(user, move, target)) {
            events.add(new BattleEvent.MoveMissed(user));
            return;
        }

        if (move.isDamaging()) {
            DamageCalculator.Result result = calculator.calculate(user, move, target);
            if (result.effectiveness() == 0) {
                events.add(new BattleEvent.NoEffect(target));
                return;
            }
            int dealt = target.takeDamage(result.damage());
            events.add(new BattleEvent.DamageDealt(target, dealt, result.effectiveness(), result.critical()));
            if (move.isStruggle()) {
                int recoil = user.takeDamage(Math.max(1, dealt / 2));
                events.add(new BattleEvent.Recoil(user, recoil));
            }
        }

        StatEffect effect = move.effect();
        if (effect != null) {
            Pokemon affected = effect.target() == StatEffect.Target.SELF ? user : target;
            if (!affected.isFainted()) {
                int applied = affected.getStages().change(effect.stat(), effect.stages());
                events.add(new BattleEvent.StatChanged(affected, effect.stat(), applied, effect.stages()));
            }
        }
    }

    @Override
    public String toString() {
        return user.getName() + " uses " + move.name();
    }
}
