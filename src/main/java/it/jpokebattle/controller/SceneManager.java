package it.jpokebattle.controller;

import it.jpokebattle.model.GameSession;
import it.jpokebattle.util.Resources;
import it.jpokebattle.util.SoundManager;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.InvocationTargetException;
import java.util.Objects;

/**
 * Switches between screens. Controllers are created through a JavaFX "controller factory": each controller
 * receives this object in its constructor and gets the {@link GameSession} from it. This way no controller
 * needs static variables or singletons to share state.
 */
public class SceneManager {

    private final Stage stage;
    private final GameSession session;

    public SceneManager(Stage stage, GameSession session) {
        this.stage = Objects.requireNonNull(stage, "stage");
        this.session = Objects.requireNonNull(session, "session");
    }

    public GameSession session() {
        return session;
    }

    /**
     * Shows a screen and starts its music.
     *
     * @param view the screen
     */
    public void show(View view) {
        FXMLLoader loader = new FXMLLoader(Resources.url(view.fxml()));
        loader.setControllerFactory(this::createController);
        Parent root;
        try {
            root = loader.load();
        } catch (IOException e) {
            throw new UncheckedIOException("Unable to load " + view.fxml(), e);
        }
        Scene scene = new Scene(root);
        if (view.stylesheet() != null) {
            scene.getStylesheets().add(Resources.url(view.stylesheet()).toExternalForm());
        }
        stage.setScene(scene);
        SoundManager.getInstance().playMusic(view.music());
    }

    private Object createController(Class<?> type) {
        try {
            return type.getConstructor(SceneManager.class).newInstance(this);
        } catch (NoSuchMethodException | InstantiationException | IllegalAccessException | InvocationTargetException e) {
            throw new IllegalStateException("Unable to create the controller " + type.getName(), e);
        }
    }
}
