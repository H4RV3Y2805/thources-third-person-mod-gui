package com.wurmonline.client.renderer.gui;

import com.wurmonline.client.settings.SavePosManager;
import thourcesthirdpersonmodgui.GuiSettings;
import thourcesthirdpersonmodgui.ThirdPersonBridge;
import org.gotti.wurmunlimited.modloader.ReflectionUtil;

import java.util.List;
import java.util.Locale;

/**
 * In-game settings window for the Third Person mod.
 *
 * This class lives in the client's GUI package (as livemap and skilltrack do) because the
 * client's widget classes are package-private. It is a new class: no game class is changed.
 *
 * Layout, per setting: a caption with a value box you can type into, then
 * [-] [slider] [+] [Reset/Center]. Then "Restore defaults" and the checkboxes.
 */
public class ThirdPersonGuiWindow extends WWindow implements ButtonListener, ThirdPersonSlider.Listener {

    /** Name of the entry in the game's main menu. */
    private static final String MENU_NAME = "Third Person";
    /** Fine step: slider arrows, dragging and the mouse wheel. */
    private static final float FINE_STEP = 0.05f;
    /** Coarse step: the - and + buttons. */
    private static final float COARSE_STEP = 0.5f;
    private static final int SLIDER_WIDTH = 160;     // starting width; sliders stretch with the window
    private static final int VALUE_BOX_WIDTH = 56;
    private static final int PAD = 6;                // margin around the content
    private static final int GAP = 4;                // space between rows
    /** See the WCheckBox note in the constructor. */
    private static final String CHECKBOX_PAD = "   ";

    private final ThirdPersonBridge bridge;
    private final GuiSettings settings;

    private final WCheckBox enabledBox;
    private final WCheckBox restoreBox;
    private final ThirdPersonSlider zoomSlider;
    private final ThirdPersonSlider offsetSlider;
    private final WurmInputField zoomBox;
    private final WurmInputField offsetBox;
    private final WButton zoomMinus;
    private final WButton zoomPlus;
    private final WButton zoomReset;
    private final WButton offsetMinus;
    private final WButton offsetPlus;
    private final WButton offsetCenter;
    private final WButton defaultsButton;
    private final WurmLabel statusLabel;

    // What the window last displayed, to spot user clicks and outside changes.
    private boolean shownEnabled;
    private String shownZoom = "";
    private String shownOffset = "";

