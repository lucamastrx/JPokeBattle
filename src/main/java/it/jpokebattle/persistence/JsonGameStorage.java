package it.jpokebattle.persistence;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import it.jpokebattle.model.GameStorage;
import it.jpokebattle.model.leaderboard.LeaderboardEntry;
import it.jpokebattle.model.pokemon.OwnedPokemon;
import it.jpokebattle.model.pokemon.Pokedex;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Saves team and leaderboard as JSON files in the user's home folder ({@code ~/.jpokebattle/}),
 * not in the project folder: this way the game also works as a jar and playing does not "dirty" the
 * repository. The folder can be changed with the system property {@value #HOME_PROPERTY}.
 * <p>
 * Files are written atomically (first a temporary file, then the replacement), so a sudden shutdown
 * never leaves a half-written save. An unreadable file is renamed to {@code .bak} and the game starts
 * over instead of getting stuck.
 */
public class JsonGameStorage implements GameStorage {

    /** System property to choose a different save folder. */
    public static final String HOME_PROPERTY = "jpokebattle.home";

    private static final System.Logger LOG = System.getLogger(JsonGameStorage.class.getName());
    private static final int SAVE_VERSION = 1;

    private final Path directory;
    private final ObjectMapper mapper = JsonMapper.builder()
            .addModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .enable(SerializationFeature.INDENT_OUTPUT)
            .build();

    /** @param directory folder where the files are read and written */
    public JsonGameStorage(Path directory) {
        this.directory = Objects.requireNonNull(directory, "directory");
    }

    /** @return the storage in the default folder ({@code ~/.jpokebattle} or {@value #HOME_PROPERTY}) */
    public static JsonGameStorage inUserHome() {
        String custom = System.getProperty(HOME_PROPERTY);
        Path dir = custom != null && !custom.isBlank()
                ? Path.of(custom)
                : Path.of(System.getProperty("user.home"), ".jpokebattle");
        return new JsonGameStorage(dir);
    }

    public Path getDirectory() {
        return directory;
    }

    Path saveFile() {
        return directory.resolve("save.json");
    }

    Path leaderboardFile() {
        return directory.resolve("leaderboard.json");
    }

    @Override
    public Optional<List<OwnedPokemon>> loadTeam(Pokedex pokedex) {
        Path file = saveFile();
        if (!Files.exists(file)) {
            return Optional.empty();
        }
        try {
            SaveFile save = mapper.readValue(file.toFile(), SaveFile.class);
            if (save.version() != SAVE_VERSION || save.team() == null || save.team().isEmpty()) {
                throw new IOException("unsupported save format");
            }
            return Optional.of(save.team().stream().map(p -> p.toPokemon(pokedex)).toList());
        } catch (IOException | RuntimeException e) {
            LOG.log(System.Logger.Level.WARNING, "Unreadable save file, starting over with the starter team", e);
            backup(file);
            return Optional.empty();
        }
    }

    @Override
    public void saveTeam(List<OwnedPokemon> team) {
        SaveFile save = new SaveFile(SAVE_VERSION, team.stream().map(SavedPokemon::from).toList());
        write(saveFile(), save);
    }

    @Override
    public List<LeaderboardEntry> loadLeaderboard() {
        Path file = leaderboardFile();
        if (!Files.exists(file)) {
            return List.of();
        }
        try {
            List<LeaderboardEntry> entries = mapper.readValue(file.toFile(), new TypeReference<List<LeaderboardEntry>>() { });
            return entries == null ? List.of() : entries;
        } catch (IOException | RuntimeException e) {
            LOG.log(System.Logger.Level.WARNING, "Unreadable leaderboard, starting over with an empty leaderboard", e);
            backup(file);
            return List.of();
        }
    }

    @Override
    public void saveLeaderboard(List<LeaderboardEntry> entries) {
        write(leaderboardFile(), entries);
    }

    private void write(Path target, Object content) {
        try {
            Files.createDirectories(directory);
            Path temp = Files.createTempFile(directory, target.getFileName().toString(), ".tmp");
            try {
                mapper.writeValue(temp.toFile(), content);
                try {
                    Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                } catch (AtomicMoveNotSupportedException e) {
                    Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
                }
            } finally {
                Files.deleteIfExists(temp);
            }
        } catch (IOException e) {
            LOG.log(System.Logger.Level.WARNING, "Unable to save " + target, e);
        }
    }

    private void backup(Path file) {
        try {
            Files.move(file, file.resolveSibling(file.getFileName() + ".bak"), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            LOG.log(System.Logger.Level.WARNING, "Unable to rename " + file, e);
        }
    }

    /** Structure of the save file. */
    record SaveFile(int version, List<SavedPokemon> team) {
    }
}
