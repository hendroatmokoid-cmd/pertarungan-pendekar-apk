package com.hendroatmoko.pertarunganpendekar;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;

/**
 * ZERO-ALLOCATION AAA Imperial Wuxia HP & Mana/Chi Bar Renderer for Native Android GPU Canvas!
 * All LinearGradients & Glow Bitmaps are pre-baked and reused via Matrix transforms:
 *  - ZERO `new LinearGradient` / `new RadialGradient` / `new float[]` allocations per frame!
 *  - Smooth fighting-game delayed damage trail ("ghost bar")
 *  - Flowing plasma shimmer wave across 8 angled martial-arts segments
 *  - Dynamic Emerald -> Imperial Gold -> Heartbeat Crimson color shift
 *  - Pulsing Faceted Crystal Heart & Sapphire Spirit Diamond + 4-point starlight glints!
 */
public final class WuxiaBarRenderer {

    private final Paint fillP = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokeP = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textP = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowBmpP = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Path tmpPath = new Path();
    private final Path chanPath = new Path();
    private final Path energyPath = new Path();
    private final RectF glowDst = new RectF();
    private final Matrix shimmerMat = new Matrix();

    // Pre-baked 64x64 radial glow textures (ZERO per-frame RadialGradient allocation!)
    private final Bitmap glowGold;
    private final Bitmap glowGreen;
    private final Bitmap glowRed;
    private final Bitmap glowCyan;
    private final Bitmap glowWhite;

    // Cached bar-height-dependent Shaders (rebuilt ONLY if screen/bar height changes!)
    private static final class BarShaders {
        float cachedH = -1f, cachedW = -1f;
        LinearGradient frameGrad, medGrad, cavGrad, glassGrad, shimmerGrad, trailGrad, shieldGrad;
        LinearGradient eCrit, eMid, eHigh, eFull, eEmpty;
    }
    private final BarShaders hpSh = new BarShaders();
    private final BarShaders mpSh = new BarShaders();

    public WuxiaBarRenderer() {
        strokeP.setStyle(Paint.Style.STROKE);
        textP.setTextAlign(Paint.Align.CENTER);
        textP.setFakeBoldText(true);
        glowGold  = makeGlowBitmap(0xFFFACC15);
        glowGreen = makeGlowBitmap(0xFF4AF28A);
        glowRed   = makeGlowBitmap(0xFFFF482A);
        glowCyan  = makeGlowBitmap(0xFF38D6FF);
        glowWhite = makeGlowBitmap(0xFFFFFFFF);
    }

