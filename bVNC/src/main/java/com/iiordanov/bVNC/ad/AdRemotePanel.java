/*
 * OpaqueAD: пульт консоли (#113). Плавающая панель поверх экрана сеанса: свёрнута — круглая кнопка,
 * развёрнута — карточка с клавишами, стрелками, мышью, выделением, вставкой и размером шрифта.
 * Клавиши и текст идут через RemoteKeyboard, мышь — через RemotePointer (те же пути, что у штатных кнопок).
 * GPL-3.0, как и всё приложение. Иконки — контуры Material Icons (Apache-2.0).
 */
package com.iiordanov.bVNC.ad;

import android.annotation.SuppressLint;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.SystemClock;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.PathParser;

import com.iiordanov.bVNC.RemoteCanvas;
import com.iiordanov.bVNC.RemoteCanvasActivity;
import com.iiordanov.bVNC.input.RemoteKeyboard;
import com.iiordanov.bVNC.protocol.RemoteConnection;
import com.undatech.opaque.SpiceCommunicator;
import com.undatech.opaque.input.RemotePointer;

public final class AdRemotePanel {
    private static final String TAG = "AdRemotePanel";
    private static final String PREFS = "opaquead_panel";

    // Material Icons, 24×24
    private static final String IC_UP = "M7.41,15.41L12,10.83l4.59,4.58L18,14l-6,-6 -6,6z";
    private static final String IC_DOWN = "M7.41,8.59L12,13.17l4.59,-4.58L18,10l-6,6 -6,-6 1.41,-1.41z";
    private static final String IC_LEFT = "M15.41,16.59L10.83,12l4.58,-4.59L14,6l-6,6 6,6 1.41,-1.41z";
    private static final String IC_RIGHT = "M8.59,16.59L13.17,12 8.59,7.41 10,6l6,6 -6,6 -1.41,-1.41z";
    private static final String IC_ENTER = "M19,7v4H5.83l3.58,-3.59L8,6l-6,6 6,6 1.41,-1.41L5.83,13H21V7z";
    private static final String IC_BACKSPACE = "M22,3H7c-0.69,0 -1.23,0.35 -1.59,0.88L0,12l5.41,8.11c0.36,0.53 0.9,0.89 1.59,0.89h15c1.1,0 2,-0.9 2,-2V5c0,-1.1 -0.9,-2 -2,-2zM19,15.59L17.59,17 14,13.41 10.41,17 9,15.59 12.59,12 9,8.41 10.41,7 14,10.59 17.59,7 19,8.41 15.41,12 19,15.59z";
    private static final String IC_PASTE = "M19,2h-4.18C14.4,0.84 13.3,0 12,0c-1.3,0 -2.4,0.84 -2.82,2H5c-1.1,0 -2,0.9 -2,2v16c0,1.1 0.9,2 2,2h14c1.1,0 2,-0.9 2,-2V4c0,-1.1 -0.9,-2 -2,-2zM12,2c0.55,0 1,0.45 1,1s-0.45,1 -1,1 -1,-0.45 -1,-1 0.45,-1 1,-1zM19,20H5V4h2v3h10V4h2v16z";
    private static final String IC_MOUSE = "M13,1.07V9h7c0,-4.08 -3.05,-7.44 -7,-7.93zM4,15c0,4.42 3.58,8 8,8s8,-3.58 8,-8v-4H4v4zM11,1.07C7.05,1.56 4,4.92 4,9h7V1.07z";
    private static final String IC_SELECT = "M10,9h4V6h3l-5,-5 -5,5h3v3zM9,10H6V7l-5,5 5,5v-3h3v-4zM23,12l-5,-5v3h-3v4h3v3l5,-5zM14,15h-4v3H7l5,5 5,-5h-3v-3z";
    private static final String IC_KEYBOARD = "M20,5H4c-1.1,0 -1.99,0.9 -1.99,2L2,17c0,1.1 0.9,2 2,2h16c1.1,0 2,-0.9 2,-2V7c0,-1.1 -0.9,-2 -2,-2zM11,8h2v2h-2V8zM11,11h2v2h-2v-2zM8,8h2v2H8V8zM8,11h2v2H8v-2zM7,13H5v-2h2v2zM7,10H5V8h2v2zM16,17H8v-2h8v2zM16,13h-2v-2h2v2zM16,10h-2V8h2v2zM19,13h-2v-2h2v2zM19,10h-2V8h2v2z";
    private static final String IC_CLOSE = "M19,6.41L17.59,5 12,10.59 6.41,5 5,6.41 10.59,12 5,17.59 6.41,19 12,13.41 17.59,19 19,17.59 13.41,12z";
    private static final String IC_PAD = "M15,7.5V2H9v5.5l3,3 3,-3zM7.5,9H2v6h5.5l3,-3 -3,-3zM9,16.5V22h6v-5.5l-3,-3 -3,3zM16.5,9l-3,3 3,3H22V9h-5.5z";

