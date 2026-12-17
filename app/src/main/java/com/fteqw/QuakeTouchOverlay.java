package com.fteqw;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Lightweight Android touch controls layered above the native FTEQW surface. */
public final class QuakeTouchOverlay extends View {
    private static final int ACTION_FIRE = -1;
    private static final int ACTION_JUMP = -2;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Map<Integer, Integer> controls = new HashMap<>();
    private final Set<Integer> lookPointers = new HashSet<>();
    private int mouseButtons;

    public QuakeTouchOverlay(Context context) {
        super(context);
        setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        setClickable(true);
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }

    private float padX() { return getWidth() * 0.20f; }
    private float padY() { return getHeight() * 0.70f; }
    private float padRadius() { return dp(112); }
    private float actionRadius() { return dp(60); }

    private int hitTest(float x, float y) {
        float px = padX();
        float py = padY();
        float r = padRadius();
        float cell = r * 0.52f;

        if (distance(x, y, px, py - cell) <= cell * 0.82f) return KeyEvent.KEYCODE_W;
        if (distance(x, y, px, py + cell) <= cell * 0.82f) return KeyEvent.KEYCODE_S;
        if (distance(x, y, px - cell, py) <= cell * 0.82f) return KeyEvent.KEYCODE_A;
        if (distance(x, y, px + cell, py) <= cell * 0.82f) return KeyEvent.KEYCODE_D;

        float fireX = getWidth() * 0.88f;
        float fireY = getHeight() * 0.70f;
        if (distance(x, y, fireX, fireY) <= actionRadius() * 1.18f) return ACTION_FIRE;

        float jumpX = getWidth() * 0.76f;
        float jumpY = getHeight() * 0.48f;
        if (distance(x, y, jumpX, jumpY) <= actionRadius() * 1.18f) return ACTION_JUMP;

        return 0;
    }

    private float distance(float x1, float y1, float x2, float y2) {
        float dx = x1 - x2;
        float dy = y1 - y2;
        return (float) Math.sqrt(dx * dx + dy * dy);
    }

    private void pressControl(int pointerId, int action) {
        controls.put(pointerId, action);
        if (action == ACTION_FIRE || action == ACTION_JUMP) {
            updateMouseButtons();
        } else {
            FTENativeActivity.sendTouchKey(pointerId, true, action);
        }
        invalidate();
    }

    private void releaseControl(int pointerId) {
        Integer action = controls.remove(pointerId);
        if (action == null) return;
        if (action == ACTION_FIRE || action == ACTION_JUMP) {
            updateMouseButtons();
        } else {
            FTENativeActivity.sendTouchKey(pointerId, false, action);
        }
        invalidate();
    }

    private void updateMouseButtons() {
        int bits = 0;
        for (Integer action : controls.values()) {
            if (action == ACTION_FIRE) bits |= 1;
            if (action == ACTION_JUMP) bits |= 2;
        }
        mouseButtons = bits;
        FTENativeActivity.sendTouchMouse(0, mouseButtons);
    }

    private void sendLook(MotionEvent event, int pointerIndex, int action) {
        int id = event.getPointerId(pointerIndex);
        FTENativeActivity.sendTouchMotion(
                id, action, event.getX(pointerIndex), event.getY(pointerIndex), event.getSize(pointerIndex));
    }

    public boolean handleMotionEvent(MotionEvent event) {
        int masked = event.getActionMasked();
        int actionIndex = event.getActionIndex();

        switch (masked) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_POINTER_DOWN: {
                int id = event.getPointerId(actionIndex);
                int action = hitTest(event.getX(actionIndex), event.getY(actionIndex));
                if (action != 0) {
                    pressControl(id, action);
                } else {
                    lookPointers.add(id);
                    sendLook(event, actionIndex, 2);
                }
                return true;
            }
            case MotionEvent.ACTION_MOVE: {
                for (int i = 0; i < event.getPointerCount(); i++) {
                    int id = event.getPointerId(i);
                    if (lookPointers.contains(id)) sendLook(event, i, 0);
                }
                return true;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_POINTER_UP: {
                int id = event.getPointerId(actionIndex);
                if (controls.containsKey(id)) {
                    releaseControl(id);
                } else if (lookPointers.remove(id)) {
                    sendLook(event, actionIndex, 3);
                }
                return true;
            }
            case MotionEvent.ACTION_CANCEL: {
                for (Integer id : new HashSet<>(controls.keySet())) releaseControl(id);
                for (Integer id : new HashSet<>(lookPointers)) {
                    FTENativeActivity.sendTouchMotion(id, 3, 0, 0, 0);
                }
                lookPointers.clear();
                controls.clear();
                mouseButtons = 0;
                FTENativeActivity.sendTouchMouse(0, 0);
                invalidate();
                return true;
            }
            default:
                return true;
        }
    }

    private void drawButton(Canvas canvas, float x, float y, float radius, String label, boolean pressed) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(pressed ? 0xAAE0784F : 0x665B6575);
        canvas.drawCircle(x, y, radius, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(2));
        paint.setColor(0xCCFFFFFF);
        canvas.drawCircle(x, y, radius, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(dp(17));
        paint.setFakeBoldText(true);
        paint.setColor(0xFFFFFFFF);
        canvas.drawText(label, x, y + dp(5), paint);
        paint.setFakeBoldText(false);
    }

    private boolean isPressed(int action) {
        return controls.containsValue(action);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float r = dp(40);
        float px = padX();
        float py = padY();
        drawButton(canvas, px, py - r * 1.82f, r, "▲", isPressed(KeyEvent.KEYCODE_W));
        drawButton(canvas, px, py + r * 1.9f, r, "▼", isPressed(KeyEvent.KEYCODE_S));
        drawButton(canvas, px - r * 1.9f, py, r, "◀", isPressed(KeyEvent.KEYCODE_A));
        drawButton(canvas, px + r * 1.9f, py, r, "▶", isPressed(KeyEvent.KEYCODE_D));

        drawButton(canvas, getWidth() * 0.88f, getHeight() * 0.70f,
                actionRadius(), "FIRE", isPressed(ACTION_FIRE));
        drawButton(canvas, getWidth() * 0.76f, getHeight() * 0.48f,
                actionRadius() * 0.88f, "JUMP", isPressed(ACTION_JUMP));

        paint.setStyle(Paint.Style.FILL);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(dp(10));
        paint.setColor(0x99FFFFFF);
        canvas.drawText("MOVE", px, py + dp(7), paint);
    }
}
