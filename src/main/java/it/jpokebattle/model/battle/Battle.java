package it.jpokebattle.model.battle;

import it.jpokebattle.model.player.BotPlayer;
import it.jpokebattle.model.player.HumanPlayer;
import it.jpokebattle.model.player.Player;
import it.jpokebattle.model.pokemon.BattleStat;
import it.jpokebattle.model.pokemon.Breed;
import it.jpokebattle.model.pokemon.Move;
import it.jpokebattle.model.pokemon.OwnedPokemon;
import it.jpokebattle.model.pokemon.Pokemon;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.random.RandomGenerator;

/**
 * A battle between the player and a computer-controlled opponent.
 * <p>
 * Every turn the player chooses an action ({@link #useMove} or {@link #switchPokemon}), the opponent
 * chooses its own, and the two actions are executed in order of priority and then Speed. The result is
 * the list of {@link BattleEvent}s that happened, which the user interface only has to show.
 * All the battle logic lives here and can be tested without a user interface.
 */
public class Battle {

    /** State of the battle. */
    public enum State {
        /** The player can choose the next action. */
        IN_PROGRESS,
        /** The player's Pokémon fainted: the replacement must be chosen with {@link #switchPokemon}. */
        SWITCH_REQUIRED,
        /** The player won. */
        WON,
        /** The player lost. */
        LOST
    }

    private final HumanPlayer human;
    private final BotPlayer bot;
    private final RandomGenerator random;
    private final DamageCalculator damageCalculator;
    private State state = State.IN_PROGRESS;

    /**
     * Prepares the battle: resets the stat changes left over from the previous battle and, if the
     * player's Pokémon in battle has fainted, sends out the first one available.
     *
     * @param human  the player
     * @param bot    the opponent
     * @param random random generator (accuracy, damage, Speed ties)
     * @throws IllegalArgumentException if either side has no Pokémon able to battle
     */
    public Battle(HumanPlayer human, BotPlayer bot, RandomGenerator random) {
        this.human = Objects.requireNonNull(human, "human");
        this.bot = Objects.requireNonNull(bot, "bot");
        this.random = Objects.requireNonNull(random, "random");
        this.damageCalculator = new DamageCalculator(random);
        if (human.getTeam().allFainted() || bot.getTeam().allFainted()) {
            throw new IllegalArgumentException("Both trainers must have Pokémon able to battle");
        }
        human.getTeam().getPokemonList().forEach(p -> p.getStages().reset());
        if (human.getActivePokemon().isFainted()) {
            human.getTeam().setActivePokemon(human.getTeam().getFirstAvailable().orElseThrow());
        }
    }

    /** @return the opening events of the battle (the opponent introduces itself) */
    public List<BattleEvent> start() {
        return List.of(new BattleEvent.BattleStarted(bot, bot.getActivePokemon()));
    }

    /**
     * A turn in which the player's Pokémon uses a move.
     *
     * @param move a known move with PP left, or {@link Move#STRUGGLE} if all PP are used up
     * @return the events of the turn
     * @throws IllegalStateException    if this is not the moment to choose a move
     * @throws IllegalArgumentException if the move cannot be used
     */
    public List<BattleEvent> useMove(Move move) {
        requireState(State.IN_PROGRESS);
        OwnedPokemon active = human.getActivePokemon();
        boolean usable = move.isStruggle()
                ? active.getUsableMoves().isEmpty()
                : active.getPp(move) > 0;
        if (!usable) {
            throw new IllegalArgumentException(active.getName() + " cannot use " + move.name());
        }
        return playTurn(new MoveAction(human, active, move));
    }

    /**
     * Sends out another Pokémon. If the state is {@link State#SWITCH_REQUIRED} this is the forced switch
     * after a knockout and the opponent does not attack; otherwise it is a regular turn in which the
     * opponent attacks the Pokémon that just came in.
     *
     * @param pokemon team member that has not fainted and is not already in battle
     * @return the produced events
     */
    public List<BattleEvent> switchPokemon(OwnedPokemon pokemon) {
        SwitchPokemonAction<OwnedPokemon> action = new SwitchPokemonAction<>(human, pokemon);
        if (state == State.SWITCH_REQUIRED) {
            List<BattleEvent> events = new ArrayList<>();
            action.execute(this, events);
            state = State.IN_PROGRESS;
            return events;
        }
        requireState(State.IN_PROGRESS);
        return playTurn(action);
    }

