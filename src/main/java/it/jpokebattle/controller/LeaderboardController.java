package it.jpokebattle.controller;

import it.jpokebattle.model.leaderboard.LeaderboardEntry;
import it.jpokebattle.util.Sound;
import it.jpokebattle.util.SoundManager;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.time.format.DateTimeFormatter;

/** Shows the ten best saved results. */
public class LeaderboardController {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final SceneManager scenes;

    @FXML
    private TableView<LeaderboardEntry> tableView;
    @FXML
    private TableColumn<LeaderboardEntry, Void> rankColumn;
    @FXML
    private TableColumn<LeaderboardEntry, String> dateColumn;
    @FXML
    private TableColumn<LeaderboardEntry, Integer> winsColumn;
    @FXML
    private TableColumn<LeaderboardEntry, String> teamColumn;

    public LeaderboardController(SceneManager scenes) {
        this.scenes = scenes;
    }

    @FXML
    private void initialize() {
        rankColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : String.valueOf(getIndex() + 1));
            }
        });
        dateColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().date().format(DATE_FORMAT)));
        winsColumn.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().wins()));
        teamColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(String.join(", ", cell.getValue().team())));
        tableView.setPlaceholder(new Label("No results yet: play a series of battles!"));
        tableView.setItems(FXCollections.observableArrayList(scenes.session().getLeaderboard().getEntries()));
    }

    @FXML
    private void backToMenu() {
        SoundManager.getInstance().playEffect(Sound.BUTTON);
        scenes.show(View.MENU);
    }
}
