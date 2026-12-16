package it.jpokebattle.model.pokemon;

import it.jpokebattle.model.type.Type;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static it.jpokebattle.testutil.TestData.POKEDEX;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PokedexTest {

    @Test
    void loadsAllBreedsAndMoves() {
        assertEquals(20, POKEDEX.getBreeds().size());
        assertEquals(55, POKEDEX.getMoves().size());
    }

    @Test
    void everyBreedHasSpriteAndDamagingMove() {
        for (Breed breed : POKEDEX.getBreeds()) {
            assertNotNull(Pokedex.class.getResource("/it/jpokebattle/sprites/" + breed.getName() + ".gif"),
                    "Missing sprite for " + breed.getName());
            boolean canAttack = breed.getStartingMoves().stream().anyMatch(Move::isDamaging)
                    || breed.getLearnset().values().stream().anyMatch(Move::isDamaging);
            assertTrue(canAttack, breed.getName() + " has no damaging moves");
        }
    }

    @Test
    void evolutionChainsAreLinked() {
        Breed charmander = POKEDEX.getBreed("Charmander");
        assertEquals(16, charmander.getEvolutionLevel());
        Breed charmeleon = charmander.getEvolution().orElseThrow();
        assertSame(POKEDEX.getBreed("Charmeleon"), charmeleon);
        assertSame(POKEDEX.getBreed("Charizard"), charmeleon.getEvolution().orElseThrow());
        assertFalse(POKEDEX.getBreed("Charizard").getEvolution().isPresent());
        assertEquals(0, POKEDEX.getBreed("Charizard").getEvolutionLevel());
    }

    @Test
    void dataFixesAreInPlace() {
        assertEquals("Dragon Claw", POKEDEX.getMove("Dragon Claw").name());
        assertEquals(List.of(Type.WATER), POKEDEX.getBreed("Piplup").getTypes());
        assertEquals(List.of("Tackle", "Growl"),
                POKEDEX.getBreed("Ivysaur").getStartingMoves().stream().map(Move::name).toList());
    }

    @Test
    void unknownNamesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> POKEDEX.getBreed("MissingNo"));
        assertThrows(IllegalArgumentException.class, () -> POKEDEX.getMove("Splash"));
    }

    @Test
    void invalidDataFailsFast() {
        String moves = "{\"Tackle\": {\"type\": \"NORMAL\", \"category\": \"PHYSICAL\", \"power\": 40, \"accuracy\": 100,"
                + " \"pp\": 35, \"priority\": 0, \"description\": \"\"}}";
        String breeds = "{\"Foo\": {\"types\": [\"NORMAL\"], \"baseStats\": {\"HP\": 1, \"ATTACK\": 1, \"DEFENSE\": 1,"
                + " \"SP_ATTACK\": 1, \"SP_DEFENSE\": 1, \"SPEED\": 1}, \"evYield\": {\"stat\": \"HP\", \"amount\": 1},"
                + " \"startingMoves\": [\"Tackle\", \"Splash\"]}}";
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> Pokedex.load(
                new ByteArrayInputStream(breeds.getBytes(StandardCharsets.UTF_8)),
                new ByteArrayInputStream(moves.getBytes(StandardCharsets.UTF_8))));
        assertTrue(e.getMessage().contains("Splash"));
    }
}
