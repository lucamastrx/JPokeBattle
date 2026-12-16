package it.jpokebattle.controller;

import it.jpokebattle.util.Sound;
import it.jpokebattle.util.SoundManager;
import javafx.fxml.FXML;
import javafx.scene.control.Label;

/** Defeat screen: shows the result of the series and goes back to the menu with the team healed. */
public class GameOverController {

    private final SceneManager scenes;

    @FXML
    private Label resultLabel;

    public GameOverController(SceneManager scenes) {
        this.scenes = scenes;
    }

    @FXML
    private void initialize() {
        int wins = scenes.session().getLastResult().map(entry -> entry.wins()).orElse(0);
        resultLabel.setText(wins == 1 ? "Series over with 1 win" : "Series over with " + wins + " wins");
    }

    @FXML
    private void switchToMainMenu() {
        SoundManager.getInstance().playEffect(Sound.BUTTON);
        scenes.session().healTeam();
        scenes.show(View.MENU);
    }
}
