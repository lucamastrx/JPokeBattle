package it.jpokebattle.controller;

import it.jpokebattle.util.Sound;
import it.jpokebattle.util.SoundManager;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;

/** Victory screen: shows the ongoing series and prepares the next opponent. */
public class YouWinController {

    private final SceneManager scenes;

    @FXML
    private Label streakLabel;
    @FXML
    private Button continueButton;

    public YouWinController(SceneManager scenes) {
        this.scenes = scenes;
    }

    @FXML
    private void initialize() {
        if (scenes.session().isSeriesActive()) {
            int wins = scenes.session().getWinStreak();
            streakLabel.setText(wins == 1 ? "First win of the series!" : wins + " wins in a row!");
        } else {
            // last-gasp win: the whole team has fainted and the series is over
            int wins = scenes.session().getLastResult().map(entry -> entry.wins()).orElse(0);
            streakLabel.setText("Team exhausted: series over with " + wins + (wins == 1 ? " win" : " wins"));
            continueButton.setText("Back to menu");
        }
    }

    @FXML
    private void continueSeries() {
        SoundManager.getInstance().playEffect(Sound.BUTTON);
        if (scenes.session().isSeriesActive()) {
            scenes.session().nextBattle();
            scenes.show(View.BATTLE);
        } else {
            scenes.session().healTeam();
            scenes.show(View.MENU);
        }
    }
}
