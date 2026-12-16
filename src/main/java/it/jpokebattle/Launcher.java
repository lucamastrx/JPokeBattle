package it.jpokebattle;

/**
 * Entry point of the executable jar. It must be a class that does not extend {@code Application}:
 * otherwise, when starting a jar that also contains JavaFX, the JVM refuses to start with
 * "JavaFX runtime components are missing".
 */
public final class Launcher {

    private Launcher() {
    }

    public static void main(String[] args) {
        JPokeBattle.main(args);
    }
}
