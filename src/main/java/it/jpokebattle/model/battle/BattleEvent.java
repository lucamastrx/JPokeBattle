package it.jpokebattle.model.battle;

import it.jpokebattle.model.player.BotPlayer;
import it.jpokebattle.model.player.Player;
import it.jpokebattle.model.pokemon.BattleStat;
import it.jpokebattle.model.pokemon.Breed;
import it.jpokebattle.model.pokemon.Move;
import it.jpokebattle.model.pokemon.OwnedPokemon;
import it.jpokebattle.model.pokemon.Pokemon;

/**
 * Something that happened during a turn. The {@link Battle} returns the ordered list of events and the
 * user interface turns them into messages and screen updates, without having to know the battle rules.
 */
public sealed interface BattleEvent {

    /** The opponent challenges the player. */
    record BattleStarted(BotPlayer opponent, Pokemon firstPokemon) implements BattleEvent { }

    /** A Pokémon uses a move. */
    record MoveUsed(Pokemon user, Move move) implements BattleEvent { }

    /** The move missed. */
    record MoveMissed(Pokemon user) implements BattleEvent { }

    /** The move has no effect on the target's type. */
    record NoEffect(Pokemon target) implements BattleEvent { }

    /** The target lost HP. */
    record DamageDealt(Pokemon target, int damage, double effectiveness, boolean critical) implements BattleEvent { }

    /** The user of Struggle took recoil damage. */
    record Recoil(Pokemon user, int damage) implements BattleEvent { }

    /**
     * A stat changed.
     *
     * @param applied   stages actually applied (0 if the stat was already at its limit)
     * @param requested stages requested by the move
     */
    record StatChanged(Pokemon pokemon, BattleStat stat, int applied, int requested) implements BattleEvent { }

    /** A Pokémon fainted. */
    record Fainted(Pokemon pokemon) implements BattleEvent { }

    /** A trainer sent out another Pokémon. */
    record PokemonSwitched(Player<?> player, Pokemon pokemon) implements BattleEvent { }

    /** One of the player's Pokémon gained experience. */
    record ExperienceGained(OwnedPokemon pokemon, int amount) implements BattleEvent { }

    /** One of the player's Pokémon grew a level. */
    record LevelUp(OwnedPokemon pokemon, int level) implements BattleEvent { }

    /** One of the player's Pokémon learned a move (it had a free slot). */
    record MoveLearned(OwnedPokemon pokemon, Move move) implements BattleEvent { }

    /** One of the player's Pokémon can learn a move but already knows four: the player must choose. */
    record MoveLearnPending(OwnedPokemon pokemon, Move move) implements BattleEvent { }

    /** One of the player's Pokémon evolved. */
    record Evolved(OwnedPokemon pokemon, Breed from, Breed to) implements BattleEvent { }

    /** The player's Pokémon fainted: a replacement must be chosen before going on. */
    record SwitchRequired() implements BattleEvent { }

    /** The player won the battle. */
    record BattleWon(BotPlayer opponent) implements BattleEvent { }

    /** The player lost the battle. */
    record BattleLost() implements BattleEvent { }
}
