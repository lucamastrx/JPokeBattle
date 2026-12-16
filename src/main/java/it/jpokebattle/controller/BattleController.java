package it.jpokebattle.controller;

import it.jpokebattle.model.GameSession;
import it.jpokebattle.model.battle.Battle;
import it.jpokebattle.model.battle.BattleEvent;
import it.jpokebattle.model.pokemon.Move;
import it.jpokebattle.model.pokemon.OwnedPokemon;
import it.jpokebattle.util.Sound;
import it.jpokebattle.util.SoundManager;
import it.jpokebattle.view.BattleMessages;
import it.jpokebattle.view.BattleView;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TextArea;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Controller of the battle screen: turns the player's clicks into calls to {@link Battle}, passes the
 * resulting events to {@link BattleView}/{@link BattleMessages} and handles the choices the player has
 * to make (move to forget, forced switch, end of the battle).
 */
public class BattleController {

    private final SceneManager scenes;
    private final GameSession session;
    private final SoundManager sound = SoundManager.getInstance();

    private Battle battle;
    private BattleView view;
    private BattleMessages messages;

    @FXML
    private ImageView yourImage;
    @FXML
    private ImageView botImage;
    @FXML
    private Label myPokemonName;
    @FXML
    private Label botPokemonName;
    @FXML
    private Label myPokemonLevel;
    @FXML
    private Label botPokemonLevel;
    @FXML
    private Label myPokemonHP;
    @FXML
    private Label botPokemonHP;
    @FXML
    private ProgressBar yourPokemonBar;
    @FXML
    private ProgressBar botPokemonBar;
    @FXML
    private Label streakLabel;
    @FXML
    private TextArea battleLog;
    @FXML
    private VBox dialogBox;
    @FXML
    private Button attackButton;
    @FXML
    private Button changePokemonButton;
    @FXML
    private Button forfeitButton;

    public BattleController(SceneManager scenes) {
        this.scenes = scenes;
        this.session = scenes.session();
    }

    @FXML
    private void initialize() {
        battle = session.getCurrentBattle();
        if (battle == null) {
            throw new IllegalStateException("The battle screen requires a battle in progress");
        }
        messages = new BattleMessages(battle.getHuman());
        view = new BattleView(new BattleView.Nodes(yourImage, botImage, myPokemonName, botPokemonName,
                myPokemonLevel, botPokemonLevel, myPokemonHP, botPokemonHP, yourPokemonBar, botPokemonBar,
                streakLabel, battleLog, dialogBox, List.of(attackButton, changePokemonButton, forfeitButton)));
        view.refresh(battle, session.getWinStreak());
        view.log(messages.describe(battle.start()));
    }

    // ---------------------------------------------------------------- player actions

    @FXML
    private void showMoveSelectionPopup() {
        sound.playEffect(Sound.BUTTON);
        OwnedPokemon active = battle.getHuman().getActivePokemon();
        List<Button> buttons = new ArrayList<>();
        for (Move move : active.getMoves()) {
            int pp = active.getPp(move);
            Button button = new Button(move.name() + "\n" + move.type() + "  ·  PP " + pp + "/" + move.pp());
            button.setDisable(pp == 0);
            button.setOnAction(e -> playTurn(() -> battle.useMove(move)));
            buttons.add(button);
        }
        if (active.getUsableMoves().isEmpty()) {
            Button struggle = new Button("Struggle\n(no PP left)");
            struggle.setOnAction(e -> playTurn(() -> battle.useMove(Move.STRUGGLE)));
            buttons.add(struggle);
        }
        view.showDialog("What will " + active.getName() + " do?", BattleView.buttonGrid(buttons), () -> { });
    }

    @FXML
    private void showChangePokemonPopup() {
        sound.playEffect(Sound.BUTTON);
        showSwitchDialog(false);
    }

    @FXML
    private void forfeit() {
        sound.playEffect(Sound.BUTTON);
        Button confirm = new Button("Yes, forfeit");
        confirm.setOnAction(e -> {
            view.hideDialog();
            session.endSeries();
            scenes.show(View.MENU);
        });
        int wins = session.getWinStreak();
        view.showDialog("Do you want to forfeit? The series ends here and its result (" + wins
                + (wins == 1 ? " win" : " wins") + ") is saved to the leaderboard.",
                BattleView.buttonGrid(List.of(confirm)), () -> { });
    }