    public ThirdPersonGuiWindow(ThirdPersonBridge bridge, GuiSettings settings) {
        super("ThirdPersonGui", true);
        this.bridge = bridge;
        this.settings = settings;
        setTitle("Third person camera");
        resizable = true; // drag the edges/corners like the game's own windows

        // --- Camera zoom ---
        zoomBox = valueBox("ThirdPersonGuiZoomBox", true);
        zoomSlider = new ThirdPersonSlider("ThirdPersonGuiZoomSlider",
                ThirdPersonBridge.ZOOM_MIN, ThirdPersonBridge.ZOOM_MAX, FINE_STEP, SLIDER_WIDTH, this);
        zoomMinus = new WButton(" - ", this);
        zoomPlus = new WButton(" + ", this);
        zoomReset = new WButton("Reset", this);
        zoomMinus.setHoverString("Camera closer by " + COARSE_STEP);
        zoomPlus.setHoverString("Camera further by " + COARSE_STEP);
        zoomReset.setHoverString("Zoom back to " + ThirdPersonBridge.ZOOM_DEFAULT);

        // --- Horizontal offset ---
        offsetBox = valueBox("ThirdPersonGuiOffsetBox", false);
        offsetSlider = new ThirdPersonSlider("ThirdPersonGuiOffsetSlider",
                ThirdPersonBridge.OFFSET_MIN, ThirdPersonBridge.OFFSET_MAX, FINE_STEP, SLIDER_WIDTH, this);
        offsetMinus = new WButton(" - ", this);
        offsetPlus = new WButton(" + ", this);
        offsetCenter = new WButton("Center", this);
        offsetMinus.setHoverString("Camera left by " + COARSE_STEP);
        offsetPlus.setHoverString("Camera right by " + COARSE_STEP);
        offsetCenter.setHoverString("Camera straight behind");

        // Reset and Center share a width so the sliders line up.
        int sideW = Math.max(zoomReset.width, offsetCenter.width) + 8;
        zoomReset.setSize(sideW, zoomReset.height);
        offsetCenter.setSize(sideW, offsetCenter.height);

        defaultsButton = new WButton("Restore defaults", this);

        // WCheckBox sizes itself as text + 16px but draws its text at x + height (a few px past
        // 16), and every component clips to its own bounds, so the last letter gets cut off.
        // The trailing spaces widen the box so the whole label fits.
        enabledBox = new WCheckBox("Enable third person" + CHECKBOX_PAD);
        enabledBox.setHoverString("Same as the console command: tp toggle");
        restoreBox = new WCheckBox("Restore these settings on login" + CHECKBOX_PAD);
        restoreBox.checked = settings.restoreOnLogin;
        statusLabel = new WurmLabel(" ");

        // autoWidth: rows stretch (and shrink) with the window.
        WurmArrayPanel<FlexComponent> main = new WurmArrayPanel<>("ThirdPersonGuiMain", WurmArrayPanel.DIR_VERTICAL, true);
        main.addComponent(row("ThirdPersonGuiZoomHead", new WurmLabel("Camera zoom (" + range(ThirdPersonBridge.ZOOM_MIN, ThirdPersonBridge.ZOOM_MAX) + ")"), null, zoomBox));
        main.addComponent(gap(GAP));
        main.addComponent(row("ThirdPersonGuiZoomCtl", zoomMinus, zoomSlider, hbox("ThirdPersonGuiZoomBtns", zoomPlus, zoomReset)));
        main.addComponent(gap(GAP * 2));
        main.addComponent(row("ThirdPersonGuiOffsetHead", new WurmLabel("Horizontal offset (" + range(ThirdPersonBridge.OFFSET_MIN, ThirdPersonBridge.OFFSET_MAX) + ")"), null, offsetBox));
        main.addComponent(gap(GAP));
        main.addComponent(row("ThirdPersonGuiOffsetCtl", offsetMinus, offsetSlider, hbox("ThirdPersonGuiOffsetBtns", offsetPlus, offsetCenter)));
        main.addComponent(gap(GAP * 2));
        main.addComponent(defaultsButton);
        main.addComponent(gap(GAP));
        main.addComponent(enabledBox);
        main.addComponent(restoreBox);
        main.addComponent(statusLabel);

        // A margin around everything, like the game's own option windows.
        WurmBorderPanel padded = new WurmBorderPanel("ThirdPersonGuiPadded");
        padded.setComponent(gap(PAD), WurmBorderPanel.NORTH);
        padded.setComponent(hgap(PAD), WurmBorderPanel.WEST);
        padded.setComponent(hgap(PAD), WurmBorderPanel.EAST);
        padded.setComponent(main, WurmBorderPanel.CENTER);
        setComponent(padded);

        // Room for the content plus margins and the window's side bars, title bar and bottom bar.
        setInitialSize(Math.max(300, main.calcWidth() + 2 * PAD + 10),
                Math.max(200, main.calcHeight() + PAD + 45), false);

        if (!bridge.isAvailable()) {
            setControlsEnabled(false);
            statusLabel.setLabel("Third Person mod not found!");
        }
        refreshFromMod();
    }

    // ---------------------------------------------------------------- layout helpers

    /** A row: west stays its natural width, center stretches, east is pinned right. */
    private static WurmBorderPanel row(String name, FlexComponent west, FlexComponent center, FlexComponent east) {
        WurmBorderPanel p = new WurmBorderPanel(name);
        int w = 0;
        int h = 0;
        FlexComponent[] parts = {west, center, east};
        int[] slots = {WurmBorderPanel.WEST, WurmBorderPanel.CENTER, WurmBorderPanel.EAST};
        for (int i = 0; i < parts.length; i++) {
            if (parts[i] == null) continue;
            w += parts[i].width;
            h = Math.max(h, parts[i].height);
            p.setComponent(parts[i], slots[i]);
        }
        // Gap between the label/button on the left and what follows.
        p.setSize(w + GAP * 2, h);
        return p;
    }

