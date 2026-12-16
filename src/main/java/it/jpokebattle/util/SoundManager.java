package it.jpokebattle.util;

import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.util.Duration;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Handles music and sound effects. Audio players are created only when needed and, if a file cannot be
 * played (missing file, missing codec, no sound card), the game goes on silently instead of getting
 * stuck. Must be used from the JavaFX thread.
 */
public final class SoundManager {

    private static final System.Logger LOG = System.getLogger(SoundManager.class.getName());
    private static final SoundManager INSTANCE = new SoundManager();
    private static final double VOLUME = 0.5;
    private static final Duration FADE = Duration.seconds(1);

    private final Map<Sound, MediaPlayer> players = new EnumMap<>(Sound.class);
    private final Set<Sound> unavailable = EnumSet.noneOf(Sound.class);
    private Sound currentMusic;
    private Timeline fade;
    private MediaPlayer fadingOut;
    private boolean muted;

    private SoundManager() {
    }

    public static SoundManager getInstance() {
        return INSTANCE;
    }

    /**
     * Switches to another track with a crossfade. Does nothing if the requested track is already playing.
     * With sound muted the track still changes (at zero volume), so the right one plays when sound is
     * turned back on.
     *
     * @param music the track to play
     */
    public void playMusic(Sound music) {
        if (music == currentMusic) {
            return;
        }
        finishFade();
        MediaPlayer previous = currentPlayer();
        currentMusic = music;
        MediaPlayer next = player(music);
        if (next != null) {
            next.setCycleCount(music.loops() ? MediaPlayer.INDEFINITE : 1);
            next.setVolume(0);
            next.seek(Duration.ZERO);
            next.play();
        }
        fadingOut = previous;
        fade = new Timeline();
        if (previous != null) {
            fade.getKeyFrames().add(new KeyFrame(FADE, new KeyValue(previous.volumeProperty(), 0)));
        }
        if (next != null) {
            fade.getKeyFrames().add(new KeyFrame(FADE, new KeyValue(next.volumeProperty(), targetVolume())));
        }
        fade.setOnFinished(e -> finishFade());
        fade.play();
    }

    /** Ends any crossfade right away: stops the previous track and sets the volume of the current one. */
    private void finishFade() {
        if (fade != null) {
            fade.stop();
            fade = null;
        }
        if (fadingOut != null) {
            fadingOut.stop();
            fadingOut = null;
        }
        MediaPlayer current = currentPlayer();
        if (current != null) {
            current.setVolume(targetVolume());
        }
    }

    private MediaPlayer currentPlayer() {
        return currentMusic == null ? null : players.get(currentMusic);
    }

    /**
     * Plays a sound effect (does nothing when sound is muted).
     *
     * @param effect the effect
     */
    public void playEffect(Sound effect) {
        if (muted) {
            return;
        }
        MediaPlayer player = player(effect);
        if (player != null) {
            player.stop();
            player.setVolume(VOLUME);
            player.play();
        }
    }

    /** Plays the healing jingle, pausing the music, which resumes when the jingle ends. */
    public void playHealJingle() {
        if (muted) {
            return;
        }
        MediaPlayer jingle = player(Sound.HEAL);
        if (jingle == null) {
            return;
        }
        Sound musicWhenStarted = currentMusic;
        MediaPlayer music = currentPlayer();
        if (music != null) {
            music.pause();
        }
        jingle.setOnEndOfMedia(() -> {
            jingle.stop();
            if (music != null && currentMusic == musicWhenStarted) {
                music.play();
            }
        });
        jingle.stop();
        jingle.setVolume(VOLUME);
        jingle.play();
    }

    /** Mutes or unmutes the sound. */
    public void toggleMute() {
        muted = !muted;
        finishFade();
    }

    public boolean isMuted() {
        return muted;
    }

    /** Releases the audio resources when the game closes. */
    public void shutdown() {
        finishFade();
        players.values().forEach(MediaPlayer::dispose);
        players.clear();
    }

    private double targetVolume() {
        return muted ? 0 : VOLUME;
    }

    private MediaPlayer player(Sound sound) {
        if (unavailable.contains(sound)) {
            return null;
        }
        MediaPlayer player = players.get(sound);
        if (player == null) {
            try {
                player = new MediaPlayer(new Media(Resources.url(sound.path()).toExternalForm()));
                player.setOnError(() -> disable(sound, players.get(sound)));
                players.put(sound, player);
            } catch (RuntimeException e) {
                LOG.log(System.Logger.Level.WARNING, "Audio not available: " + sound.path(), e);
                unavailable.add(sound);
                return null;
            }
        }
        return player;
    }

    private void disable(Sound sound, MediaPlayer player) {
        if (player != null) {
            LOG.log(System.Logger.Level.WARNING, "Audio error on " + sound.path() + ": " + player.getError());
            player.dispose();
        }
        players.remove(sound);
        unavailable.add(sound);
        // if the music was paused for an effect that cannot be played, resume it
        MediaPlayer music = currentPlayer();
        if (music != null && music.getStatus() == MediaPlayer.Status.PAUSED) {
            music.play();
        }
    }
}