    /**
     * @param forced {@code true} after a knockout: the choice is mandatory and does not cost the turn
     */
    private void showSwitchDialog(boolean forced) {
        OwnedPokemon active = battle.getHuman().getActivePokemon();
        List<Button> buttons = new ArrayList<>();
        for (OwnedPokemon pokemon : battle.getHuman().getTeam().getPokemonList()) {
            String status = pokemon.isFainted() ? "fainted" : "HP " + pokemon.getCurrentHp() + "/" + pokemon.getMaxHp();
            Button button = new Button(pokemon.getName() + "  Lv. " + pokemon.getLevel() + "\n" + status);
            button.setDisable(pokemon.isFainted() || pokemon == active);
            button.setOnAction(e -> playTurn(() -> battle.switchPokemon(pokemon)));
            buttons.add(button);
        }
        String message = forced
                ? active.getName() + " fainted! Who will you send out?"
                : "Who do you want to send out?";
        view.showDialog(message, BattleView.buttonGrid(buttons), forced ? null : () -> { });
    }

    // ---------------------------------------------------------------- playing a turn

    private void playTurn(Supplier<List<BattleEvent>> turn) {
        view.hideDialog();
        List<BattleEvent> events = turn.get();
        view.refresh(battle, session.getWinStreak());
        view.log(messages.describe(events));
        if (events.stream().anyMatch(BattleEvent.LevelUp.class::isInstance)) {
            sound.playEffect(Sound.LEVEL_UP);
        }
        List<BattleEvent.MoveLearnPending> pending = events.stream()
                .filter(BattleEvent.MoveLearnPending.class::isInstance)
                .map(BattleEvent.MoveLearnPending.class::cast)
                .toList();
        // Progress is recorded right away, before any dialog.
        switch (battle.getState()) {
            case WON -> session.recordWin();
            case LOST -> session.endSeries();
            default -> { }
        }
        askMovesToForget(pending, this::afterTurn);
    }

    /** Decides what happens after the turn, based on the state of the battle. */
    private void afterTurn() {
        switch (battle.getState()) {
            case IN_PROGRESS -> view.hideDialog();
            case SWITCH_REQUIRED -> showSwitchDialog(true);
            case WON -> endOfBattleDialog("You won the battle!", View.YOU_WIN);
            case LOST -> endOfBattleDialog("You lost the battle...", View.GAME_OVER);
        }
    }

    private void endOfBattleDialog(String message, View next) {
        Button proceed = new Button("Continue");
        proceed.setOnAction(e -> scenes.show(next));
        view.showDialog(message, BattleView.buttonGrid(List.of(proceed)), null);
    }

    /**
     * Asks, one at a time, which move to forget for every new move that does not fit.
     *
     * @param pending pending moves
     * @param then    what to do at the end
     */
    private void askMovesToForget(List<BattleEvent.MoveLearnPending> pending, Runnable then) {
        if (pending.isEmpty()) {
            then.run();
            return;
        }
        BattleEvent.MoveLearnPending first = pending.getFirst();
        List<BattleEvent.MoveLearnPending> rest = pending.subList(1, pending.size());
        OwnedPokemon pokemon = first.pokemon();
        Move newMove = first.move();

        List<Button> buttons = new ArrayList<>();
        for (Move old : pokemon.getMoves()) {
            Button button = new Button("Forget " + old.name());
            button.setOnAction(e -> {
                pokemon.replaceMove(old, newMove);
                view.log(List.of("1, 2 and... Poof! " + pokemon.getName() + " forgot " + old.name()
                        + " and learned " + newMove.name() + "!"));
                askMovesToForget(rest, then);
            });
            buttons.add(button);
        }
        Button skip = new Button("Don't learn " + newMove.name());
        skip.setOnAction(e -> {
            view.log(List.of(pokemon.getName() + " did not learn " + newMove.name() + "."));
            askMovesToForget(rest, then);
        });
        buttons.add(skip);

        String power = newMove.isDamaging() ? "power " + newMove.power() : "status move";
        view.showDialog(pokemon.getName() + " wants to learn " + newMove.name() + " (" + newMove.type() + ", "
                        + power + ", PP " + newMove.pp() + "), but it already knows 4 moves. Which one should it forget?",
                BattleView.buttonGrid(buttons), null);
    }
}
