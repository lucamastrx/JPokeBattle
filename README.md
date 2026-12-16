# JPokeBattle

[![Build](https://github.com/lucamastrx/JPokeBattle/actions/workflows/build.yml/badge.svg)](https://github.com/lucamastrx/JPokeBattle/actions/workflows/build.yml)
![Java 21](https://img.shields.io/badge/Java-21-orange)
![JavaFX 21](https://img.shields.io/badge/JavaFX-21-blue)

A turn-based Pokémon battle simulator with a graphical interface, written in **Java 21** and **JavaFX**.
The rules are inspired by the original games: types and effectiveness, stats with IVs and EVs,
temporary stat changes, critical hits, experience, new moves and evolutions.

The player faces a series of computer-controlled trainers and cannot heal the team between battles:
the goal is to win as many battles in a row as possible and make it onto the leaderboard.

> Started as the final project of an Object-Oriented Programming course (2024), then reorganized and
> refactored: a clean split between game logic and UI, reliable saves and automated tests.

## Screenshots

| Menu | Battle |
|------|--------|
| ![Menu](docs/menu.png) | ![Battle](docs/battle.png) |

## Features

- **Turn-based battles**: attack with one of four moves or switch Pokémon. The order depends on the
  move's priority and then on Speed; switching always goes first.
- **20 species and 55 moves** loaded from JSON files, with the full type effectiveness chart (17 types).
- **Pokémon growth**: experience, level ups, EVs, new moves (choosing which one to forget when four are
  already known) and evolutions.
- **Opponents with a strategy**: they pick the move with the highest expected damage, weaken much
  stronger foes and, after a knockout, send out the best-suited Pokémon.
- **Balanced difficulty**: opponent levels depend on the strength of their species and of your team,
  and opponents bring more Pokémon as the series goes on.
- **Automatic saving** of the team and a **leaderboard** of the 10 best results.
- Music, sound effects and animated sprites. Sound is optional: if it is not available, the game keeps
  running silently.

## Requirements

- **JDK 21** or later (for example [Eclipse Temurin](https://adoptium.net/)).
- No need to install Maven: the project includes the *Maven Wrapper* (`mvnw`), which downloads the
  right Maven version and every library, JavaFX included.

## Running

```bash
# Linux / macOS
./mvnw javafx:run

# Windows
mvnw.cmd javafx:run
```

To build an executable jar (it also contains JavaFX for the operating system it is built on):

```bash
./mvnw package
java -jar target/jpokebattle-1.0.0-all.jar
```

To run the tests:

```bash
./mvnw test
```

## How to play

1. From the menu choose **Battle!**: a series starts with your team (Charmander, Bulbasaur and Squirtle
   at level 10 in your first game).
2. In battle choose **Attack** or **Switch Pokémon**. The log at the bottom tells you what happens.
3. Every win brings a new opponent, but your team stays as it is: HP and PP are not restored.
4. The series ends when you lose (or **Forfeit**): the result goes onto the leaderboard and the team is
   healed. You can also heal it from the menu with **Heal team**.

Progress is saved in `~/.jpokebattle/` (`save.json` and `leaderboard.json`). To start from scratch,
just delete that folder.

## Architecture

The project follows the **MVC** pattern. All the game rules live in the `model` package, which does
not depend on JavaFX and can be tested without a user interface.

```
src/main/java/it/jpokebattle
├── JPokeBattle.java, Launcher.java   application entry points
├── model/                            game rules (no JavaFX dependency)
│   ├── battle/       Battle, actions (MoveAction, SwitchPokemonAction), DamageCalculator, BattleEvent
│   ├── pokemon/      Pokedex, Breed, Move, Pokemon, OwnedPokemon, stats and opponent factories
│   ├── player/       HumanPlayer, BotPlayer (opponent strategy), BotPlayerFactory
│   ├── team/         Team
│   ├── type/         Type, TypeEffectiveness
│   ├── leaderboard/  Leaderboard, LeaderboardEntry
│   └── GameSession   state of the game and of the series of battles
├── persistence/      saving to JSON files (JsonGameStorage)
├── controller/       one controller per screen + SceneManager
├── view/             BattleView (battle graphics), BattleMessages (battle log text)
└── util/             resources and sound
src/main/resources/it/jpokebattle
├── data/             breeds.json, moves.json
├── fxml/, css/       screen layouts
└── images/, sprites/, sounds/
```

```mermaid
classDiagram
    direction LR
    class GameSession {
        +startSeries() Battle
        +nextBattle() Battle
        +recordWin()
        +endSeries() LeaderboardEntry
    }
    class Battle {
        +useMove(Move) List~BattleEvent~
        +switchPokemon(OwnedPokemon) List~BattleEvent~
        +getState() State
    }
    class Action {
        <<interface>>
        +priority() int
        +execute(Battle, List~BattleEvent~)
    }
    class BattleEvent {
        <<sealed interface>>
    }
    class Player~T~
    class Pokemon {
        +getEffectiveStat(BattleStat) int
        +takeDamage(int) int
    }
    class PokemonFactory {
        <<abstract>>
        +createPokemon(double) Pokemon
    }
    class GameStorage {
        <<interface>>
    }

    GameSession --> Battle
    GameSession --> GameStorage
    GameSession --> Leaderboard
    GameSession --> BotPlayerFactory
    Battle --> HumanPlayer
    Battle --> BotPlayer
    Battle ..> Action
    Battle ..> BattleEvent : produce
    Action <|.. MoveAction
    Action <|.. SwitchPokemonAction
    MoveAction ..> DamageCalculator
    Player <|-- HumanPlayer
    Player <|-- BotPlayer
    Player --> Team
    Team --> Pokemon
    Pokemon <|-- OwnedPokemon
    Pokemon --> Breed
    Pokemon --> Move
    BotPlayerFactory --> PokemonFactory
    PokemonFactory <|-- SameAverageLevelRandomPokemonFactory
    PokemonFactory <|-- RandomPokemonFactory
    PokemonFactory <|-- HighLevelPokemonFactory
    GameStorage <|.. JsonGameStorage
```

### How a turn works

1. The controller calls `battle.useMove(move)` or `battle.switchPokemon(pokemon)`.
2. `Battle` lets the opponent choose its move, sorts the two actions (priority, then Speed) and
   executes each one with the **Command** pattern (`Action.execute`).
3. Each action produces **events** (`BattleEvent`, a *sealed interface* of records): move used, damage,
   knockout, experience, level up, evolution...
4. The controller passes the events to `BattleMessages`, which turns them into text, and to
   `BattleView`, which updates the screen. When the player has to choose something (a move to forget,
   a switch after a knockout) a dialog opens.

### Design choices

- **Logic separated from the UI**: `Battle` returns events instead of changing the interface, so the
  rules are tested with JUnit without starting JavaFX.
- **Factory Method** for the opponents' Pokémon (`PokemonFactory` and subclasses): each factory decides
  the level relative to a "fair level" computed from the strength of the species.
- **No global game state**: controllers receive the `GameSession` through the *controller factory* of
  `FXMLLoader`; the random generator and the clock are passed in from outside, so tests are
  deterministic.
- **Saves behind an interface** (`GameStorage`): the model does not know the data ends up in JSON.
  Files are written atomically and a corrupted file does not break the game.
- **Data validated at startup**: a reference to a missing move or evolution in the JSON is reported
  right away instead of causing an error in the middle of a game.

### Main rules

| Mechanic | Formula |
|---|---|
| Stats | `((base + IV) × 2 + EV / 4) × level / 100 + 5` (HP: `+ level + 10`), IV between 0 and 15 |
| Damage | `(⌊⌊⌊2·L/5 + 2⌋ · Power · A / D⌋ / 50⌋ + 2) × STAB × effectiveness × critical × random(0.85–1)` |
| Stat stages | from −6 to +6: multiplier `(2+s)/2` or `2/(2−s)` (accuracy and evasion: base 3) |
| Experience | "medium fast" curve: level `n` takes `n³` total points |
| EVs | at most 252 per stat and 510 in total |

## Tests

The `src/test` folder contains 76 JUnit 5 tests on the game rules: damage calculation, turn order,
knockouts and forced switches, experience and evolutions, opponent strategy, leaderboard and saves.
`GameSimulationTest` automatically plays dozens of complete series and checks that the rules stay
consistent. GitHub Actions runs the build and the tests on every push.

## Known limitations and possible improvements

- Status conditions (poison, paralysis, ...) are not implemented: moves that cause them in the games
  deal damage or change stats here instead.
- The player cannot catch new Pokémon: the team is always the starting one.
- The interface has no attack animations.

## Credits

Pokémon and all related names, images and music are trademarks and property of Nintendo, Game Freak and
The Pokémon Company. This is a non-commercial hobby and educational project, not affiliated with or
endorsed by the rights holders. The source code is released under the [MIT license](LICENSE).

## Author

**Luca Mastrantonio**: [github.com/lucamastrx](https://github.com/lucamastrx)