    private List<BattleEvent> playTurn(Action humanAction) {
        Pokemon botActive = bot.getActivePokemon();
        Action botAction = new MoveAction(bot, botActive, bot.chooseMove(human.getActivePokemon()));

        List<BattleEvent> events = new ArrayList<>();
        List<Action> order = actsFirst(humanAction, botAction)
                ? List.of(humanAction, botAction)
                : List.of(botAction, humanAction);
        for (Action action : order) {
            if (state != State.IN_PROGRESS) {
                break;
            }
            if (action.canExecute()) {
                action.execute(this, events);
                resolveFaints(events);
            }
        }
        return events;
    }

    /** @return {@code true} if {@code a} acts before {@code b}: priority first, then Speed, then chance */
    boolean actsFirst(Action a, Action b) {
        if (a.priority() != b.priority()) {
            return a.priority() > b.priority();
        }
        int speedA = a.actor().getActivePokemon().getEffectiveStat(BattleStat.SPEED);
        int speedB = b.actor().getActivePokemon().getEffectiveStat(BattleStat.SPEED);
        if (speedA != speedB) {
            return speedA > speedB;
        }
        return random.nextBoolean();
    }

    /** Handles knockouts after each action: experience, replacements and end of the battle. */
    private void resolveFaints(List<BattleEvent> events) {
        Pokemon botActive = bot.getActivePokemon();
        OwnedPokemon humanActive = human.getActivePokemon();

        if (botActive.isFainted()) {
            events.add(new BattleEvent.Fainted(botActive));
            if (!humanActive.isFainted()) {
                awardExperience(humanActive, botActive, events);
            }
            if (bot.getTeam().allFainted()) {
                state = State.WON;
                events.add(new BattleEvent.BattleWon(bot));
                return;
            }
            Pokemon next = bot.chooseReplacement(humanActive);
            bot.getTeam().setActivePokemon(next);
            events.add(new BattleEvent.PokemonSwitched(bot, next));
        }

        if (humanActive.isFainted()) {
            events.add(new BattleEvent.Fainted(humanActive));
            if (human.getTeam().allFainted()) {
                state = State.LOST;
                events.add(new BattleEvent.BattleLost());
            } else {
                state = State.SWITCH_REQUIRED;
                events.add(new BattleEvent.SwitchRequired());
            }
        }
    }

    /**
     * Gives experience and EVs to the player's Pokémon that won the clash and handles, one level at a
     * time, new moves and evolutions.
     */
    private void awardExperience(OwnedPokemon winner, Pokemon defeated, List<BattleEvent> events) {
        if (winner.getLevel() < Pokemon.MAX_LEVEL) {
            int amount = defeated.getExperienceYield();
            winner.gainExperience(amount);
            events.add(new BattleEvent.ExperienceGained(winner, amount));
        }
        winner.gainEvs(defeated.getBreed().getEvYield());
        while (winner.canLevelUp()) {
            winner.levelUp();
            events.add(new BattleEvent.LevelUp(winner, winner.getLevel()));
            winner.getMoveToLearn().ifPresent(move -> events.add(winner.learnMove(move)
                    ? new BattleEvent.MoveLearned(winner, move)
                    : new BattleEvent.MoveLearnPending(winner, move)));
            while (winner.canEvolve()) {
                Breed from = winner.evolve();
                events.add(new BattleEvent.Evolved(winner, from, winner.getBreed()));
            }
        }
    }

    private void requireState(State expected) {
        if (state != expected) {
            throw new IllegalStateException("Invalid action: the battle is in state " + state);
        }
    }

    /**
     * @param player one of the two trainers
     * @return the other trainer
     */
    public Player<?> opponentOf(Player<?> player) {
        if (player == human) {
            return bot;
        }
        if (player == bot) {
            return human;
        }
        throw new IllegalArgumentException("Trainer not part of this battle");
    }

    public HumanPlayer getHuman() {
        return human;
    }

    public BotPlayer getBot() {
        return bot;
    }

    public State getState() {
        return state;
    }

    public boolean isOver() {
        return state == State.WON || state == State.LOST;
    }

    DamageCalculator getDamageCalculator() {
        return damageCalculator;
    }
}
