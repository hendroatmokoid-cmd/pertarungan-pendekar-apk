package com.hendroatmoko.pertarunganpendekar;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Clean native Android drawable & widget builder for authentic dark-obsidian & imperial-gold mobile UI.
 */
public final class NativeUiHelper {

    public static int dp(Context ctx, float v) {
        return Math.round(v * ctx.getResources().getDisplayMetrics().density);
    }

    public static GradientDrawable roundBox(Context ctx, int fillColor, int strokeColor, float strokeDp, float radiusDp) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fillColor);
        gd.setCornerRadius(dp(ctx, radiusDp));
        if (strokeDp > 0) gd.setStroke(dp(ctx, strokeDp), strokeColor);
        return gd;
    }

    public static GradientDrawable gradBox(Context ctx, int topColor, int botColor, int strokeColor, float strokeDp, float radiusDp) {
        GradientDrawable gd = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{topColor, botColor});
        gd.setCornerRadius(dp(ctx, radiusDp));
        if (strokeDp > 0) gd.setStroke(dp(ctx, strokeDp), strokeColor);
        return gd;
    }

    public static TextView makeLabel(Context ctx, String text, float sp, int color, boolean bold) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        tv.setTextColor(color);
        if (bold) tv.setTypeface(Typeface.DEFAULT_BOLD);
        return tv;
    }

    public static TextView makeGoldBtn(Context ctx, String text, float sp, View.OnClickListener onClick) {
        TextView b = makeLabel(ctx, text, sp, 0xFF0F172A, true);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(ctx, 14), dp(ctx, 8), dp(ctx, 14), dp(ctx, 8));
        b.setBackground(gradBox(ctx, 0xFFFEF08A, 0xFFEAB308, 0xFFFFFFFF, 1.5f, 10));
        b.setOnClickListener(onClick);
        return b;
    }

    public static TextView makeDarkBtn(Context ctx, String text, float sp, int borderColor, View.OnClickListener onClick) {
        TextView b = makeLabel(ctx, text, sp, 0xFFE2E8F0, true);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(ctx, 10), dp(ctx, 6), dp(ctx, 10), dp(ctx, 6));
        b.setBackground(roundBox(ctx, 0xFF14223D, borderColor, 1.2f, 8));
        b.setOnClickListener(onClick);
        return b;
    }

    public static TextView makeToggleBtn(Context ctx, boolean on, String onTxt, String offTxt, View.OnClickListener onClick) {
        TextView b = makeLabel(ctx, on ? onTxt : offTxt, 11f, on ? Color.WHITE : 0xFF94A3B8, true);
        b.setGravity(Gravity.CENTER);
        b.setMinWidth(dp(ctx, 64));
        b.setPadding(dp(ctx, 10), dp(ctx, 5), dp(ctx, 10), dp(ctx, 5));
        b.setBackground(roundBox(ctx, on ? 0xFF15803D : 0xFF1E293B, on ? 0xFF4ADE80 : 0xFF64748B, 1.3f, 8));
        b.setOnClickListener(onClick);
        return b;
    }

    public static LinearLayout row(Context ctx) {
        LinearLayout ll = new LinearLayout(ctx);
        ll.setOrientation(LinearLayout.HORIZONTAL);
        ll.setGravity(Gravity.CENTER_VERTICAL);
        return ll;
    }

    public static LinearLayout col(Context ctx) {
        LinearLayout ll = new LinearLayout(ctx);
        ll.setOrientation(LinearLayout.VERTICAL);
        return ll;
    }

    public static LinearLayout.LayoutParams lp(int w, int h, float weight) {
        return new LinearLayout.LayoutParams(w, h, weight);
    }
}
