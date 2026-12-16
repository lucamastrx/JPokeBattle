package it.jpokebattle.util;

import it.jpokebattle.model.pokemon.Breed;
import javafx.scene.image.Image;

import java.net.URL;
import java.util.HashMap;
import java.util.Map;

/** Access to the images and sounds in {@code src/main/resources/it/jpokebattle}. */
public final class Resources {

    private static final String ROOT = "/it/jpokebattle/";
    private static final Map<String, Image> IMAGE_CACHE = new HashMap<>();

    private Resources() {
    }

    /**
     * @param path path relative to the resources folder (e.g. {@code "images/icon.png"})
     * @return the URL of the resource
     * @throws IllegalStateException if the resource does not exist
     */
    public static URL url(String path) {
        URL url = Resources.class.getResource(ROOT + path);
        if (url == null) {
            throw new IllegalStateException("Missing resource: " + ROOT + path);
        }
        return url;
    }

    /**
     * @param path path relative to the resources folder
     * @return the image (loaded once and then reused)
     */
    public static Image image(String path) {
        return IMAGE_CACHE.computeIfAbsent(path, p -> new Image(url(p).toExternalForm()));
    }

    /**
     * @param breed species
     * @return the animated sprite of the species
     */
    public static Image sprite(Breed breed) {
        return image("sprites/" + breed.getName() + ".gif");
    }
}
