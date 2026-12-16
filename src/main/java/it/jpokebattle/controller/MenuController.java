package it.jpokebattle.controller;

import it.jpokebattle.model.GameSession;
import it.jpokebattle.util.Resources;
import it.jpokebattle.util.Sound;
import it.jpokebattle.util.SoundManager;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.image.ImageView;

/** Main menu: battle, team healing, leaderboard, sound and quit. */
public class MenuController {

    private final SceneManager scenes;
    private final GameSession session;
    private final SoundManager sound = SoundManager.getInstance();

    @FXML
    private ImageView volumeImg;

    public MenuController(SceneManager scenes) {
        this.scenes = scenes;
        this.session = scenes.session();
    }

    @FXML
    private void initialize() {
        updateVolumeIcon();
    }

    @FXML
    private void switchToBattle() {
        sound.playEffect(Sound.BUTTON);
        session.startSeries();
        scenes.show(View.BATTLE);
    }

    @FXML
    private void switchToLeaderboard() {
        sound.playEffect(Sound.BUTTON);
        scenes.show(View.LEADERBOARD);
    }

    @FXML
    private void cureTeam() {
        session.healTeam();
        sound.playHealJingle();
    }

    @FXML
    private void quit() {
        sound.playEffect(Sound.BUTTON);
        Platform.exit();
    }

    @FXML
    private void switchVolume() {
        sound.toggleMute();
        sound.playEffect(Sound.BUTTON);
        updateVolumeIcon();
    }

    private void updateVolumeIcon() {
        volumeImg.setImage(Resources.image(sound.isMuted() ? "images/volume-off.png" : "images/volume-on.png"));
    }
}
