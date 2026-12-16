package it.jpokebattle.model.pokemon;

/**
 * Permanent stats of a Pokémon, computed from base stats, IVs, EVs and level.
 */
public enum Stat {
    HP("HP"),
    ATTACK("Attack"),
    DEFENSE("Defense"),
    SP_ATTACK("Sp. Attack"),
    SP_DEFENSE("Sp. Defense"),
    SPEED("Speed");

    private final String displayName;

    Stat(String displayName) {
        this.displayName = displayName;
    }

    /** @return the name of the stat shown to the player */
    public String displayName() {
        return displayName;
    }
}
