package it.jpokebattle.model.pokemon;

/** Category of a move: decides which stats are used to compute the damage. */
public enum MoveCategory {
    /** Uses Attack and Defense. */
    PHYSICAL,
    /** Uses Sp. Attack and Sp. Defense. */
    SPECIAL,
    /** Deals no damage: only changes stats. */
    STATUS
}