    public static Bitmap makeGlowBitmap(int rgb) {
        Bitmap b = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888);
        Canvas gc = new Canvas(b);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        int c0 = Color.argb(255, Color.red(rgb), Color.green(rgb), Color.blue(rgb));
        int c1 = Color.argb(0, Color.red(rgb), Color.green(rgb), Color.blue(rgb));
        p.setShader(new RadialGradient(32f, 32f, 32f, c0, c1, Shader.TileMode.CLAMP));
        gc.drawCircle(32f, 32f, 32f, p);
        return b;
    }

    private void ensureShaders(BarShaders s, boolean isHp, float w, float h) {
        if (Math.abs(s.cachedH - h) < 0.5f && Math.abs(s.cachedW - w) < 2f) return;
        s.cachedH = h;
        s.cachedW = w;

        float barT = h * 0.14f, barB = h - barT;
        float pad = Math.max(2.6f, h * 0.12f);
        float chT = barT + pad, chB = barB - pad, chH = Math.max(4f, chB - chT);
        float medR = h * 0.54f, medCx = medR * 0.98f, cy = h * 0.5f;

        if (isHp) {
            s.frameGrad = new LinearGradient(0, barT, 0, barB,
                    new int[]{0xFFFEE88A, 0xFFD99A2A, 0xFF54310E, 0xFFD99A2A, 0xFFFEE88A},
                    new float[]{0f, 0.24f, 0.52f, 0.80f, 1f}, Shader.TileMode.CLAMP);
            s.medGrad = new LinearGradient(medCx - medR, cy - medR, medCx + medR, cy + medR,
                    new int[]{0xFFFFF4B8, 0xFFFEE88A, 0xFFD99A2A, 0xFF54310E},
                    new float[]{0f, 0.25f, 0.65f, 1f}, Shader.TileMode.CLAMP);
            s.cavGrad = new LinearGradient(0, chT, 0, chB, 0xFF210A14, 0xFF0B0408, Shader.TileMode.CLAMP);
            s.eEmpty = new LinearGradient(0, chT, 0, chB, 0xFF76707A, 0xFF342E38, Shader.TileMode.CLAMP);
            s.eCrit  = new LinearGradient(0, chT, 0, chB,
                    new int[]{0xFFFFC66C, 0xFFF23024, 0xFFF23024, 0xFF9E0E18},
                    new float[]{0f, 0.28f, 0.72f, 1f}, Shader.TileMode.CLAMP);
            s.eMid   = new LinearGradient(0, chT, 0, chB,
                    new int[]{0xFFFFF698, 0xFFF5AE10, 0xFFF5AE10, 0xFFB05606},
                    new float[]{0f, 0.28f, 0.72f, 1f}, Shader.TileMode.CLAMP);
            s.eHigh  = new LinearGradient(0, chT, 0, chB,
                    new int[]{0xFFB6FFD0, 0xFF16D46C, 0xFF16D46C, 0xFF06763C},
                    new float[]{0f, 0.28f, 0.72f, 1f}, Shader.TileMode.CLAMP);
            s.eFull  = new LinearGradient(0, chT, 0, chB,
                    new int[]{0xFFF0FFBA, 0xFF2AF080, 0xFF2AF080, 0xFF06763C},
                    new float[]{0f, 0.28f, 0.72f, 1f}, Shader.TileMode.CLAMP);
            s.trailGrad  = new LinearGradient(0, chT, 0, chB, 0xFFFFF0C2, 0xFFEA580C, Shader.TileMode.CLAMP);
            s.shieldGrad = new LinearGradient(0, chT, 0, chB, 0xD0E0F2FE, 0xA038BDF8, Shader.TileMode.CLAMP);
        } else {
            s.frameGrad = new LinearGradient(0, barT, 0, barB,
                    new int[]{0xFFE2F2FF, 0xFF7098C6, 0xFF1C2D4C, 0xFF7098C6, 0xFFE2F2FF},
                    new float[]{0f, 0.24f, 0.52f, 0.80f, 1f}, Shader.TileMode.CLAMP);
            s.medGrad = new LinearGradient(medCx - medR, cy - medR, medCx + medR, cy + medR,
                    new int[]{0xFFFDE073, 0xFFE2F2FF, 0xFF7098C6, 0xFF1C2D4C},
                    new float[]{0f, 0.25f, 0.65f, 1f}, Shader.TileMode.CLAMP);
            s.cavGrad = new LinearGradient(0, chT, 0, chB, 0xFF081228, 0xFF030714, Shader.TileMode.CLAMP);
            s.eEmpty = new LinearGradient(0, chT, 0, chB, 0xFF667894, 0xFF1E2A3F, Shader.TileMode.CLAMP);
            s.eHigh  = new LinearGradient(0, chT, 0, chB,
                    new int[]{0xFFC4F8FF, 0xFF16B8FF, 0xFF16B8FF, 0xFF0E42BC},
                    new float[]{0f, 0.28f, 0.72f, 1f}, Shader.TileMode.CLAMP);
            s.eFull  = new LinearGradient(0, chT, 0, chB,
                    new int[]{0xFFF2FEFF, 0xFF38E0FF, 0xFF38E0FF, 0xFF205CF0},
                    new float[]{0f, 0.28f, 0.72f, 1f}, Shader.TileMode.CLAMP);
        }

        s.glassGrad = new LinearGradient(0, chT, 0, chT + chH * 0.42f, 0x99FFFFFF, 0x08FFFFFF, Shader.TileMode.CLAMP);
        float sw = Math.max(24f, w * 0.24f);
        s.shimmerGrad = new LinearGradient(-sw, chT, sw, chB,
                new int[]{0x00FFFFFF, 0x55FFFFFF, 0x00FFFFFF},
                new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP);
    }

    public void drawHpBar(Canvas c, float x, float y, float w, float h,
                          float hpFrac, float delayedFrac, float shieldFrac,
                          boolean mirrored, float time, String label) {
        drawBar(c, x, y, w, h, true, hpFrac, delayedFrac, shieldFrac, mirrored, time, label, false);
    }

    public void drawManaBar(Canvas c, float x, float y, float w, float h,
                            float manaFrac, boolean ultReady,
                            boolean mirrored, float time, String label) {
        drawBar(c, x, y, w, h, false, manaFrac, manaFrac, 0f, mirrored, time, label, ultReady);
    }

    private void drawBar(Canvas c, float x, float y, float w, float h,
                         boolean isHp, float frac, float delayedFrac, float shieldFrac,
                         boolean mirrored, float t, String label, boolean ultReady) {
        frac = clamp01(frac);
        delayedFrac = Math.max(frac, clamp01(delayedFrac));
        shieldFrac = clamp01(shieldFrac);
        boolean isFull = frac >= 0.995f;
        boolean isCritical = isHp && frac > 0f && frac <= 0.28f;
        float pulse = 0.5f + 0.5f * (float) Math.sin(t * (isCritical ? 11f : 4.2f));

        BarShaders sh = isHp ? hpSh : mpSh;
        ensureShaders(sh, isHp, w, h);

        c.save();
        c.translate(x, y);
        if (mirrored) {
            c.translate(w, 0);
            c.scale(-1f, 1f);
        }

        float cy = h * 0.5f;
        float medR = h * 0.54f;
        float medCx = medR * 0.98f;
        float barL = medCx + medR * 0.36f;
        float barR = w - h * 0.38f;
        float tipX = w - 2f;
        float barT = h * 0.14f;
        float barB = h - barT;

        int trim = isHp ? 0xFFFFF4B8 : 0xFFFDE073;
        int fMid = isHp ? 0xFFD99A2A : 0xFF7098C6;
        int cavBot = isHp ? 0xFF0B0408 : 0xFF030714;

        // Pick cached energy shader & pre-baked glow bitmap (ZERO allocations!)
        LinearGradient eGrad;
        Bitmap gBmp;
        int eHi, eMid, eDark;
        if (isHp) {
            if (frac <= 0.001f) {
                eGrad = sh.eEmpty; gBmp = null; eHi = 0xFF76707A; eMid = 0xFF524C56; eDark = 0xFF342E38;
            } else if (frac <= 0.28f) {
                eGrad = sh.eCrit; gBmp = glowRed; eHi = 0xFFFFC66C; eMid = 0xFFF23024; eDark = 0xFF9E0E18;
            } else if (frac <= 0.55f) {
                eGrad = sh.eMid; gBmp = glowGold; eHi = 0xFFFFF698; eMid = 0xFFF5AE10; eDark = 0xFFB05606;
            } else {
                eGrad = isFull ? sh.eFull : sh.eHigh; gBmp = glowGreen;
                eHi = isFull ? 0xFFF0FFBA : 0xFFB6FFD0; eMid = isFull ? 0xFF2AF080 : 0xFF16D46C; eDark = 0xFF06763C;
            }
        } else {
            if (frac <= 0.001f) {
                eGrad = sh.eEmpty; gBmp = null; eHi = 0xFF667894; eMid = 0xFF3C4C68; eDark = 0xFF1E2A3F;
            } else if (ultReady || isFull) {
                eGrad = sh.eFull; gBmp = glowCyan; eHi = 0xFFF2FEFF; eMid = 0xFF38E0FF; eDark = 0xFF205CF0;
            } else {
                eGrad = sh.eHigh; gBmp = glowCyan; eHi = 0xFFC4F8FF; eMid = 0xFF16B8FF; eDark = 0xFF0E42BC;
            }
        }

        // 0) Outer Overcharge / Critical Pulse Glow
        if (gBmp != null && (isFull || ultReady || isCritical)) {
            int gAlpha = isCritical ? (int) (75 + 75 * pulse) : (int) (45 + 45 * pulse);
            drawCachedGlow(c, gBmp, w * 0.52f, cy, w * 0.48f, h * 0.72f, gAlpha);
        }

        // 1) Outer Sculpted Wuxia Frame
        tmpPath.reset();
        tmpPath.moveTo(barL - 4, barT);
        tmpPath.lineTo(barR, barT);
        tmpPath.lineTo(tipX, cy);
        tmpPath.lineTo(barR, barB);
        tmpPath.lineTo(barL - 4, barB);
        tmpPath.close();

        fillP.setShader(null);
        fillP.setColor(0x88000000);
        c.save(); c.translate(0, 2.5f); c.drawPath(tmpPath, fillP); c.restore();

        fillP.setShader(sh.frameGrad);
        c.drawPath(tmpPath, fillP);
        fillP.setShader(null);

        strokeP.setColor(0xEE140C08); strokeP.setStrokeWidth(Math.max(1.8f, h * 0.08f));
        c.drawPath(tmpPath, strokeP);
        strokeP.setColor(trim); strokeP.setStrokeWidth(Math.max(1.0f, h * 0.04f));
        c.drawPath(tmpPath, strokeP);

        // 2) Inner Recessed Energy Channel
        float pad = Math.max(2.6f, h * 0.12f);
        float chL = barL + pad * 0.4f, chR = barR - pad * 0.4f, chTip = tipX - pad * 1.4f;
        float chT = barT + pad, chB = barB - pad;
        float chH = Math.max(4f, chB - chT), chW = Math.max(8f, chTip - chL);

        chanPath.reset();
        chanPath.moveTo(chL, chT);
        chanPath.lineTo(chR, chT);
        chanPath.lineTo(chTip, cy);
        chanPath.lineTo(chR, chB);
        chanPath.lineTo(chL, chB);
        chanPath.close();

        fillP.setShader(sh.cavGrad);
        c.drawPath(chanPath, fillP);
        fillP.setShader(null);

        c.save();
        c.clipPath(chanPath);
        float slant = chH * 0.28f;

        // 2a) Delayed Damage Trail ("Ghost Bar")
        if (isHp && delayedFrac > frac + 0.005f) {
            float dEnd = chL + chW * delayedFrac;
            energyPath.reset();
            energyPath.moveTo(chL - 4, chT);
            energyPath.lineTo(dEnd + slant * 0.5f, chT);
            energyPath.lineTo(dEnd - slant * 0.5f, chB);
            energyPath.lineTo(chL - 4, chB);
            energyPath.close();
            fillP.setShader(sh.trailGrad);
            c.drawPath(energyPath, fillP);
            fillP.setShader(null);
        }

        // 2b) Active Glowing Plasma Energy Bar + Animated Shimmer Wave (via Matrix!)
        if (frac > 0.002f) {
            float fillEnd = chL + chW * frac;
            energyPath.reset();
            energyPath.moveTo(chL - 4, chT);
            energyPath.lineTo(fillEnd + (isFull ? 10f : slant * 0.5f), chT);
            energyPath.lineTo(fillEnd + (isFull ? 10f : -slant * 0.5f), chB);
            energyPath.lineTo(chL - 4, chB);
            energyPath.close();

            fillP.setShader(eGrad);
            c.drawPath(energyPath, fillP);

            // Animated flowing shimmer wave (ZERO allocation via Matrix!)
            float waveX = chL + (((t * (isHp ? 0.55f : 0.85f)) % 1.45f) - 0.25f) * chW;
            shimmerMat.setTranslate(waveX, 0f);
            sh.shimmerGrad.setLocalMatrix(shimmerMat);
            fillP.setShader(sh.shimmerGrad);
            c.drawPath(energyPath, fillP);

            // Glossy top glass specular ribbon
            fillP.setShader(sh.glassGrad);
            c.drawRect(chL, chT, fillEnd + slant, chT + chH * 0.40f, fillP);
            fillP.setShader(null);

            // Plasma core line
            strokeP.setColor(isFull || ultReady ? 0xB8FFFFFF : 0x66FFFFFF);
            strokeP.setStrokeWidth(Math.max(1.2f, chH * 0.13f));
            c.drawLine(chL, cy - chH * 0.06f, fillEnd - 2, cy - chH * 0.06f, strokeP);

            // Razor-sharp white leading edge
            if (!isFull) {
                strokeP.setColor(0xF0FFFFFF);
                strokeP.setStrokeWidth(Math.max(1.8f, chH * 0.14f));
                c.drawLine(fillEnd + slant * 0.5f - 1, chT, fillEnd - slant * 0.5f - 1, chB, strokeP);
            }
        }

        // 2c) Shield Bar Overlay
        if (isHp && shieldFrac > 0.005f) {
            float shW = chW * Math.min(1f, shieldFrac);
            fillP.setShader(sh.shieldGrad);
            c.drawRect(chL, chT + chH * 0.14f, chL + shW, chB - chH * 0.14f, fillP);
            fillP.setShader(null);
            strokeP.setColor(0xEEFFFFFF); strokeP.setStrokeWidth(1.5f);
            c.drawLine(chL + shW, chT, chL + shW, chB, strokeP);
        }

        // 2d) 8 Angled Martial-Arts Segments
        float cellW = chW / 8f;
        for (int i = 1; i < 8; i++) {
            float sx = chL + i * cellW;
            strokeP.setColor(0x7508060A); strokeP.setStrokeWidth(Math.max(1.3f, chH * 0.10f));
            c.drawLine(sx + slant * 0.5f, chT - 1, sx - slant * 0.5f, chB + 1, strokeP);
        }

        strokeP.setColor(0x70000000); strokeP.setStrokeWidth(2.2f);
        c.drawLine(chL, chT + 1, chTip, chT + 1, strokeP);
        c.restore();

        // 3) Golden Filigree Notches
        float d1 = barL + (barR - barL) * 0.34f;
        float d2 = barL + (barR - barL) * 0.68f;
        fillP.setColor(trim);
        drawDiamond(c, d1, barT, 4.8f, 3f); drawDiamond(c, d1, barB, 4.8f, 3f);
        drawDiamond(c, d2, barT, 4.8f, 3f); drawDiamond(c, d2, barB, 4.8f, 3f);

        // 4) Sculpted Octagonal Medallion + Faceted Crystal Emblem
        drawOctagon(tmpPath, medCx, cy, medR * 1.04f);
        fillP.setShader(sh.medGrad);
        c.drawPath(tmpPath, fillP);
        fillP.setShader(null);
        strokeP.setColor(0xEE140C08); strokeP.setStrokeWidth(Math.max(1.8f, h * 0.08f));
        c.drawPath(tmpPath, strokeP);

        drawOctagon(tmpPath, medCx, cy, medR * 0.76f);
        fillP.setColor(cavBot);
        c.drawPath(tmpPath, fillP);
        strokeP.setColor(isFull || ultReady ? eHi : fMid); strokeP.setStrokeWidth(1.3f);
        c.drawPath(tmpPath, strokeP);

        float gemScale = medR * (isCritical ? (0.48f + 0.08f * pulse) : 0.48f);
        if (gBmp != null && frac > 0.01f) {
            drawCachedGlow(c, gBmp, medCx, cy, medR * 0.92f, medR * 0.92f, (int) (80 + 90 * pulse));
        }
        if (isHp) drawFacetedHeart(c, medCx, cy + 1f, gemScale, eHi, eMid, eDark);
        else drawFacetedDiamond(c, medCx, cy, gemScale * 1.05f, eHi, eMid, eDark, pulse);

        // 5) Animated Sparkling 4-Point Starlight Glints at 100% / Ulti Ready
        if (isFull || ultReady) {
            float sp1 = 0.55f + 0.45f * (float) Math.sin(t * 5.2f);
            float sp2 = 0.55f + 0.45f * (float) Math.sin(t * 5.2f + 2.1f);
            drawStarGlint(c, medCx - medR * 0.42f, cy - medR * 0.52f, h * 0.25f * sp1, glowGold);
            drawStarGlint(c, barR - 4f, barT + 2f, h * 0.27f * sp2, gBmp != null ? gBmp : glowWhite);
        }

        // 6) Crisp Outlined Label Text
        if (label != null && !label.isEmpty()) {
            c.restore();
            c.save();
            c.translate(x, y);
            float tx = mirrored ? (w * 0.43f) : (w * 0.57f);
            textP.setTextSize(Math.max(10f, h * 0.44f));
            float ty = cy + textP.getTextSize() * 0.35f;
            textP.setStyle(Paint.Style.STROKE);
            textP.setStrokeWidth(Math.max(2.4f, h * 0.10f));
            textP.setColor(0xDD000000);
            c.drawText(label, tx, ty, textP);
            textP.setStyle(Paint.Style.FILL);
            textP.setColor(0xFFFFFFFF);
            c.drawText(label, tx, ty, textP);
        }
        c.restore();
    }

    private void drawCachedGlow(Canvas c, Bitmap glow, float cx, float cy, float rx, float ry, int alpha) {
        if (glow == null || alpha <= 4) return;
        glowBmpP.setAlpha(Math.min(255, alpha));
        glowDst.set(cx - rx, cy - ry, cx + rx, cy + ry);
        c.drawBitmap(glow, null, glowDst, glowBmpP);
    }

    private void drawOctagon(Path p, float cx, float cy, float r) {
        p.reset();
        float k = r * 0.44f;
        p.moveTo(cx, cy - r);
        p.lineTo(cx + r - k * 0.45f, cy - r + k);
        p.lineTo(cx + r, cy);
        p.lineTo(cx + r - k * 0.45f, cy + r - k);
        p.lineTo(cx, cy + r);
        p.lineTo(cx - r + k * 0.45f, cy + r - k);
        p.lineTo(cx - r, cy);
        p.lineTo(cx - r + k * 0.45f, cy - r + k);
        p.close();
    }

    private void drawFacetedHeart(Canvas c, float cx, float cy, float s, int hi, int mid, int dark) {
        tmpPath.reset();
        tmpPath.moveTo(cx, cy + s * 0.92f);
        tmpPath.cubicTo(cx - s * 1.25f, cy + s * 0.15f, cx - s * 1.15f, cy - s * 0.95f, cx, cy - s * 0.34f);
        tmpPath.cubicTo(cx + s * 1.15f, cy - s * 0.95f, cx + s * 1.25f, cy + s * 0.15f, cx, cy + s * 0.92f);
        tmpPath.close();

        fillP.setColor(mid);
        c.drawPath(tmpPath, fillP);
        // Upper crystal specular highlight (zero LinearGradient alloc!)
        fillP.setColor(hi);
        c.drawCircle(cx - s * 0.28f, cy - s * 0.20f, s * 0.32f, fillP);
        fillP.setColor(0xC0FFFFFF);
        c.drawCircle(cx - s * 0.34f, cy - s * 0.28f, s * 0.16f, fillP);
        strokeP.setColor(dark); strokeP.setStrokeWidth(Math.max(1f, s * 0.10f));
        c.drawPath(tmpPath, strokeP);
    }

    private void drawFacetedDiamond(Canvas c, float cx, float cy, float s, int hi, int mid, int dark, float pulse) {
        float lx = cx - s * 0.72f, rx = cx + s * 0.72f, ty = cy - s * 1.05f, by = cy + s * 1.05f;
        drawTri(c, cx, ty, lx, cy, cx, cy, hi);
        drawTri(c, cx, ty, rx, cy, cx, cy, mid);
        drawTri(c, lx, cy, cx, by, cx, cy, mid);
        drawTri(c, rx, cy, cx, by, cx, cy, dark);
        fillP.setColor(Color.argb((int) (130 + 95 * pulse), 235, 252, 255));
        drawDiamond(c, cx, cy, s * 0.34f, s * 0.52f);
        strokeP.setColor(hi); strokeP.setStrokeWidth(Math.max(1f, s * 0.09f));
        tmpPath.reset(); tmpPath.moveTo(cx, ty); tmpPath.lineTo(rx, cy); tmpPath.lineTo(cx, by); tmpPath.lineTo(lx, cy); tmpPath.close();
        c.drawPath(tmpPath, strokeP);
    }

    private void drawTri(Canvas c, float x1, float y1, float x2, float y2, float x3, float y3, int col) {
        tmpPath.reset(); tmpPath.moveTo(x1, y1); tmpPath.lineTo(x2, y2); tmpPath.lineTo(x3, y3); tmpPath.close();
        fillP.setColor(col); c.drawPath(tmpPath, fillP);
    }

    private void drawDiamond(Canvas c, float cx, float cy, float rx, float ry) {
        tmpPath.reset();
        tmpPath.moveTo(cx, cy - ry); tmpPath.lineTo(cx + rx, cy);
        tmpPath.lineTo(cx, cy + ry); tmpPath.lineTo(cx - rx, cy);
        tmpPath.close();
        c.drawPath(tmpPath, fillP);
    }

    private void drawStarGlint(Canvas c, float cx, float cy, float r, Bitmap halo) {
        if (r < 2f) return;
        drawCachedGlow(c, halo, cx, cy, r * 1.2f, r * 1.2f, 185);
        float ri = r * 0.18f;
        tmpPath.reset();
        tmpPath.moveTo(cx, cy - r); tmpPath.lineTo(cx + ri, cy - ri);
        tmpPath.lineTo(cx + r, cy); tmpPath.lineTo(cx + ri, cy + ri);
        tmpPath.lineTo(cx, cy + r); tmpPath.lineTo(cx - ri, cy + ri);
        tmpPath.lineTo(cx - r, cy); tmpPath.lineTo(cx - ri, cy - ri);
        tmpPath.close();
        fillP.setColor(0xFFFFFFFF);
        c.drawPath(tmpPath, fillP);
    }

    private static float clamp01(float v) { return Math.max(0f, Math.min(1f, v)); }
}
