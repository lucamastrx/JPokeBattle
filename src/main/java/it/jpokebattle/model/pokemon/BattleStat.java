package it.jpokebattle.model.pokemon;

/**
 * Stats that can be raised or lowered temporarily during a battle, by stages from -6 to +6.
 * The changes are reset when the Pokémon is switched out or healed.
 */
public enum BattleStat {
    ATTACK("Attack", Stat.ATTACK),
    DEFENSE("Defense", Stat.DEFENSE),
    SP_ATTACK("Sp. Attack", Stat.SP_ATTACK),
    SP_DEFENSE("Sp. Defense", Stat.SP_DEFENSE),
    SPEED("Speed", Stat.SPEED),
    ACCURACY("accuracy", null),
    EVASION("evasiveness", null);

    private final String displayName;
    private final Stat stat;

    BattleStat(String displayName, Stat stat) {
        this.displayName = displayName;
        this.stat = stat;
    }

    /** @return the name of the stat shown to the player */
    public String displayName() {
        return displayName;
    }

    /** @return the matching permanent stat, or {@code null} for accuracy and evasion */
    public Stat stat() {
        return stat;
    }
}
