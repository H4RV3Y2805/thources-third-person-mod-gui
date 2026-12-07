package thourcesthirdpersonmodgui;

import com.wurmonline.client.renderer.gui.HeadsUpDisplay;
import com.wurmonline.client.renderer.gui.ThirdPersonGuiWindow;
import org.gotti.wurmunlimited.modloader.classhooks.HookManager;
import org.gotti.wurmunlimited.modloader.interfaces.Initable;
import org.gotti.wurmunlimited.modloader.interfaces.WurmClientMod;
import org.gotti.wurmunlimited.modsupport.console.ConsoleListener;
import org.gotti.wurmunlimited.modsupport.console.ModConsole;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Client mod entry point: adds an in-game settings window for thource's Third Person mod.
 *
 * Open it from the main menu ("Third Person") or with the console command "tpgui".
 *
 * Start-up order: {@link #init()} hooks the end of HeadsUpDisplay.init(int, int); once the
 * HUD exists, {@link #onHudReady} loads our saved settings, re-applies them to the Third
 * Person mod if wanted, then builds the window and adds it to the HUD.
 */
public class ThirdPersonGuiMod implements WurmClientMod, Initable, ConsoleListener {

    private static final Logger logger = Logger.getLogger("ThirdPersonGui");
    /** Console command that opens/closes the window. */
    private static final String COMMAND = "tpgui";

    private final ThirdPersonBridge bridge = new ThirdPersonBridge();
    private final GuiSettings settings = new GuiSettings();
    /** Null until the HUD has been created (i.e. until the player is logging in). */
    private ThirdPersonGuiWindow window;

    /** Called once by Ago's modloader when the client starts. */
    @Override
    public void init() {
        // Run our setup straight after the game's own HUD initialisation.
        // The game method itself is left as it is; we only add a call after it.
        HookManager.getInstance().registerHook(
                "com.wurmonline.client.renderer.gui.HeadsUpDisplay", "init", "(II)V",
                () -> (proxy, method, args) -> {
                    Object result = method.invoke(proxy, args);
                    onHudReady((HeadsUpDisplay) proxy);
                    return result;
                });
        ModConsole.addConsoleListener(this);
        logger.info("Third Person GUI loaded");
    }

    /** Builds and installs the window. Any failure is logged so it can never break the HUD. */
    private void onHudReady(HeadsUpDisplay hud) {
        try {
            settings.load();
            if (bridge.isAvailable() && settings.exists() && settings.restoreOnLogin) {
                settings.applyTo(bridge);
                logger.info("Restored saved third person settings");
            }
            window = new ThirdPersonGuiWindow(bridge, settings);
            ThirdPersonGuiWindow.install(hud, window);
        } catch (Throwable t) {
            logger.log(Level.WARNING, "Failed to set up the Third Person GUI window", t);
        }
    }

    /** Console hook: handles "tpgui" and leaves every other command to the game/other mods. */
    @Override
    public boolean handleInput(String input, Boolean silent) {
        if (input == null || !COMMAND.equals(input.trim())) return false;
        if (window != null) {
            window.toggle();
        } else {
            System.out.println("[ThirdPersonGui] Window not ready yet - log in first.");
        }
        return true;
    }
}
