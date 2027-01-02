package view;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Loads and caches background, vista and portrait images for the lobby and
 * menu screens. Images are resolved from the classpath first and then from
 * the local {@code src/images} folder, so the UI degrades gracefully when an
 * asset is missing.
 */
public final class AssetLoader {
    private static final Map<String, BufferedImage> CACHE = new ConcurrentHashMap<>();

    private AssetLoader() {}

    public static BufferedImage get(String filename) {
        if (filename == null || filename.isBlank()) return null;
        return CACHE.computeIfAbsent(filename, AssetLoader::loadInternal);
    }

    public static String levelKey(String levelId) {
        if (levelId == null) return "l1";
        return switch (levelId) {
            case "LEVEL_2" -> "l2";
            case "LEVEL_4" -> "l4";
            case "LEVEL_3" -> "l3";
            default -> "l1";
        };
    }

    /**
     * Reads an image by filename, trying the classpath resource first and
     * falling back to the development-tree {@code src/images} path.
     */
    private static BufferedImage loadInternal(String filename) {
        try (InputStream is = AssetLoader.class.getResourceAsStream("/images/" + filename)) {
            if (is != null) {
                return ImageIO.read(is);
            }
        } catch (IOException ignored) { }

        File local = new File("src/images/" + filename);
        if (local.exists()) {
            try {
                return ImageIO.read(local);
            } catch (IOException ignored) { }
        }
        return null;
    }
}
