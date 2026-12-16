package it.jpokebattle.model.player;

import it.jpokebattle.model.pokemon.BattleStat;
import it.jpokebattle.model.pokemon.Move;
import it.jpokebattle.model.pokemon.Pokemon;
import it.jpokebattle.model.pokemon.StatEffect;
import it.jpokebattle.model.type.TypeEffectiveness;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Computer-controlled opponent, with a simple but sensible strategy:
 * <ul>
 *   <li>it uses the move with the highest expected damage (power × accuracy × effectiveness × STAB);</li>
 *   <li>if the opponent is more than {@value #LEVEL_GAP_FOR_DEBUFF} levels higher, it first tries to
 *       lower its Attack;</li>
 *   <li>when one of its Pokémon faints, it sends out the one with the most effective move against the
 *       opposing Pokémon (on a tie, the one with the highest level).</li>
 * </ul>
 */
public class BotPlayer extends Player<Pokemon> {

    static final int LEVEL_GAP_FOR_DEBUFF = 10;
    private static final int MIN_USEFUL_ATTACK_STAGE = -2;

    public BotPlayer(String name, List<Pokemon> team) {
        super(name, team);
    }

    /**
     * Chooses the move of the Pokémon in battle.
     *
     * @param opponent the opposing Pokémon in battle
     * @return the move to use ({@link Move#STRUGGLE} if no PP are left)
     */
    public Move chooseMove(Pokemon opponent) {
        Pokemon self = getActivePokemon();
        List<Move> usable = self.getUsableMoves();
        if (usable.isEmpty()) {
            return Move.STRUGGLE;
        }
        if (opponent.getLevel() - self.getLevel() > LEVEL_GAP_FOR_DEBUFF
                && opponent.getStages().get(BattleStat.ATTACK) > MIN_USEFUL_ATTACK_STAGE) {
            Optional<Move> debuff = usable.stream()
                    .filter(BotPlayer::lowersOpponentAttack)
                    .max(Comparator.comparingDouble(move -> attackScore(self, move, opponent)));
            if (debuff.isPresent()) {
                return debuff.get();
            }
        }
        return usable.stream()
                .filter(Move::isDamaging)
                .max(Comparator.comparingDouble(move -> attackScore(self, move, opponent)))
                .orElse(usable.getFirst());
    }

    /**
     * Chooses who to send out after a knockout.
     *
     * @param opponent the opposing Pokémon in battle
     * @return the chosen Pokémon, or {@code null} if none can battle
     */
    public Pokemon chooseReplacement(Pokemon opponent) {
        return getTeam().getAvailablePokemon().stream()
                .max(Comparator.comparingDouble((Pokemon p) -> bestAttackScore(p, opponent))
                        .thenComparingInt(Pokemon::getLevel))
                .orElse(null);
    }

    /**
     * "Relative" expected damage of a move: power × accuracy × effectiveness × STAB.
     *
     * @param user     who uses the move
     * @param move     the move
     * @param opponent who receives it
     * @return the score (0 for status moves)
     */
    static double attackScore(Pokemon user, Move move, Pokemon opponent) {
        if (!move.isDamaging()) {
            return 0;
        }
        double stab = user.getTypes().contains(move.type()) ? 1.5 : 1.0;
        return move.power() * (move.accuracy() / 100.0) * stab
                * TypeEffectiveness.of(move.type(), opponent.getTypes());
    }

    private static double bestAttackScore(Pokemon user, Pokemon opponent) {
        return user.getUsableMoves().stream().mapToDouble(m -> attackScore(user, m, opponent)).max().orElse(0);
    }

    private static boolean lowersOpponentAttack(Move move) {
        StatEffect effect = move.effect();
        return effect != null && effect.target() == StatEffect.Target.OPPONENT
                && effect.stat() == BattleStat.ATTACK && effect.stages() < 0;
    }
}