    private static WurmArrayPanel<FlexComponent> hbox(String name, FlexComponent... parts) {
        WurmArrayPanel<FlexComponent> box = new WurmArrayPanel<>(name, WurmArrayPanel.DIR_HORIZONTAL);
        box.componentWidthOffset = 2;
        box.addComponents(parts);
        return box;
    }

    /** Empty vertical space (an anonymous component that draws nothing). */
    private static FlexComponent gap(int h) {
        return new FlexComponent("ThirdPersonGuiGap", 0, 0, 1, h) {
        };
    }

    /** Empty horizontal space. */
    private static FlexComponent hgap(int w) {
        return new FlexComponent("ThirdPersonGuiHGap", 0, 0, w, 1) {
        };
    }

    /** "0 to 5" style text for the captions. */
    private static String range(float lo, float hi) {
        return fmt(lo) + " to " + fmt(hi);
    }

    /** Whole numbers without a decimal point ("5", not "5.0"). */
    private static String fmt(float v) {
        return v == Math.round(v) ? String.valueOf(Math.round(v)) : String.valueOf(v);
    }

    /** A typed-in value box: Enter applies, Escape puts the current value back. */
    private WurmInputField valueBox(String name, final boolean isZoom) {
        WurmInputField box = new WurmInputField(name, new InputFieldListener() {
            @Override
            public void handleInput(String input) {   // Enter pressed
                applyTyped(input, isZoom);
            }

            @Override
            public void handleInputChanged(WurmInputField field, String input) {
                // Nothing is applied until Enter.
            }

            @Override
            public void handleEscape(WurmInputField field) {
                field.setText(isZoom ? valueText(bridge.getZoom()) : valueText(bridge.getXOffset()));
                hud.stopTyping();
            }
        });
        box.prompt = "";        // no "] " console-style prompt
        box.simpleInput = true; // keep the text after Enter
        box.setSize(VALUE_BOX_WIDTH, box.height);
        return box;
    }

    /** Applies a typed value; the mod clamps it to range, and the box then shows what was used. */
    private void applyTyped(String input, boolean isZoom) {
        if (!bridge.isAvailable()) return;
        try {
            float v = Float.parseFloat(input.trim().replace(',', '.'));
            if (isZoom) {
                bridge.setZoom(v);
            } else {
                bridge.setXOffset(v);
            }
            persist();
        } catch (NumberFormatException e) {
            statusLabel.setLabel("Not a number: " + input.trim());
        }
        // Clear what we last showed so refreshFromMod rewrites both boxes.
        shownZoom = "";
        shownOffset = "";
        refreshFromMod();
    }

    // ---------------------------------------------------------------- HUD wiring

    /** Adds the window to the HUD, the main menu and the window-position manager. */
    public static void install(HeadsUpDisplay hud, ThirdPersonGuiWindow window) throws Exception {
        List<WurmComponent> components =
                ReflectionUtil.getPrivateField(hud, ReflectionUtil.getField(hud.getClass(), "components"));
        SavePosManager savePosManager =
                ReflectionUtil.getPrivateField(hud, ReflectionUtil.getField(hud.getClass(), "savePosManager"));
        components.add(window);
        hud.mainMenu.registerComponent(MENU_NAME, window);
        savePosManager.registerAndRefresh(window, "thirdpersongui");
    }

    /** Shows the window if hidden, hides it if shown (the "tpgui" command). */
    public void toggle() {
        hud.toggleComponent(this);
    }

    /** The window's X button. */
    @Override
    void closePressed() {
        hud.hideComponent(this);
    }

    // ---------------------------------------------------------------- events

