package it.jpokebattle.util;

/** Music and sound effects of the game. */
public enum Sound {
    MENU("title-screen.mp3", true),
    BATTLE("battle.mp3", true),
    LEADERBOARD("route-30.mp3", true),
    GAME_OVER("game-over.mp3", false),
    YOU_WIN("victory.mp3", false),
    BUTTON("button.wav", false),
    HEAL("pokemon-healed.mp3", false),
    LEVEL_UP("level-up.mp3", false);

    private final String file;
    private final boolean loop;

    Sound(String file, boolean loop) {
        this.file = file;
        this.loop = loop;
    }

    /** @return the path of the audio file in the resources */
    public String path() {
        return "sounds/" + file;
    }

    /** @return {@code true} if the track loops forever */
    public boolean loops() {
        return loop;
    }
}