    private static final int C_CARD = 0xE6202124;
    private static final int C_KEY = 0x33FFFFFF;
    private static final int C_KEY_PRESSED = 0x66FFFFFF;
    private static final int C_ACCENT = 0xFF4C8DF6;
    private static final int C_TEXT = 0xFFFFFFFF;
    private static final int C_DIM = 0xB3FFFFFF;

    private final RemoteCanvasActivity activity;
    private final FrameLayout root;
    private final float dp;
    private final SharedPreferences prefs;

    private View fab;
    private LinearLayout card;
    private TextView ctrlKey, altKey;
    private View mouseKey, selectKey;
    private boolean ctrlOn, altOn;
    private boolean mouseOff;
    private boolean selecting;
    private float lastX, lastY;
    private int selX, selY;

    private AdRemotePanel(RemoteCanvasActivity activity, FrameLayout root) {
        this.activity = activity;
        this.root = root;
        this.dp = activity.getResources().getDisplayMetrics().density;
        this.prefs = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        SpiceCommunicator.adUserScale = prefs.getFloat("fontScale", 1f);
    }

    /** Добавляет пульт поверх экрана сеанса. */
    @Nullable
    public static AdRemotePanel attach(RemoteCanvasActivity activity, @Nullable FrameLayout root) {
        if (root == null) return null;
        try {
            AdRemotePanel p = new AdRemotePanel(activity, root);
            p.build();
            return p;
        } catch (RuntimeException e) {
            Log.e(TAG, "OpaqueAD: panel not attached", e);
            return null;
        }
    }

    // ---------- касания по экрану сеанса: мышь выключена / режим выделения ----------

    /** true — событие обработано пультом и дальше в сеанс не идёт. */
    public boolean interceptTouch(MotionEvent e) {
        if (selecting) {
            handleSelectDrag(e);
            return true;
        }
        return mouseOff;
    }