    /** Called every frame by the HUD. */
    @Override
    public void gameTick() {
        super.gameTick();
        if (!bridge.isAvailable()) return;

        // WCheckBox has no listener, so spot user clicks by comparing with what we last showed.
        if (enabledBox.checked != shownEnabled) {
            bridge.setEnabled(enabledBox.checked);
            persist();
        }
        if (restoreBox.checked != settings.restoreOnLogin) {
            settings.restoreOnLogin = restoreBox.checked;
            persist();
        }
        // Also picks up changes made with "tp ..." console commands.
        refreshFromMod();
    }

    @Override
    public void buttonPressed(WButton button) {
        // Required by ButtonListener; everything happens on click (release) instead.
    }

    @Override
    public void buttonClicked(WButton button) {
        if (!bridge.isAvailable()) return;
        if (button == zoomMinus) {
            bridge.setZoom(bridge.getZoom() - COARSE_STEP);
        } else if (button == zoomPlus) {
            bridge.setZoom(bridge.getZoom() + COARSE_STEP);
        } else if (button == zoomReset) {
            bridge.setZoom(ThirdPersonBridge.ZOOM_DEFAULT);
        } else if (button == offsetMinus) {
            bridge.setXOffset(bridge.getXOffset() - COARSE_STEP);
        } else if (button == offsetPlus) {
            bridge.setXOffset(bridge.getXOffset() + COARSE_STEP);
        } else if (button == offsetCenter) {
            bridge.setXOffset(ThirdPersonBridge.OFFSET_DEFAULT);
        } else if (button == defaultsButton) {
            bridge.setZoom(ThirdPersonBridge.ZOOM_DEFAULT);
            bridge.setXOffset(ThirdPersonBridge.OFFSET_DEFAULT);
        } else {
            return;
        }
        persist();
        refreshFromMod();
    }

    @Override
    public void sliderChanged(ThirdPersonSlider slider, float value, boolean finished) {
        if (!bridge.isAvailable()) return;
        // Applied live while dragging so the camera follows; saved to disk once on release.
        if (slider == zoomSlider) {
            bridge.setZoom(value);
        } else if (slider == offsetSlider) {
            bridge.setXOffset(value);
        }
        if (finished) {
            persist();
        }
        refreshFromMod();
    }

    /** Saves the mod's current values to our settings file. */
    private void persist() {
        settings.captureFrom(bridge);
        settings.save();
        statusLabel.setLabel("Saved");
    }

    /** Makes the controls match the Third Person mod's current values. */
    private void refreshFromMod() {
        shownEnabled = bridge.isEnabled();
        enabledBox.checked = shownEnabled;

        float zoom = bridge.getZoom();
        float offset = bridge.getXOffset();

        // Don't fight the user's mouse while a slider is in use.
        if (!zoomSlider.isBusy()) zoomSlider.setValue(zoom);
        if (!offsetSlider.isBusy()) offsetSlider.setValue(offset);

        // Only rewrite a value box when the value changed and the user isn't typing in it.
        String z = valueText(zoom);
        if (!z.equals(shownZoom) && !zoomBox.hasKbFocus) {
            shownZoom = z;
            zoomBox.setText(z);
        }
        String o = valueText(offset);
        if (!o.equals(shownOffset) && !offsetBox.hasKbFocus) {
            shownOffset = o;
            offsetBox.setText(o);
        }
    }

    /** Greys out every control (used when the Third Person mod isn't installed). */
    private void setControlsEnabled(boolean on) {
        enabledBox.enabled = on;
        restoreBox.enabled = on;
        zoomSlider.enabled = on;
        offsetSlider.enabled = on;
        zoomBox.enabled = on;
        offsetBox.enabled = on;
        for (WButton b : new WButton[]{zoomMinus, zoomPlus, zoomReset, offsetMinus, offsetPlus, offsetCenter, defaultsButton}) {
            b.setEnabled(on);
        }
    }

    /** Value-box text, e.g. "1.000". */
    private static String valueText(float v) {
        return String.format(Locale.ROOT, "%.3f", v);
    }
}
