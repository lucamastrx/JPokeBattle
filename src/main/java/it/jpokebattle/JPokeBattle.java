package it.jpokebattle;

import it.jpokebattle.controller.SceneManager;
import it.jpokebattle.controller.View;
import it.jpokebattle.model.GameSession;
import it.jpokebattle.model.pokemon.Pokedex;
import it.jpokebattle.persistence.JsonGameStorage;
import it.jpokebattle.util.Resources;
import it.jpokebattle.util.SoundManager;
import javafx.application.Application;
import javafx.stage.Stage;

import java.time.Clock;
import java.util.random.RandomGenerator;

/** The JavaFX application: creates the game session and shows the main menu. */
public class JPokeBattle extends Application {

    private GameSession session;

    @Override
    public void start(Stage stage) {
        session = new GameSession(Pokedex.getDefault(), JsonGameStorage.inUserHome(),
                RandomGenerator.getDefault(), Clock.systemDefaultZone());
        stage.setTitle("JPokeBattle");
        stage.getIcons().add(Resources.image("images/icon.png"));
        stage.setResizable(false);
        new SceneManager(stage, session).show(View.MENU);
        stage.show();
    }

    /** Closing the window during a series counts as a forfeit: the result goes to the leaderboard and the team is saved. */
    @Override
    public void stop() {
        if (session != null) {
            if (session.isSeriesActive()) {
                session.endSeries();
            } else {
                session.save();
            }
        }
        SoundManager.getInstance().shutdown();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
