package it.jpokebattle.view;

import it.jpokebattle.model.battle.Battle;
import it.jpokebattle.model.pokemon.Pokemon;
import it.jpokebattle.util.Resources;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TextArea;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import java.util.List;

/**
 * The "visual" part of the battle screen: updates sprites, HP bars and labels, writes to the battle log
 * and shows the dialogs (move choice, Pokémon switch, ...).
 * <p>
 * Dialogs are a panel inside the scene, not separate windows: they always follow the main window and,
 * while they are open, the battle buttons are disabled (no double turns).
 */
public final class BattleView {

    /** Nodes of the screen defined in {@code Battle.fxml}. */
    public record Nodes(ImageView playerSprite, ImageView enemySprite,
                        Label playerName, Label enemyName,
                        Label playerLevel, Label enemyLevel,
                        Label playerHp, Label enemyHp,
                        ProgressBar playerHpBar, ProgressBar enemyHpBar,
                        Label streakLabel, TextArea log, VBox dialogBox, List<Button> actionButtons) {
    }

    private static final int LOG_MAX_LENGTH = 5_000;

    private final Nodes nodes;

    public BattleView(Nodes nodes) {
        this.nodes = nodes;
        hideDialog();
    }

    /**
     * Updates sprites, names, levels and HP of the two Pokémon in battle.
     *
     * @param battle    the battle
     * @param winStreak wins in a row in the series
     */
    public void refresh(Battle battle, int winStreak) {
        Pokemon player = battle.getHuman().getActivePokemon();
        Pokemon enemy = battle.getBot().getActivePokemon();
        nodes.playerSprite().setImage(Resources.sprite(player.getBreed()));
        nodes.playerSprite().setScaleX(-1); // the player's sprite faces right
        nodes.enemySprite().setImage(Resources.sprite(enemy.getBreed()));
        nodes.playerName().setText(player.getName());
        nodes.enemyName().setText(enemy.getName());
        nodes.playerLevel().setText("Lv. " + player.getLevel());
        nodes.enemyLevel().setText("Lv. " + enemy.getLevel());
        updateHp(player, nodes.playerHp(), nodes.playerHpBar());
        updateHp(enemy, nodes.enemyHp(), nodes.enemyHpBar());
        nodes.streakLabel().setText("Wins: " + winStreak);
    }

    private static void updateHp(Pokemon pokemon, Label label, ProgressBar bar) {
        double ratio = (double) pokemon.getCurrentHp() / pokemon.getMaxHp();
        String color = ratio > 0.6 ? "green" : ratio > 0.25 ? "orange" : "red";
        bar.setProgress(ratio);
        bar.setStyle(bar.getStyle().replaceAll("-fx-accent: [^;]+;", "") + "-fx-accent: " + color + ";");
        label.setText("HP: " + pokemon.getCurrentHp() + "/" + pokemon.getMaxHp());
    }

    /**
     * Adds lines to the battle log and scrolls it to the bottom.
     *
     * @param lines lines to add
     */
    public void log(List<String> lines) {
        if (lines.isEmpty()) {
            return;
        }
        TextArea log = nodes.log();
        String text = log.getText().isEmpty() ? String.join("\n", lines) : log.getText() + "\n" + String.join("\n", lines);
        if (text.length() > LOG_MAX_LENGTH) {
            text = text.substring(text.indexOf('\n', text.length() - LOG_MAX_LENGTH) + 1);
        }
        log.setText(text);
        log.positionCaret(text.length());
        log.setScrollTop(Double.MAX_VALUE);
    }

    /**
     * Shows a dialog and disables the battle buttons.
     *
     * @param message text at the top
     * @param content content (e.g. a grid of buttons), may be {@code null}
     * @param onCancel action of the "Cancel" button, or {@code null} if the choice is mandatory
     */
    public void showDialog(String message, Node content, Runnable onCancel) {
        VBox box = nodes.dialogBox();
        box.getChildren().clear();
        Label label = new Label(message);
        label.setWrapText(true);
        label.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
        box.getChildren().add(label);
        if (content != null) {
            box.getChildren().add(content);
        }
        if (onCancel != null) {
            Button cancel = new Button("Cancel");
            cancel.setOnAction(e -> {
                hideDialog();
                onCancel.run();
            });
            box.getChildren().add(cancel);
        }
        box.setVisible(true);
        nodes.actionButtons().forEach(button -> button.setDisable(true));
    }

    /** Closes the dialog and enables the battle buttons again. */
    public void hideDialog() {
        nodes.dialogBox().setVisible(false);
        nodes.dialogBox().getChildren().clear();
        nodes.actionButtons().forEach(button -> button.setDisable(false));
    }

    /**
     * Creates a grid of large buttons, two per row.
     *
     * @param buttons the buttons
     * @return the grid
     */
    public static GridPane buttonGrid(List<Button> buttons) {
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(5));
        grid.setAlignment(Pos.CENTER);
        for (int i = 0; i < buttons.size(); i++) {
            Button button = buttons.get(i);
            button.setPrefSize(220, 56);
            button.setWrapText(true);
            grid.add(button, i % 2, i / 2);
        }
        return grid;
    }
}
