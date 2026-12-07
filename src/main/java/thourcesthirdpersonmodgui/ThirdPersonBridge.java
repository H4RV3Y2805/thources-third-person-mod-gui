package thourcesthirdpersonmodgui;

import org.gotti.wurmunlimited.modsupport.console.ConsoleListener;
import org.gotti.wurmunlimited.modsupport.console.ModConsole;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Talks to thource's Third Person mod without modifying it.
 *
 * The Third Person mod registers itself as a console listener, so we find its live
 * instance in ModConsole's listener list. Changes go through the mod's own public
 * API (its "tp on/off" console command and its public setZoom/setXOffset methods);
 * its private fields are only ever read, to keep the GUI in sync.
 */
public final class ThirdPersonBridge {

    private static final Logger logger = Logger.getLogger("ThirdPersonGui");
    /** Main class of the Third Person mod (v1.2.1). */
    private static final String TP_CLASS = "dev.thource.wurmunlimited.clientmods.thirdperson.ThirdPerson";

    // Value ranges used by the GUI. The Third Person mod does not enforce limits itself,
    // so setZoom/setXOffset clamp to these.
    public static final float ZOOM_MIN = 0.0f;
    public static final float ZOOM_MAX = 5.0f;
    public static final float ZOOM_DEFAULT = 1.0f;
    public static final float OFFSET_MIN = -5.0f;
    public static final float OFFSET_MAX = 5.0f;
    public static final float OFFSET_DEFAULT = 0.0f;

    /** The Third Person mod's live instance; null until found. */
    private ConsoleListener mod;
    // Its private fields (read only) and public setters, looked up once by reflection.
    private Field activeField;
    private Field zoomField;
    private Field offsetField;
    private Method setZoomMethod;
    private Method setXOffsetMethod;
    /** Set after one failed lookup so we don't search (and log) again every tick. */
    private boolean lookupFailed;

    /**
     * Locates the Third Person mod instance. Safe to call repeatedly: the result is cached,
     * and a failed lookup is not retried.
     */
    public boolean isAvailable() {
        if (mod != null) return true;
        if (lookupFailed) return false;
        try {
            Field listenersField = ModConsole.class.getDeclaredField("listeners");
            listenersField.setAccessible(true);
            // Copy the list so a mod registering a listener meanwhile can't upset the loop.
            List<?> listeners = new ArrayList<>((List<?>) listenersField.get(null));
            for (Object listener : listeners) {
                if (listener != null && TP_CLASS.equals(listener.getClass().getName())) {
                    Class<?> cls = listener.getClass();
                    activeField = readable(cls, "tpActive");
                    zoomField = readable(cls, "zoomFactor");
                    offsetField = readable(cls, "xOffset");
                    setZoomMethod = cls.getMethod("setZoom", float.class);
                    setXOffsetMethod = cls.getMethod("setXOffset", float.class);
                    mod = (ConsoleListener) listener;
                    logger.info("Found Third Person mod");
                    return true;
                }
            }
            logger.warning("Third Person mod not found - is it installed and enabled?");
        } catch (Throwable t) {
            logger.log(Level.WARNING, "Could not connect to the Third Person mod", t);
        }
        lookupFailed = true;
        return false;
    }

    /** Gets a private field and makes it readable. */
    private static Field readable(Class<?> cls, String name) throws NoSuchFieldException {
        Field f = cls.getDeclaredField(name);
        f.setAccessible(true);
        return f;
    }

    /** True if third person view is currently on. */
    public boolean isEnabled() {
        try {
            return isAvailable() && activeField.getBoolean(mod);
        } catch (IllegalAccessException e) {
            return false;
        }
    }

    /** Current camera distance, or the default if the mod isn't available. */
    public float getZoom() {
        try {
            return isAvailable() ? zoomField.getFloat(mod) : ZOOM_DEFAULT;
        } catch (IllegalAccessException e) {
            return ZOOM_DEFAULT;
        }
    }

    /** Current sideways camera shift, or the default if the mod isn't available. */
    public float getXOffset() {
        try {
            return isAvailable() ? offsetField.getFloat(mod) : OFFSET_DEFAULT;
        } catch (IllegalAccessException e) {
            return OFFSET_DEFAULT;
        }
    }

    /** Turns third person view on or off. */
    public void setEnabled(boolean enabled) {
        if (!isAvailable()) return;
        // The mod has no setter for this, so use its own console command.
        mod.handleInput(enabled ? "tp on" : "tp off", Boolean.FALSE);
    }

    /** Sets the camera distance, clamped to ZOOM_MIN..ZOOM_MAX. */
    public void setZoom(float zoom) {
        invoke(setZoomMethod, clamp(zoom, ZOOM_MIN, ZOOM_MAX));
    }

    /** Sets the sideways camera shift, clamped to OFFSET_MIN..OFFSET_MAX. */
    public void setXOffset(float offset) {
        invoke(setXOffsetMethod, clamp(offset, OFFSET_MIN, OFFSET_MAX));
    }

    /** Calls one of the mod's public float setters; failures are logged, never thrown. */
    private void invoke(Method method, float value) {
        if (!isAvailable()) return;
        try {
            method.invoke(mod, value);
        } catch (Throwable t) {
            logger.log(Level.WARNING, "Call to Third Person mod failed: " + method.getName(), t);
        }
    }

    /** Limits v to the range min..max. */
    public static float clamp(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }
}
