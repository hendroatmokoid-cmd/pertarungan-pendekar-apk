package com.hendroatmoko.pertarunganpendekar;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;

/**
 * 100% Code-Rendered AAA Imperial Wuxia HP & Mana/Chi Bars for Native Android Canvas.
 * Features live animations that surpass static spritesheets:
 *  - Dynamic HP color shift (Emerald -> Imperial Gold -> Heartbeat Crimson)
 *  - Smooth fighting-game delayed damage trail ("ghost bar")
 *  - Animated flowing plasma sheen across 8 angled martial-arts energy segments
 *  - Pulsing faceted Crystal Heart (HP) & Faceted Sapphire Spirit Diamond (Mana)
 *  - Translucent Cyan Shield bar & animated 4-point starlight sparkles at 100% / Ulti Ready!
 */
public final class WuxiaBarRenderer {

    private final Paint fillP = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokeP = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textP = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path tmpPath = new Path();
    private final Path chanPath = new Path();
    private final Path energyPath = new Path();

    public WuxiaBarRenderer() {
        strokeP.setStyle(Paint.Style.STROKE);
        textP.setTextAlign(Paint.Align.CENTER);
        textP.setFakeBoldText(true);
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
        float barH = barB - barT;

        // Frame metallic palette
        int fLight = isHp ? 0xFFFEE88A : 0xFFE2F2FF;
        int fMid   = isHp ? 0xFFD99A2A : 0xFF7098C6;
        int fDark  = isHp ? 0xFF54310E : 0xFF1C2D4C;
        int trim   = isHp ? 0xFFFFF4B8 : 0xFFFDE073;
        int cavTop = isHp ? 0xFF210A14 : 0xFF081228;
        int cavBot = isHp ? 0xFF0B0408 : 0xFF030714;

        // Dynamic energy palette
        int eHi, eMid, eDark, glowCol;
        if (isHp) {
            if (frac <= 0.001f) {
                eHi = 0xFF76707A; eMid = 0xFF524C56; eDark = 0xFF342E38; glowCol = 0x00000000;
            } else if (frac <= 0.28f) {
                // Critical Molten Crimson-Orange!
                eHi = 0xFFFFC66C; eMid = 0xFFF23024; eDark = 0xFF9E0E18; glowCol = 0xFFFF482A;
            } else if (frac <= 0.55f) {
                // Imperial Amber-Gold!
                eHi = 0xFFFFF698; eMid = 0xFFF5AE10; eDark = 0xFFB05606; glowCol = 0xFFFACC15;
            } else {
                // Luminous Jade-Emerald!
                eHi = isFull ? 0xFFF0FFBA : 0xFFB6FFD0;
                eMid = isFull ? 0xFF2AF080 : 0xFF16D46C;
                eDark = 0xFF06763C;
                glowCol = 0xFF4AF28A;
            }
        } else {
            if (frac <= 0.001f) {
                eHi = 0xFF667894; eMid = 0xFF3C4C68; eDark = 0xFF1E2A3F; glowCol = 0x00000000;
            } else if (ultReady || isFull) {
                // Supercharged Celestial Cyan-White Chi!
                eHi = 0xFFF2FEFF; eMid = 0xFF38E0FF; eDark = 0xFF205CF0; glowCol = 0xFF7DEEFF;
            } else {
                // Electric Sapphire-Cyan Chi!
                eHi = 0xFFC4F8FF; eMid = 0xFF16B8FF; eDark = 0xFF0E42BC; glowCol = 0xFF38D6FF;
            }
        }

        // 0) Outer Overcharge / Critical Pulse Glow
        if (isFull || ultReady || isCritical) {
            int gAlpha = isCritical ? (int) (70 + 75 * pulse) : (int) (45 + 45 * pulse);
            drawRadialGlow(c, w * 0.52f, cy, w * 0.48f, h * 0.72f, glowCol, gAlpha);
        }

        // 1) Outer Sculpted Wuxia Metallic Frame (with right spearhead chevron tip)
        tmpPath.reset();
        tmpPath.moveTo(barL - 4, barT);
        tmpPath.lineTo(barR, barT);
        tmpPath.lineTo(tipX, cy);
        tmpPath.lineTo(barR, barB);
        tmpPath.lineTo(barL - 4, barB);
        tmpPath.close();

        // Drop shadow
        fillP.setShader(null);
        fillP.setColor(0x88000000);
        c.save(); c.translate(0, 2.5f); c.drawPath(tmpPath, fillP); c.restore();

        // Metallic 5-stop gradient fill
        fillP.setShader(new LinearGradient(0, barT, 0, barB,
                new int[]{fLight, fMid, fDark, fMid, fLight},
                new float[]{0f, 0.24f, 0.52f, 0.80f, 1f}, Shader.TileMode.CLAMP));
        c.drawPath(tmpPath, fillP);
        fillP.setShader(null);

        strokeP.setColor(0xEE140C08); strokeP.setStrokeWidth(Math.max(1.8f, h * 0.08f));
        c.drawPath(tmpPath, strokeP);
        strokeP.setColor(trim); strokeP.setStrokeWidth(Math.max(1.0f, h * 0.04f));
        c.drawPath(tmpPath, strokeP);

        // 2) Inner Recessed Energy Channel
        float pad = Math.max(2.6f, h * 0.12f);
        float chL = barL + pad * 0.4f;
        float chR = barR - pad * 0.4f;
        float chTip = tipX - pad * 1.4f;
        float chT = barT + pad;
        float chB = barB - pad;
        float chH = Math.max(4f, chB - chT);
        float chW = Math.max(8f, chTip - chL);

        chanPath.reset();
        chanPath.moveTo(chL, chT);
        chanPath.lineTo(chR, chT);
        chanPath.lineTo(chTip, cy);
        chanPath.lineTo(chR, chB);
        chanPath.lineTo(chL, chB);
        chanPath.close();

        fillP.setShader(new LinearGradient(0, chT, 0, chB, cavTop, cavBot, Shader.TileMode.CLAMP));
        c.drawPath(chanPath, fillP);
        fillP.setShader(null);

        // Clip all energy layers cleanly inside recessed channel!
        c.save();
        c.clipPath(chanPath);

        float slant = chH * 0.28f;

        // 2a) Delayed Damage Trail ("Ghost Bar" — iconic fighting game feedback!)
        if (isHp && delayedFrac > frac + 0.005f) {
            float dEnd = chL + chW * delayedFrac;
            energyPath.reset();
            energyPath.moveTo(chL - 4, chT);
            energyPath.lineTo(dEnd + slant * 0.5f, chT);
            energyPath.lineTo(dEnd - slant * 0.5f, chB);
            energyPath.lineTo(chL - 4, chB);
            energyPath.close();
            fillP.setShader(new LinearGradient(0, chT, 0, chB, 0xFFFFF0C2, 0xFFEA580C, Shader.TileMode.CLAMP));
            c.drawPath(energyPath, fillP);
            fillP.setShader(null);
        }

        // 2b) Active Glowing Liquid-Plasma Energy Bar
        if (frac > 0.002f) {
            float fillEnd = chL + chW * frac;
            energyPath.reset();
            energyPath.moveTo(chL - 4, chT);
            energyPath.lineTo(fillEnd + (isFull ? 10f : slant * 0.5f), chT);
            energyPath.lineTo(fillEnd + (isFull ? 10f : -slant * 0.5f), chB);
            energyPath.lineTo(chL - 4, chB);
            energyPath.close();

            fillP.setShader(new LinearGradient(0, chT, 0, chB,
                    new int[]{eHi, eMid, eMid, eDark},
                    new float[]{0f, 0.28f, 0.72f, 1f}, Shader.TileMode.CLAMP));
            c.drawPath(energyPath, fillP);

            // Animated Flowing Shimmer Wave sweeping smoothly across the bar!
            float waveX = chL + (((t * (isHp ? 0.55f : 0.85f)) % 1.45f) - 0.25f) * chW;
            float waveW = chW * 0.28f;
            fillP.setShader(new LinearGradient(waveX - waveW, chT, waveX + waveW, chB,
                    new int[]{0x00FFFFFF, 0x55FFFFFF, 0x00FFFFFF},
                    new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
            c.drawPath(energyPath, fillP);
            fillP.setShader(null);

            // Glossy Top Glass Specular Ribbon
            fillP.setShader(new LinearGradient(0, chT, 0, chT + chH * 0.42f, 0x99FFFFFF, 0x08FFFFFF, Shader.TileMode.CLAMP));
            c.drawRect(chL, chT, fillEnd + slant, chT + chH * 0.40f, fillP);
            fillP.setShader(null);

            // White-Hot Plasma Core Line
            strokeP.setColor(isFull || ultReady ? 0xB8FFFFFF : 0x66FFFFFF);
            strokeP.setStrokeWidth(Math.max(1.2f, chH * 0.13f));
            c.drawLine(chL, cy - chH * 0.06f, fillEnd - 2, cy - chH * 0.06f, strokeP);

            // Razor-Sharp White Leading Edge Flare
            if (!isFull) {
                strokeP.setColor(0xF0FFFFFF);
                strokeP.setStrokeWidth(Math.max(1.8f, chH * 0.14f));
                c.drawLine(fillEnd + slant * 0.5f - 1, chT, fillEnd - slant * 0.5f - 1, chB, strokeP);
            }
        }

        // 2c) Translucent Cyan Shield Bar Overlay (for Bastion/Aurelia/Blood Wings)
        if (isHp && shieldFrac > 0.005f) {
            float shW = chW * Math.min(1f, shieldFrac);
            fillP.setShader(new LinearGradient(0, chT, 0, chB, 0xD0E0F2FE, 0xA038BDF8, Shader.TileMode.CLAMP));
            c.drawRect(chL, chT + chH * 0.14f, chL + shW, chB - chH * 0.14f, fillP);
            fillP.setShader(null);
            strokeP.setColor(0xEEFFFFFF); strokeP.setStrokeWidth(1.5f);
            c.drawLine(chL + shW, chT, chL + shW, chB, strokeP);
        }

        // 2d) Crisp 8 Angled Martial-Arts Segment Dividers
        float cellW = chW / 8f;
        for (int i = 1; i < 8; i++) {
            float sx = chL + i * cellW;
            strokeP.setColor(0x7508060A); strokeP.setStrokeWidth(Math.max(1.3f, chH * 0.10f));
            c.drawLine(sx + slant * 0.5f, chT - 1, sx - slant * 0.5f, chB + 1, strokeP);
            if (i / 8f <= frac) {
                strokeP.setColor(0x45FFFFFF); strokeP.setStrokeWidth(1f);
                c.drawLine(sx + slant * 0.5f + 1.5f, chT, sx - slant * 0.5f + 1.5f, chB, strokeP);
            }
        }

        // Recessed inner top bevel shadow
        strokeP.setColor(0x70000000); strokeP.setStrokeWidth(2.4f);
        c.drawLine(chL, chT + 1, chTip, chT + 1, strokeP);

        c.restore(); // End channel clip

        // 3) Ornate Golden Filigree Notches on Top/Bottom Rail & Spearhead Ornament
        float d1 = barL + (barR - barL) * 0.34f;
        float d2 = barL + (barR - barL) * 0.68f;
        fillP.setColor(trim);
        for (float dx : new float[]{d1, d2}) {
            drawDiamond(c, dx, barT, 5f, 3.2f, fillP);
            drawDiamond(c, dx, barB, 5f, 3.2f, fillP);
        }

        // 4) Sculpted Left Octagonal Medallion + Live Pulsing Faceted Crystal Emblem
        drawOctagon(tmpPath, medCx, cy, medR * 1.04f);
        fillP.setShader(new LinearGradient(medCx - medR, cy - medR, medCx + medR, cy + medR,
                new int[]{trim, fLight, fMid, fDark},
                new float[]{0f, 0.25f, 0.65f, 1f}, Shader.TileMode.CLAMP));
        c.drawPath(tmpPath, fillP);
        fillP.setShader(null);
        strokeP.setColor(0xEE140C08); strokeP.setStrokeWidth(Math.max(1.8f, h * 0.08f));
        c.drawPath(tmpPath, strokeP);

        // Dark gem socket
        drawOctagon(tmpPath, medCx, cy, medR * 0.76f);
        fillP.setColor(cavBot);
        c.drawPath(tmpPath, fillP);
        strokeP.setColor(isFull || ultReady ? eHi : fMid);
        strokeP.setStrokeWidth(1.3f);
        c.drawPath(tmpPath, strokeP);

        // Gem glow & faceted crystal
        float gemScale = medR * (isCritical ? (0.48f + 0.08f * pulse) : 0.48f);
        if (frac > 0.01f) {
            drawRadialGlow(c, medCx, cy, medR * 0.95f, medR * 0.95f, glowCol, (int) (80 + 90 * pulse));
        }
        if (isHp) {
            drawFacetedHeart(c, medCx, cy + 1f, gemScale, eHi, eMid, eDark);
        } else {
            drawFacetedDiamond(c, medCx, cy, gemScale * 1.05f, eHi, eMid, eDark, pulse);
        }

        // 5) Animated Sparkling 4-Point Starlight Glints when Full / Ulti Ready!
        if (isFull || ultReady) {
            float sp1 = 0.55f + 0.45f * (float) Math.sin(t * 5.2f);
            float sp2 = 0.55f + 0.45f * (float) Math.sin(t * 5.2f + 2.1f);
            drawStarGlint(c, medCx - medR * 0.42f, cy - medR * 0.52f, h * 0.26f * sp1, 0xFFFFFFFF, trim);
            drawStarGlint(c, barR - 4f, barT + 2f, h * 0.28f * sp2, 0xFFFFFFFF, eHi);
        }

        // 6) Crisp Outlined Label Text (un-mirrored so digits read cleanly left-to-right!)
        if (label != null && !label.isEmpty()) {
            c.restore();
            c.save();
            c.translate(x, y);
            float tx = mirrored ? (w * 0.43f) : (w * 0.57f);
            textP.setTextSize(Math.max(10f, h * 0.44f));
            float ty = cy + textP.getTextSize() * 0.35f;
            textP.setStyle(Paint.Style.STROKE);
            textP.setStrokeWidth(Math.max(2.5f, h * 0.11f));
            textP.setColor(0xDD000000);
            c.drawText(label, tx, ty, textP);
            textP.setStyle(Paint.Style.FILL);
            textP.setColor(0xFFFFFFFF);
            c.drawText(label, tx, ty, textP);
        }
        c.restore();
    }

    private void drawOctagon(Path p, float cx, float cy, float r) {
        p.reset();
        float c = r * 0.44f;
        p.moveTo(cx, cy - r);
        p.lineTo(cx + r - c * 0.45f, cy - r + c);
        p.lineTo(cx + r, cy);
        p.lineTo(cx + r - c * 0.45f, cy + r - c);
        p.lineTo(cx, cy + r);
        p.lineTo(cx - r + c * 0.45f, cy + r - c);
        p.lineTo(cx - r, cy);
        p.lineTo(cx - r + c * 0.45f, cy - r + c);
        p.close();
    }

    private void drawFacetedHeart(Canvas c, float cx, float cy, float s, int hi, int mid, int dark) {
        tmpPath.reset();
        tmpPath.moveTo(cx, cy + s * 0.92f);
        tmpPath.cubicTo(cx - s * 1.25f, cy + s * 0.15f, cx - s * 1.15f, cy - s * 0.95f, cx, cy - s * 0.34f);
        tmpPath.cubicTo(cx + s * 1.15f, cy - s * 0.95f, cx + s * 1.25f, cy + s * 0.15f, cx, cy + s * 0.92f);
        tmpPath.close();

        fillP.setShader(new LinearGradient(cx - s, cy - s, cx + s, cy + s, new int[]{hi, mid, dark}, new float[]{0f, 0.48f, 1f}, Shader.TileMode.CLAMP));
        c.drawPath(tmpPath, fillP);
        fillP.setShader(null);

        // Specular jewel glint
        fillP.setColor(0xB0FFFFFF);
        c.drawCircle(cx - s * 0.32f, cy - s * 0.25f, s * 0.20f, fillP);
        strokeP.setColor(hi); strokeP.setStrokeWidth(Math.max(1f, s * 0.10f));
        c.drawPath(tmpPath, strokeP);
    }

    private void drawFacetedDiamond(Canvas c, float cx, float cy, float s, int hi, int mid, int dark, float pulse) {
        float lx = cx - s * 0.72f, rx = cx + s * 0.72f, ty = cy - s * 1.05f, by = cy + s * 1.05f;
        // 4 jewel facets
        drawTri(c, cx, ty, lx, cy, cx, cy, hi);
        drawTri(c, cx, ty, rx, cy, cx, cy, mid);
        drawTri(c, lx, cy, cx, by, cx, cy, mid);
        drawTri(c, rx, cy, cx, by, cx, cy, dark);
        // Inner bright core
        fillP.setColor(Color.argb((int) (130 + 95 * pulse), 235, 252, 255));
        drawDiamond(c, cx, cy, s * 0.34f, s * 0.52f, fillP);
        strokeP.setColor(hi); strokeP.setStrokeWidth(Math.max(1f, s * 0.09f));
        tmpPath.reset(); tmpPath.moveTo(cx, ty); tmpPath.lineTo(rx, cy); tmpPath.lineTo(cx, by); tmpPath.lineTo(lx, cy); tmpPath.close();
        c.drawPath(tmpPath, strokeP);
    }

    private void drawTri(Canvas c, float x1, float y1, float x2, float y2, float x3, float y3, int col) {
        tmpPath.reset(); tmpPath.moveTo(x1, y1); tmpPath.lineTo(x2, y2); tmpPath.lineTo(x3, y3); tmpPath.close();
        fillP.setColor(col); c.drawPath(tmpPath, fillP);
    }

    private void drawDiamond(Canvas c, float cx, float cy, float rx, float ry, Paint p) {
        tmpPath.reset();
        tmpPath.moveTo(cx, cy - ry); tmpPath.lineTo(cx + rx, cy);
        tmpPath.lineTo(cx, cy + ry); tmpPath.lineTo(cx - rx, cy);
        tmpPath.close();
        c.drawPath(tmpPath, p);
    }

    private void drawRadialGlow(Canvas c, float cx, float cy, float rx, float ry, int col, int alpha) {
        if (alpha <= 0 || rx <= 1f || ry <= 1f) return;
        int c0 = Color.argb(Math.min(255, alpha), Color.red(col), Color.green(col), Color.blue(col));
        int c1 = Color.argb(0, Color.red(col), Color.green(col), Color.blue(col));
        c.save();
        c.translate(cx, cy);
        c.scale(1f, ry / rx);
        fillP.setShader(new RadialGradient(0, 0, rx, c0, c1, Shader.TileMode.CLAMP));
        c.drawCircle(0, 0, rx, fillP);
        fillP.setShader(null);
        c.restore();
    }

    private void drawStarGlint(Canvas c, float cx, float cy, float r, int core, int halo) {
        if (r < 2f) return;
        drawRadialGlow(c, cx, cy, r * 1.2f, r * 1.2f, halo, 180);
        float ri = r * 0.18f;
        tmpPath.reset();
        tmpPath.moveTo(cx, cy - r); tmpPath.lineTo(cx + ri, cy - ri);
        tmpPath.lineTo(cx + r, cy); tmpPath.lineTo(cx + ri, cy + ri);
        tmpPath.lineTo(cx, cy + r); tmpPath.lineTo(cx - ri, cy + ri);
        tmpPath.lineTo(cx - r, cy); tmpPath.lineTo(cx - ri, cy - ri);
        tmpPath.close();
        fillP.setColor(core);
        c.drawPath(tmpPath, fillP);
    }

    private static float clamp01(float v) { return Math.max(0f, Math.min(1f, v)); }
}
