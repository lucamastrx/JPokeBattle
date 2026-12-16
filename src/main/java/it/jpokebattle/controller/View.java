package it.jpokebattle.controller;

import it.jpokebattle.util.Sound;

/** The screens of the game, each with its FXML file, stylesheet (if any) and music. */
public enum View {
    MENU("fxml/Menu.fxml", "css/menu.css", Sound.MENU),
    BATTLE("fxml/Battle.fxml", null, Sound.BATTLE),
    LEADERBOARD("fxml/Leaderboard.fxml", null, Sound.LEADERBOARD),
    YOU_WIN("fxml/YouWin.fxml", null, Sound.YOU_WIN),
    GAME_OVER("fxml/GameOver.fxml", null, Sound.GAME_OVER);

    private final String fxml;
    private final String stylesheet;
    private final Sound music;

    View(String fxml, String stylesheet, Sound music) {
        this.fxml = fxml;
        this.stylesheet = stylesheet;
        this.music = music;
    }

    public String fxml() {
        return fxml;
    }

    /** @return the stylesheet, or {@code null} */
    public String stylesheet() {
        return stylesheet;
    }

    public Sound music() {
        return music;
    }
}
