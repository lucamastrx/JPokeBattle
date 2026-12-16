package it.jpokebattle.persistence;

import it.jpokebattle.model.leaderboard.LeaderboardEntry;
import it.jpokebattle.model.pokemon.EvYield;
import it.jpokebattle.model.pokemon.Move;
import it.jpokebattle.model.pokemon.OwnedPokemon;
import it.jpokebattle.model.pokemon.Stat;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import static it.jpokebattle.testutil.TestData.POKEDEX;
import static it.jpokebattle.testutil.TestData.move;
import static it.jpokebattle.testutil.TestData.owned;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JsonGameStorageTest {

    @TempDir
    Path dir;

    @Test
    void teamRoundTrip() {
        JsonGameStorage storage = new JsonGameStorage(dir.resolve("nested"));
        OwnedPokemon charmander = owned("Charmander", 16);
        charmander.evolve();
        charmander.takeDamage(9);
        charmander.spendPp(move("Scratch"));
        charmander.gainEvs(new EvYield(Stat.SPEED, 8));
        OwnedPokemon squirtle = owned("Squirtle", 12);

        storage.saveTeam(List.of(charmander, squirtle));
        List<OwnedPokemon> loaded = storage.loadTeam(POKEDEX).orElseThrow();

        assertEquals(2, loaded.size());
        OwnedPokemon copy = loaded.getFirst();
        assertEquals("Charmeleon", copy.getName());
        assertEquals(16, copy.getLevel());
        assertEquals(charmander.getExperience(), copy.getExperience());
        assertEquals(charmander.getCurrentHp(), copy.getCurrentHp());
        assertEquals(charmander.getMaxHp(), copy.getMaxHp());
        assertEquals(charmander.getMoves(), copy.getMoves());
        assertEquals(charmander.getPp(move("Scratch")), copy.getPp(move("Scratch")));
        assertEquals(8, copy.getEv(Stat.SPEED));
        for (Stat stat : Stat.values()) {
            assertEquals(charmander.getIv(stat), copy.getIv(stat));
        }
    }

    @Test
    void missingFilesMeanNewGame() {
        JsonGameStorage storage = new JsonGameStorage(dir);
        assertFalse(storage.loadTeam(POKEDEX).isPresent());
        assertTrue(storage.loadLeaderboard().isEmpty());
    }

    @Test
    void corruptedSaveIsBackedUpAndIgnored() throws IOException {
        JsonGameStorage storage = new JsonGameStorage(dir);
        Files.writeString(storage.saveFile(), "{ this is not JSON");
        assertFalse(storage.loadTeam(POKEDEX).isPresent());
        assertFalse(Files.exists(storage.saveFile()));
        assertTrue(Files.exists(dir.resolve("save.json.bak")));
    }

    @Test
    void unknownMoveInSaveIsRejected() throws IOException {
        JsonGameStorage storage = new JsonGameStorage(dir);
        storage.saveTeam(List.of(owned("Squirtle", 5)));
        Files.writeString(storage.saveFile(), Files.readString(storage.saveFile()).replace("Tackle", "Splash"));
        assertFalse(storage.loadTeam(POKEDEX).isPresent());
    }

    @Test
    void leaderboardRoundTrip() {
        JsonGameStorage storage = new JsonGameStorage(dir);
        LeaderboardEntry entry = new LeaderboardEntry(LocalDateTime.of(2024, 9, 13, 21, 3, 51), 4,
                List.of("Charmander", "Bulbasaur"));
        storage.saveLeaderboard(List.of(entry));
        assertEquals(List.of(entry), storage.loadLeaderboard());
    }

    @Test
    void movesKeepTheirOrder() {
        JsonGameStorage storage = new JsonGameStorage(dir);
        OwnedPokemon beartic = owned("Beartic", 20);
        List<Move> order = beartic.getMoves();
        storage.saveTeam(List.of(beartic));
        assertEquals(order, storage.loadTeam(POKEDEX).orElseThrow().getFirst().getMoves());
    }
}