    private void handleSelectDrag(MotionEvent e) {
        RemotePointer p = pointer();
        RemoteCanvas canvas = activity.getCanvas();
        if (p == null || canvas == null) return;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                lastX = e.getX();
                lastY = e.getY();
                break;
            case MotionEvent.ACTION_MOVE:
                float zoom = Math.max(0.05f, canvas.getZoomFactor());
                selX = clamp(selX + Math.round((e.getX() - lastX) / zoom), canvas.getImageWidth());
                selY = clamp(selY + Math.round((e.getY() - lastY) / zoom), canvas.getImageHeight());
                lastX = e.getX();
                lastY = e.getY();
                p.moveMouseButtonDown(selX, selY, 0);
                p.setX(selX);
                p.setY(selY);
                break;
            default:
                break;
        }
    }

    private static int clamp(int v, int max) {
        return Math.max(0, Math.min(v, Math.max(0, max - 1)));
    }

    // ---------- построение ----------

    private void build() {
        fab = roundButton(IC_PAD, C_ACCENT, 56);
        fab.setContentDescription("Пульт");
        fab.setOnClickListener(v -> setExpanded(true));
        FrameLayout.LayoutParams fl = new FrameLayout.LayoutParams(px(56), px(56), Gravity.BOTTOM | Gravity.END);
        fl.setMargins(px(16), px(16), px(16), px(24));
        root.addView(fab, fl);
        makeDraggable(fab, fab);

        card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(px(10), px(6), px(10), px(10));
        card.setBackground(rounded(C_CARD, 20));
        card.setElevation(px(8));
        card.setClickable(true);

        LinearLayout header = row();
        TextView handle = label("━━", C_DIM, 14);
        handle.setGravity(Gravity.CENTER);
        header.addView(handle, new LinearLayout.LayoutParams(0, px(28), 1f));
        header.addView(textKey("A−", 13, v -> changeFont(1f / 1.15f)), keyLp(44, 28));
        header.addView(textKey("A+", 13, v -> changeFont(1.15f)), keyLp(44, 28));
        header.addView(iconKey(IC_CLOSE, v -> setExpanded(false)), keyLp(40, 28));
        card.addView(header);
        makeDraggable(header, card);

        LinearLayout mods = row();
        mods.addView(textKey("Esc", 14, v -> key(KeyEvent.KEYCODE_ESCAPE)), keyLp(0, 40));
        mods.addView(textKey("Tab", 14, v -> key(KeyEvent.KEYCODE_TAB)), keyLp(0, 40));
        ctrlKey = textKey("Ctrl", 14, v -> { ctrlOn = !ctrlOn; refresh(); });
        mods.addView(ctrlKey, keyLp(0, 40));
        altKey = textKey("Alt", 14, v -> { altOn = !altOn; refresh(); });
        mods.addView(altKey, keyLp(0, 40));
        card.addView(mods);

        card.addView(dpadRow("PgUp", KeyEvent.KEYCODE_PAGE_UP, IC_UP, KeyEvent.KEYCODE_DPAD_UP, "PgDn", KeyEvent.KEYCODE_PAGE_DOWN));
        LinearLayout mid = row();
        mid.addView(repeatIconKey(IC_LEFT, KeyEvent.KEYCODE_DPAD_LEFT), keyLp(0, 52));
        View enter = roundButton(IC_ENTER, C_ACCENT, 52);
        enter.setOnClickListener(v -> key(KeyEvent.KEYCODE_ENTER));
        mid.addView(enter, keyLp(0, 52));
        mid.addView(repeatIconKey(IC_RIGHT, KeyEvent.KEYCODE_DPAD_RIGHT), keyLp(0, 52));
        card.addView(mid);
        card.addView(dpadRow("Home", KeyEvent.KEYCODE_MOVE_HOME, IC_DOWN, KeyEvent.KEYCODE_DPAD_DOWN, "End", KeyEvent.KEYCODE_MOVE_END));

        LinearLayout edit = row();
        edit.addView(repeatIconKey(IC_BACKSPACE, KeyEvent.KEYCODE_DEL), keyLp(0, 40));
        edit.addView(textKey("^C", 14, v -> chord(KeyEvent.KEYCODE_C)), keyLp(0, 40));
        edit.addView(textKey("^D", 14, v -> chord(KeyEvent.KEYCODE_D)), keyLp(0, 40));
        View paste = iconKey(IC_PASTE, v -> paste());
        paste.setOnLongClickListener(v -> { pasteHint(); return true; });
        edit.addView(paste, keyLp(0, 40));
        card.addView(edit);

        LinearLayout tools = row();
        mouseKey = iconKey(IC_MOUSE, v -> { mouseOff = !mouseOff; if (mouseOff) stopSelect(); refresh();
            toast(mouseOff ? "Мышь выключена: касания не идут в консоль" : "Мышь включена"); });
        tools.addView(mouseKey, keyLp(0, 40));
        selectKey = iconKey(IC_SELECT, v -> { if (selecting) stopSelect(); else startSelect(); refresh(); });
        tools.addView(selectKey, keyLp(0, 40));
        tools.addView(iconKey(IC_KEYBOARD, v -> toggleKeyboard()), keyLp(0, 40));
        card.addView(tools);

        FrameLayout.LayoutParams cl = new FrameLayout.LayoutParams(px(260), ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.END);
        cl.setMargins(px(12), px(12), px(12), px(24));
        root.addView(card, cl);
        setExpanded(prefs.getBoolean("expanded", false));
        refresh();
    }

    private LinearLayout dpadRow(String l, int lk, String icon, int ik, String r, int rk) {
        LinearLayout row = row();
        row.addView(textKey(l, 12, v -> key(lk)), keyLp(0, 44));
        row.addView(repeatIconKey(icon, ik), keyLp(0, 44));
        row.addView(textKey(r, 12, v -> key(rk)), keyLp(0, 44));
        return row;
    }

    private void setExpanded(boolean expanded) {
        card.setVisibility(expanded ? View.VISIBLE : View.GONE);
        fab.setVisibility(expanded ? View.GONE : View.VISIBLE);
        prefs.edit().putBoolean("expanded", expanded).apply();
    }

    private void refresh() {
        tint(ctrlKey, ctrlOn);
        tint(altKey, altOn);
        tint(mouseKey, mouseOff);
        tint(selectKey, selecting);
    }

    // ---------- действия ----------

    @Nullable
    private RemoteConnection connection() {
        return activity.getRemoteConnection();
    }

    @Nullable
    private RemoteKeyboard keyboard() {
        RemoteConnection c = connection();
        return c != null ? c.getKeyboard() : null;
    }

    @Nullable
    private RemotePointer pointer() {
        RemoteConnection c = connection();
        return c != null ? c.getPointer() : null;
    }

    private int meta() {
        int m = 0;
        if (ctrlOn) m |= KeyEvent.META_CTRL_ON | KeyEvent.META_CTRL_LEFT_ON;
        if (altOn) m |= KeyEvent.META_ALT_ON | KeyEvent.META_ALT_LEFT_ON;
        return m;
    }

    private void key(int keyCode) {
        send(keyCode, meta());
        if (ctrlOn || altOn) {
            ctrlOn = false;
            altOn = false;
            refresh();
        }
    }

    private void chord(int keyCode) {
        send(keyCode, KeyEvent.META_CTRL_ON | KeyEvent.META_CTRL_LEFT_ON);
    }

    private void send(int keyCode, int metaState) {
        RemoteKeyboard k = keyboard();
        if (k == null) return;
        long now = SystemClock.uptimeMillis();
        k.processLocalKeyEvent(keyCode, new KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0, 0), metaState);
        k.processLocalKeyEvent(keyCode, new KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0, 0), metaState);
    }

    private void paste() {
        ClipboardManager cm = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
        ClipData clip = cm != null ? cm.getPrimaryClip() : null;
        CharSequence text = clip != null && clip.getItemCount() > 0 ? clip.getItemAt(0).coerceToText(activity) : null;
        RemoteKeyboard k = keyboard();
        if (text == null || text.length() == 0 || k == null) {
            toast("Буфер обмена пуст");
            return;
        }
        // Вставка набирает текст; перевод строки в конце убираем — ничего не выполняется само
        String s = text.toString().replace("\r\n", "\n");
        while (s.endsWith("\n")) s = s.substring(0, s.length() - 1);
        k.sendText(s);
    }

    private void pasteHint() {
        toast("Вставка: текст из буфера телефона набирается в консоли, без Enter");
    }

    private void startSelect() {
        RemotePointer p = pointer();
        if (p == null) return;
        mouseOff = false;
        selX = p.getX();
        selY = p.getY();
        p.leftButtonDown(selX, selY, 0);
        selecting = true;
        toast("Выделение: ведите пальцем, затем нажмите значок ещё раз");
    }

    private void stopSelect() {
        if (!selecting) return;
        selecting = false;
        RemotePointer p = pointer();
        if (p != null) p.releaseButton(selX, selY, 0);
    }

    private void toggleKeyboard() {
        InputMethodManager imm = (InputMethodManager) activity.getSystemService(Context.INPUT_METHOD_SERVICE);
        RemoteCanvas canvas = activity.getCanvas();
        if (imm == null || canvas == null) return;
        canvas.requestFocus();
        imm.toggleSoftInput(InputMethodManager.SHOW_FORCED, 0);
    }

    private void changeFont(float factor) {
        float s = Math.max(0.5f, Math.min(3f, SpiceCommunicator.adUserScale * factor));
        SpiceCommunicator.adUserScale = s;
        prefs.edit().putFloat("fontScale", s).apply();
        RemoteConnection c = connection();
        if (c == null) return;
        try {
            c.correctAfterRotation();
        } catch (Exception e) {
            Log.w(TAG, "OpaqueAD: resolution request failed", e);
        }
    }

    private void toast(String s) {
        Toast.makeText(activity, s, Toast.LENGTH_SHORT).show();
    }

    // ---------- оформление ----------

    private int px(float v) {
        return Math.round(v * dp);
    }

    private LinearLayout row() {
        LinearLayout r = new LinearLayout(activity);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        return r;
    }

    private LinearLayout.LayoutParams keyLp(int widthDp, int heightDp) {
        LinearLayout.LayoutParams lp = widthDp == 0
                ? new LinearLayout.LayoutParams(0, px(heightDp), 1f)
                : new LinearLayout.LayoutParams(px(widthDp), px(heightDp));
        lp.setMargins(px(3), px(3), px(3), px(3));
        return lp;
    }

    private GradientDrawable rounded(int color, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(radiusDp * dp);
        return g;
    }

    private Drawable keyBackground(int color, float radiusDp) {
        return new RippleDrawable(ColorStateList.valueOf(C_KEY_PRESSED), rounded(color, radiusDp), rounded(Color.WHITE, radiusDp));
    }

    private TextView label(String text, int color, int sp) {
        TextView t = new TextView(activity);
        t.setText(text);
        t.setTextColor(color);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        return t;
    }

    private TextView textKey(String text, int sp, View.OnClickListener click) {
        TextView t = label(text, C_TEXT, sp);
        t.setGravity(Gravity.CENTER);
        t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        t.setBackground(keyBackground(C_KEY, 12));
        t.setOnClickListener(click);
        return t;
    }

    private View iconKey(String path, View.OnClickListener click) {
        View v = new View(activity);
        v.setBackground(new LayerIcon(keyBackground(C_KEY, 12), path, C_TEXT, px(22)));
        v.setOnClickListener(click);
        return v;
    }

    private View roundButton(String path, int color, int sizeDp) {
        View v = new View(activity);
        v.setBackground(new LayerIcon(keyBackground(color, sizeDp / 2f), path, C_TEXT, px(sizeDp * 0.5f)));
        v.setElevation(px(6));
        return v;
    }

    /** Клавиша с автоповтором при удержании (стрелки, ⌫). */
    @SuppressLint("ClickableViewAccessibility")
    private View repeatIconKey(String path, int keyCode) {
        View v = iconKey(path, null);
        final Runnable[] repeat = new Runnable[1];
        repeat[0] = () -> {
            key(keyCode);
            v.postDelayed(repeat[0], 70);
        };
        v.setOnTouchListener((view, e) -> {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    view.setPressed(true);
                    key(keyCode);
                    view.postDelayed(repeat[0], 400);
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    view.setPressed(false);
                    view.removeCallbacks(repeat[0]);
                    return true;
                default:
                    return true;
            }
        });
        return v;
    }

    private void tint(@Nullable View v, boolean active) {
        if (v == null) return;
        v.setBackground(v instanceof TextView ? keyBackground(active ? C_ACCENT : C_KEY, 12)
                : retint(v.getBackground(), active));
    }

    private Drawable retint(Drawable d, boolean active) {
        if (d instanceof LayerIcon) {
            LayerIcon li = (LayerIcon) d;
            return new LayerIcon(keyBackground(active ? C_ACCENT : C_KEY, 12), li.pathData, C_TEXT, li.iconPx);
        }
        return d;
    }

    /** Перетаскивание: handle — за что тянуть, target — что двигать. */
    @SuppressLint("ClickableViewAccessibility")
    private void makeDraggable(View handle, View target) {
        final float[] start = new float[4];
        final boolean[] moved = new boolean[1];
        handle.setOnTouchListener((v, e) -> {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    start[0] = e.getRawX();
                    start[1] = e.getRawY();
                    start[2] = target.getTranslationX();
                    start[3] = target.getTranslationY();
                    moved[0] = false;
                    return true;
                case MotionEvent.ACTION_MOVE:
                    float dx = e.getRawX() - start[0], dy = e.getRawY() - start[1];
                    if (Math.abs(dx) + Math.abs(dy) > px(6)) moved[0] = true;
                    target.setTranslationX(start[2] + dx);
                    target.setTranslationY(start[3] + dy);
                    return true;
                case MotionEvent.ACTION_UP:
                    if (!moved[0]) v.performClick();
                    return true;
                default:
                    return true;
            }
        });
    }

    /** Фон клавиши с иконкой по центру. */
    private static final class LayerIcon extends Drawable implements Drawable.Callback {
        final Drawable background;
        final String pathData;
        final int iconPx;
        private final Path path;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path scaled = new Path();
        private final Matrix matrix = new Matrix();

        LayerIcon(Drawable background, String pathData, int color, int iconPx) {
            this.background = background;
            this.pathData = pathData;
            this.iconPx = iconPx;
            this.path = PathParser.createPathFromPathData(pathData);
            background.setCallback(this);
            paint.setColor(color);
            paint.setStyle(Paint.Style.FILL);
        }

        @Override
        protected void onBoundsChange(@NonNull android.graphics.Rect bounds) {
            background.setBounds(bounds);
            float s = iconPx / 24f;
            matrix.setScale(s, s);
            matrix.postTranslate(bounds.centerX() - iconPx / 2f, bounds.centerY() - iconPx / 2f);
            scaled.reset();
            path.transform(matrix, scaled);
        }

        @Override
        public boolean isStateful() {
            return background.isStateful();
        }

        @Override
        protected boolean onStateChange(@NonNull int[] state) {
            boolean changed = background.setState(state);
            if (changed) invalidateSelf();
            return changed;
        }

        @Override
        public void jumpToCurrentState() {
            background.jumpToCurrentState();
        }

        @Override
        public void setHotspot(float x, float y) {
            background.setHotspot(x, y);
        }

        @Override
        public void invalidateDrawable(@NonNull Drawable who) {
            invalidateSelf();
        }

        @Override
        public void scheduleDrawable(@NonNull Drawable who, @NonNull Runnable what, long when) {
            scheduleSelf(what, when);
        }

        @Override
        public void unscheduleDrawable(@NonNull Drawable who, @NonNull Runnable what) {
            unscheduleSelf(what);
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            background.draw(canvas);
            canvas.drawPath(scaled, paint);
        }

        @Override
        public void setAlpha(int alpha) {
            paint.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(@Nullable ColorFilter colorFilter) {
            paint.setColorFilter(colorFilter);
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }
}
