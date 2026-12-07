package thourcesthirdpersonmodgui;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * This mod's own settings file (mods/thources-third-person-mod-gui/settings.properties).
 * The Third Person mod keeps nothing between sessions, so we remember its values here.
 */
public final class GuiSettings {

    private static final Logger logger = Logger.getLogger("ThirdPersonGui");
    private static final Path FILE = Paths.get("mods", "thources-third-person-mod-gui", "settings.properties");

    /** Re-apply the saved values when the player logs in. */
    public boolean restoreOnLogin = true;
    /** Third person camera on/off. */
    public boolean enabled = false;
    /** Camera distance, ThirdPersonBridge.ZOOM_MIN..ZOOM_MAX. */
    public float zoom = ThirdPersonBridge.ZOOM_DEFAULT;
    /** Sideways camera shift, ThirdPersonBridge.OFFSET_MIN..OFFSET_MAX. */
    public float xOffset = ThirdPersonBridge.OFFSET_DEFAULT;

    /** True once settings have been saved at least once. */
    public boolean exists() {
        return Files.exists(FILE);
    }

    /** Reads the file if there is one; missing or bad entries keep their defaults. */
    public void load() {
        if (!exists()) return;
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(FILE)) {
            p.load(in);
            restoreOnLogin = Boolean.parseBoolean(p.getProperty("restoreOnLogin", String.valueOf(restoreOnLogin)));
            enabled = Boolean.parseBoolean(p.getProperty("enabled", String.valueOf(enabled)));
            zoom = parse(p.getProperty("zoom"), zoom);
            xOffset = parse(p.getProperty("xOffset"), xOffset);
        } catch (IOException e) {
            logger.log(Level.WARNING, "Could not read " + FILE, e);
        }
    }

    /** Writes all values to the file, creating the folder if needed. Errors are only logged. */
    public void save() {
        Properties p = new Properties();
        p.setProperty("restoreOnLogin", String.valueOf(restoreOnLogin));
        p.setProperty("enabled", String.valueOf(enabled));
        p.setProperty("zoom", String.valueOf(zoom));
        p.setProperty("xOffset", String.valueOf(xOffset));
        try {
            Files.createDirectories(FILE.getParent());
            try (OutputStream out = Files.newOutputStream(FILE)) {
                p.store(out, "Third Person GUI settings");
            }
        } catch (IOException e) {
            logger.log(Level.WARNING, "Could not write " + FILE, e);
        }
    }

    /** Copies the mod's current live values into these settings. */
    public void captureFrom(ThirdPersonBridge bridge) {
        enabled = bridge.isEnabled();
        zoom = bridge.getZoom();
        xOffset = bridge.getXOffset();
    }

    /** Pushes these settings into the Third Person mod (used on login). */
    public void applyTo(ThirdPersonBridge bridge) {
        bridge.setZoom(zoom);
        bridge.setXOffset(xOffset);
        if (bridge.isEnabled() != enabled) bridge.setEnabled(enabled);
    }

    /** Parses a float, falling back to the current value if the text is missing or invalid. */
    private static float parse(String s, float fallback) {
        if (s == null) return fallback;
        try {
            return Float.parseFloat(s.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
