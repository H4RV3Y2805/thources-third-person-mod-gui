package com.wurmonline.client.renderer.gui;

import com.wurmonline.client.renderer.backend.Queue;

/**
 * A horizontal slider drawn with the game's own scroll-bar textures (the same texture
 * regions WurmScrollPanel's horizontal bar uses), so it matches the rest of the UI.
 *
 * The arrows move one step (hold to repeat), clicking the bar jumps there, dragging
 * follows the mouse and the mouse wheel moves one step. Values snap to the step.
 */
final class ThirdPersonSlider extends FlexComponent {

    interface Listener {
        /** Called while the value changes; {@code finished} is true once the change is complete. */
        void sliderChanged(ThirdPersonSlider slider, float value, boolean finished);
    }

    private static final int BAR_H = 12;      // texture height of the scroll bar
    private static final int ARROW_W = 12;
    private static final int CAP_W = 8;       // each end of the handle
    private static final int HANDLE_W = 24;   // two caps plus a little middle
    private static final long REPEAT_DELAY_MS = 300;

    private final float min;
    private final float max;
    private final float step;
    private final Listener listener;

    /** Current value, always a whole number of steps from min and within min..max. */
    private float value;
    /** True while the handle/bar is being dragged. */
    private boolean dragging;
    private int holdDir;          // -1 / +1 while an arrow is held, 0 otherwise
    private long holdStart;       // when the arrow was pressed, for the repeat delay
    /** When false the slider is drawn dimmed and ignores the mouse. */
    boolean enabled = true;

    /**
     * @param min      lowest value
     * @param max      highest value
     * @param step     every value is a whole number of these from min
     * @param width    initial width; the window's layout stretches it to fill its row
     * @param listener told about every change the user makes
     */
    ThirdPersonSlider(String name, float min, float max, float step, int width, Listener listener) {
        super(name, 0, 0, width, BAR_H);
        this.min = min;
        this.max = max;
        this.step = step;
        this.listener = listener;
        this.value = min;
    }

    /** True while the user is dragging or holding an arrow. */
    boolean isBusy() {
        return dragging || holdDir != 0;
    }

    /** Sets the shown value without notifying the listener. */
    void setValue(float v) {
        value = snap(v);
    }

    /** Rounds v to the nearest step and clamps it to min..max. */
    private float snap(float v) {
        float snapped = min + Math.round((v - min) / step) * step;
        return Math.max(min, Math.min(max, snapped));
    }

    /** Top of the 12px bar, centred vertically in whatever height the layout gives us. */
    private int barY() {
        return y + (height - BAR_H) / 2;
    }

    /** How far (px) the handle can move between the two arrows. */
    private int travel() {
        return Math.max(1, width - 2 * ARROW_W - HANDLE_W);
    }

    /** Left edge of the handle for the current value. */
    private int handleX() {
        float t = (max > min) ? (value - min) / (max - min) : 0f;
        return x + ARROW_W + Math.round(t * travel());
    }

    /** The (snapped) value for a mouse x position. */
    private float valueAt(int xMouse) {
        // Centre the handle on the mouse.
        float t = (xMouse - (x + ARROW_W + HANDLE_W / 2)) / (float) travel();
        return snap(min + Math.max(0f, Math.min(1f, t)) * (max - min));
    }

    /** Sets a new value from user input and tells the listener if anything changed. */
    private void change(float v, boolean finished) {
        float snapped = snap(v);
        boolean moved = snapped != value;
        value = snapped;
        if (moved || finished) {
            listener.sliderChanged(this, value, finished);
        }
    }

    @Override
    protected void renderComponent(Queue queue, float alpha) {
        float shade = enabled ? 1.0f : 0.6f;
        float cr = r * shade, cg = g * shade, cb = b * shade;
        int by = barY();
        int hx = handleX();

        // Track, then handle middle, arrows and handle caps - same texture regions as the
        // game's horizontal scroll bar.
        drawTexTilingH(queue, panelTextureTilingH, cr, cg, cb, 1.0f, x + ARROW_W, by, width - 2 * ARROW_W, BAR_H, 37, 12);
        drawTexTilingH(queue, panelTextureTilingH, cr, cg, cb, 1.0f, hx + CAP_W, by, HANDLE_W - 2 * CAP_W, BAR_H, 49, 12);
        drawTexture(queue, panelTexture, cr, cg, cb, 1.0f, x, by, ARROW_W, BAR_H, 192, 0, 12, 12);
        drawTexture(queue, panelTexture, cr, cg, cb, 1.0f, x + width - ARROW_W, by, ARROW_W, BAR_H, 128, 0, 12, 12);
        drawTexture(queue, panelTexture, cr, cg, cb, 1.0f, hx, by, CAP_W, BAR_H, 64, 0, 8, 12);
        drawTexture(queue, panelTexture, cr, cg, cb, 1.0f, hx + HANDLE_W - CAP_W, by, CAP_W, BAR_H, 72, 0, 8, 12);
    }

    @Override
    void leftPressed(int xMouse, int yMouse, int clickCount) {
        // Not passed to the parent, so pressing the slider doesn't drag the window.
        if (!enabled) return;
        if (xMouse < x + ARROW_W) {
            startHold(-1);
        } else if (xMouse >= x + width - ARROW_W) {
            startHold(+1);
        } else {
            dragging = true;
            change(valueAt(xMouse), false);
        }
    }

    /** An arrow was pressed: step once now; gameTick repeats while it stays held. */
    private void startHold(int dir) {
        holdDir = dir;
        holdStart = System.currentTimeMillis();
        change(value + dir * step, false);
    }

    @Override
    void mouseDragged(int xMouse, int yMouse) {
        if (dragging) {
            change(valueAt(xMouse), false);
        }
    }

    @Override
    void leftReleased(int xMouse, int yMouse) {
        if (dragging || holdDir != 0) {
            dragging = false;
            holdDir = 0;
            change(value, true);
        }
    }

    @Override
    public void gameTick() {
        // Holding an arrow keeps stepping, like the game's scroll bars.
        if (holdDir != 0 && System.currentTimeMillis() > holdStart + REPEAT_DELAY_MS) {
            change(value + holdDir * step, false);
        }
    }

    @Override
    void mouseWheeled(int xMouse, int yMouse, int wheelDelta) {
        if (!enabled || wheelDelta == 0) return;
        change(value - Math.signum(wheelDelta) * step, true);
    }
}
