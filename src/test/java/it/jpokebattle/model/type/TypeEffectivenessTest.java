package it.jpokebattle.model.type;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TypeEffectivenessTest {

    @Test
    void superEffectiveAndResisted() {
        assertEquals(2.0, TypeEffectiveness.of(Type.WATER, Type.FIRE));
        assertEquals(0.5, TypeEffectiveness.of(Type.FIRE, Type.WATER));
        assertEquals(1.0, TypeEffectiveness.of(Type.NORMAL, Type.FIRE));
    }

    @Test
    void immunities() {
        assertEquals(0.0, TypeEffectiveness.of(Type.GROUND, Type.FLYING));
        assertEquals(0.0, TypeEffectiveness.of(Type.ELECTRIC, Type.GROUND));
        assertEquals(0.0, TypeEffectiveness.of(Type.NORMAL, Type.GHOST));
    }

    @Test
    void dualTypesMultiply() {
        assertEquals(4.0, TypeEffectiveness.of(Type.ICE, List.of(Type.DRAGON, Type.GROUND)));
        assertEquals(0.0, TypeEffectiveness.of(Type.GROUND, List.of(Type.FIRE, Type.FLYING)));
        assertEquals(1.0, TypeEffectiveness.of(Type.GRASS, List.of(Type.WATER, Type.FLYING)));
    }
}
