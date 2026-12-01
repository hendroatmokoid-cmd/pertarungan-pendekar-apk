package com.hendroatmoko.pertarunganpendekar;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static com.hendroatmoko.pertarunganpendekar.NativeUiHelper.col;
import static com.hendroatmoko.pertarunganpendekar.NativeUiHelper.dp;
import static com.hendroatmoko.pertarunganpendekar.NativeUiHelper.gradBox;
import static com.hendroatmoko.pertarunganpendekar.NativeUiHelper.lp;
import static com.hendroatmoko.pertarunganpendekar.NativeUiHelper.makeDarkBtn;
import static com.hendroatmoko.pertarunganpendekar.NativeUiHelper.makeGoldBtn;
import static com.hendroatmoko.pertarunganpendekar.NativeUiHelper.makeLabel;
import static com.hendroatmoko.pertarunganpendekar.NativeUiHelper.makeToggleBtn;
import static com.hendroatmoko.pertarunganpendekar.NativeUiHelper.roundBox;
import static com.hendroatmoko.pertarunganpendekar.NativeUiHelper.row;

/**
 * Pertarungan Pendekar — 100% Pure Native Android Activity (ZERO WebView / Chromium!)
 * Live 60 FPS Native SurfaceView Arena + Authentic Native Mobile Game Overlays:
 *  - Live Animated Hero Showcase Main Menu
 *  - Toko Pusaka (24 Items)
 *  - Pengaturan Lengkap (BGM, SFX, Voice, Visual, AI Difficulty, Touch Pad)
 *  - Lab Pengujian Hero (AI vs AI + Manual Level & Item Builder for Both Heroes)
 *  - Victory / Defeat / AI Telemetry Comparison Screen
 */
public final class MainActivity extends Activity implements NativeGameView.HostCallbacks {

    private GameModels.GameConfig cfg;
    private GameModels.TestLabConfig testCfg;
    private AssetStore assets;
    private AudioEngine audio;
    private NativeGameView gameView;

    private FrameLayout root;
    private FrameLayout menuOverlay;
    private FrameLayout modalOverlay;

    private String menuMode = "tournament"; // tournament | duel
    private String selP1 = "bastion", selP2 = "kael";
    private String shopCat = "all";
    private boolean openedShopFromResult = false;
    private boolean testLabOpenedFromMatch = false;
    private int testTargetSide = 1;
    private String testItemCat = "all";
    private NativeGameView.MatchSummary lastResult;
    private long lastBackMs = 0L;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            WindowManager.LayoutParams lp = getWindow().getAttributes();
            lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            getWindow().setAttributes(lp);
        }

        cfg = new GameModels.GameConfig();
        cfg.load(this);
        testCfg = new GameModels.TestLabConfig();
        assets = new AssetStore(this);
        audio = new AudioEngine(this, cfg);

        root = new FrameLayout(this);
        root.setBackgroundColor(0xFF070912);

        gameView = new NativeGameView(this, assets, audio, cfg, testCfg, this);
        root.addView(gameView, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        menuOverlay = new FrameLayout(this);
        root.addView(menuOverlay, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        modalOverlay = new FrameLayout(this);
        modalOverlay.setVisibility(View.GONE);
        root.addView(modalOverlay, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        setContentView(root);
        applyImmersive();

        renderMainMenu();
        audio.playBgm("bgm_menu");
    }

    /* ==================== 1. NATIVE LIVE-BACKGROUND MAIN MENU ==================== */
    private void renderMainMenu() {
        menuOverlay.removeAllViews();
        menuOverlay.setVisibility(View.VISIBLE);
        gameView.setMenuHero(selP1);

        GameModels.HeroDef h1 = GameModels.findHero(selP1);

        LinearLayout shell = row(this);
        shell.setPadding(dp(this, 14), dp(this, 10), dp(this, 14), dp(this, 10));

        // LEFT 37%: Transparent window showing LIVE 60FPS Arena + Animated Freestyle Hero!
        LinearLayout leftCol = col(this);
        leftCol.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        leftCol.setPadding(dp(this, 6), dp(this, 6), dp(this, 12), dp(this, 6));

        // Top pill badge
        TextView rolePill = makeLabel(this, "★ " + h1.role.toUpperCase() + " · " + (h1.ranged ? "JARAK JAUH" : "JARAK DEKAT"), 10f, 0xFFFDE047, true);
        rolePill.setPadding(dp(this, 10), dp(this, 3), dp(this, 10), dp(this, 3));
        rolePill.setBackground(roundBox(this, 0xC8141A30, 0xFFF59E0B, 1.2f, 16));
        leftCol.addView(rolePill, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        View spacer = new View(this);
        leftCol.addView(spacer, lp(1, 0, 1f));

        // Hero nameplate + compact stats card floating at bottom-left
        LinearLayout infoBox = col(this);
        infoBox.setPadding(dp(this, 10), dp(this, 8), dp(this, 10), dp(this, 8));
        infoBox.setBackground(roundBox(this, 0xCC0B1020, h1.accentColor, 1.4f, 12));

        TextView tvName = makeLabel(this, h1.name.toUpperCase(), 18f, 0xFFFDE047, true);
        tvName.setGravity(Gravity.CENTER);
        TextView tvTitle = makeLabel(this, h1.title, 10.5f, 0xFF7DD3FC, true);
        tvTitle.setGravity(Gravity.CENTER);
        infoBox.addView(tvName);
        infoBox.addView(tvTitle);

        LinearLayout stRow = row(this);
        stRow.setPadding(0, dp(this, 5), 0, 0);
        String atkLbl = h1.mag > h1.phys ? ("MAG " + (int) h1.mag) : ("ATK " + (int) h1.phys);
        stRow.addView(statChip("HP " + (int) h1.hp), lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        stRow.addView(statChip(atkLbl), lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        stRow.addView(statChip("ARM " + (int) h1.arm), lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        stRow.addView(statChip("CRIT " + Math.round(h1.crit * 100) + "%"), lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        infoBox.addView(stRow);

        leftCol.addView(infoBox, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        shell.addView(leftCol, lp(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.37f));

        // RIGHT 63%: Sleek Obsidian-Gold Native Command Panel
        LinearLayout rightCard = col(this);
        rightCard.setPadding(dp(this, 12), dp(this, 10), dp(this, 12), dp(this, 10));
        rightCard.setBackground(roundBox(this, 0xEB0E1426, 0x99F59E0B, 1.6f, 14));

        // Brand Header + Quick Buttons
        LinearLayout headRow = row(this);
        TextView brand = makeLabel(this, "⚔ PERTARUNGAN PENDEKAR", 16f, 0xFFFDE047, true);
        headRow.addView(brand, lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView btnLab = makeDarkBtn(this, "Uji Hero (AI)", 10.5f, 0xFF38BDF8, v -> showTestLabModal(false));
        TextView btnSet = makeDarkBtn(this, "⚙ Pengaturan", 10.5f, 0xFFF59E0B, v -> showSettingsModal(false));
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bLp.leftMargin = dp(this, 6);
        headRow.addView(btnLab, bLp);
        headRow.addView(btnSet, bLp);
        rightCard.addView(headRow);

        // Mode Tabs (Turnamen | Duel Bebas | Uji AI vs AI)
        LinearLayout modeRow = row(this);
        modeRow.setPadding(0, dp(this, 7), 0, dp(this, 7));
        modeRow.addView(modePill("🏆 Turnamen (5 Stage)", "tournament".equals(menuMode), v -> { menuMode = "tournament"; renderMainMenu(); }), lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        View sp1 = new View(this); modeRow.addView(sp1, new LinearLayout.LayoutParams(dp(this, 6), 1));
        modeRow.addView(modePill("🥊 Duel Bebas (Bo3)", "duel".equals(menuMode), v -> { menuMode = "duel"; renderMainMenu(); }), lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        View sp2 = new View(this); modeRow.addView(sp2, new LinearLayout.LayoutParams(dp(this, 6), 1));
        modeRow.addView(modePill("🤖 Lab AI vs AI", false, v -> showTestLabModal(false)), lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        rightCard.addView(modeRow);

        // Scrollable center roster + skills so it NEVER overflows on any phone height!
        ScrollView sc = new ScrollView(this);
        sc.setVerticalScrollBarEnabled(false);
        LinearLayout scBody = col(this);

        scBody.addView(makeLabel(this, "PILIH PENDEKAR ANDA:", 10f, 0xFF38BDF8, true));
        scBody.addView(buildHeroGrid(selP1, false, id -> {
            selP1 = id;
            if (selP2.equals(selP1)) {
                for (GameModels.HeroDef x : GameModels.HEROES) if (!x.id.equals(selP1)) { selP2 = x.id; break; }
            }
            audio.playSfx("sfx_buy");
            renderMainMenu();
        }));

        if ("duel".equals(menuMode)) {
            TextView oppLbl = makeLabel(this, "PILIH PENDEKAR LAWAN:", 10f, 0xFFF87171, true);
            oppLbl.setPadding(0, dp(this, 6), 0, 0);
            scBody.addView(oppLbl);
            scBody.addView(buildHeroGrid(selP2, true, id -> {
                selP2 = id;
                audio.playSfx("sfx_attack");
                renderMainMenu();
            }));
        }

        // 3 Jurus Summary Row
        LinearLayout skRow = row(this);
        skRow.setPadding(0, dp(this, 6), 0, dp(this, 4));
        for (int i = 0; i < 3; i++) {
            GameModels.SkillDef s = h1.skills[i];
            LinearLayout sb = col(this);
            sb.setPadding(dp(this, 6), dp(this, 4), dp(this, 6), dp(this, 4));
            sb.setBackground(roundBox(this, 0xCC080C18, i == 2 ? 0xBBFACC15 : 0x5538BDF8, 1f, 8));
            sb.addView(makeLabel(this, (i == 2 ? "★ " : ("J" + (i + 1) + " · ")) + s.name, 9.5f, 0xFFFDE047, true));
            sb.addView(makeLabel(this, s.desc, 8.5f, 0xFFCBD5E1, false));
            LinearLayout.LayoutParams slp = lp(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
            if (i > 0) slp.leftMargin = dp(this, 5);
            skRow.addView(sb, slp);
        }
        scBody.addView(skRow);
        sc.addView(scBody);
        rightCard.addView(sc, lp(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // Big Golden Start Button
        String ctaTxt = "tournament".equals(menuMode) ? "⚔  MULAI TURNAMEN PENDEKAR (5 STAGE)" : "🥊  MULAI DUEL BEBAS (BEST OF 3)";
        TextView btnStart = makeGoldBtn(this, ctaTxt, 13.5f, v -> {
            menuOverlay.setVisibility(View.GONE);
            modalOverlay.setVisibility(View.GONE);
            gameView.startGame(menuMode, selP1, selP2);
        });
        LinearLayout.LayoutParams ctaLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ctaLp.topMargin = dp(this, 7);
        rightCard.addView(btnStart, ctaLp);

        shell.addView(rightCard, lp(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.63f));
        menuOverlay.addView(shell, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private TextView statChip(String txt) {
        TextView tv = makeLabel(this, txt, 9f, 0xFFFDE047, true);
        tv.setGravity(Gravity.CENTER);
        return tv;
    }

    private TextView modePill(String txt, boolean active, View.OnClickListener click) {
        TextView b = makeLabel(this, txt, 10.5f, active ? 0xFFFDE047 : 0xFFCBD5E1, true);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(this, 6), dp(this, 6), dp(this, 6), dp(this, 6));
        b.setBackground(roundBox(this, active ? 0xFF28204A : 0xFF131C33, active ? 0xFFFDE047 : 0x4494A3B8, active ? 1.5f : 1f, 9));
        b.setOnClickListener(click);
        return b;
    }

    private interface StrCb { void call(String s); }

    private LinearLayout buildHeroGrid(String selectedId, boolean isOpp, StrCb onPick) {
        LinearLayout grid = col(this);
        for (int r = 0; r < 2; r++) {
            LinearLayout rr = row(this);
            rr.setPadding(0, dp(this, 4), 0, 0);
            for (int c = 0; c < 3; c++) {
                GameModels.HeroDef h = GameModels.HEROES[r * 3 + c];
                boolean sel = h.id.equals(selectedId);
                LinearLayout card = row(this);
                card.setPadding(dp(this, 6), dp(this, 5), dp(this, 6), dp(this, 5));
                int bg = sel ? (isOpp ? 0xFF3C1420 : 0xFF2A2048) : 0xFF111A31;
                int bd = sel ? (isOpp ? 0xFFF87171 : 0xFFFDE047) : 0x4494A3B8;
                card.setBackground(roundBox(this, bg, bd, sel ? 1.6f : 1f, 9));
                card.setOnClickListener(v -> onPick.call(h.id));

                ImageView iv = new ImageView(this);
                Bitmap bmp = assets.getPortrait(h.id);
                if (bmp != null) iv.setImageBitmap(bmp);
                iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                card.addView(iv, new LinearLayout.LayoutParams(dp(this, 34), dp(this, 34)));

                LinearLayout txt = col(this);
                txt.setPadding(dp(this, 7), 0, 0, 0);
                txt.addView(makeLabel(this, h.name, 11f, sel && isOpp ? 0xFFFCA5A5 : 0xFFFDE047, true));
                txt.addView(makeLabel(this, h.role, 9f, 0xFF7DD3FC, true));
                card.addView(txt, lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                LinearLayout.LayoutParams clp = lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                if (c > 0) clp.leftMargin = dp(this, 6);
                rr.addView(card, clp);
            }
            grid.addView(rr);
        }
        return grid;
    }

    /* ==================== 2. NATIVE TOKO PUSAKA (24 ITEMS) ==================== */
    private void showShopModal(boolean fromResult) {
        openedShopFromResult = fromResult;
        modalOverlay.removeAllViews();
        modalOverlay.setVisibility(View.VISIBLE);
        modalOverlay.setBackgroundColor(0xD8060812);

        LinearLayout box = col(this);
        box.setPadding(dp(this, 14), dp(this, 10), dp(this, 14), dp(this, 10));
        box.setBackground(roundBox(this, 0xF50E1426, 0xBBF59E0B, 1.8f, 14));

        // Header
        LinearLayout head = row(this);
        LinearLayout hLeft = col(this);
        hLeft.addView(makeLabel(this, "🛒 TOKO PUSAKA & ZIRAH PENDEKAR (MAKS 6 SLOT)", 13.5f, 0xFFFDE047, true));
        GameModels.Fighter f = gameView.p1;
        if (f != null) {
            hLeft.addView(makeLabel(this, "Lv." + f.lvl + " " + f.def.name + " · HP " + (int) f.maxHp + " · Atk " + Math.round(f.phys) + " · Mag " + Math.round(f.mag) + " · Arm " + Math.round(f.arm) + " · Crit " + Math.round(f.crit * 100) + "%", 10f, 0xFF7DD3FC, true));
        }
        head.addView(hLeft, lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView tvGold = makeLabel(this, "Emas: " + gameView.gold + "g  ", 14f, 0xFFFDE047, true);
        head.addView(tvGold);
        head.addView(makeDarkBtn(this, "✕ Lanjut", 11f, 0xFF38BDF8, v -> closeShopModal()));
        box.addView(head);

        // Equipped 6 Slots + Category Tabs
        LinearLayout slotRow = row(this);
        slotRow.setPadding(0, dp(this, 6), 0, dp(this, 6));
        for (int i = 0; i < 6; i++) {
            FrameLayout sl = new FrameLayout(this);
            sl.setBackground(roundBox(this, 0xFF070C16, 0xFFF59E0B, 1.2f, 7));
            if (i < gameView.p1Items.size()) {
                ImageView iv = new ImageView(this);
                Bitmap b = assets.getItemIcon(gameView.p1Items.get(i));
                if (b != null) iv.setImageBitmap(b);
                sl.addView(iv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            } else {
                TextView num = makeLabel(this, String.valueOf(i + 1), 10f, 0xFF475569, true);
                num.setGravity(Gravity.CENTER);
                sl.addView(num);
            }
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(dp(this, 32), dp(this, 32));
            slp.rightMargin = dp(this, 5);
            slotRow.addView(sl, slp);
        }
        String[][] cats = {{"all", "Semua"}, {"attack", "Serangan"}, {"magic", "Sihir"}, {"defense", "Zirah"}, {"boots", "Sepatu"}};
        for (String[] ct : cats) {
            boolean act = ct[0].equals(shopCat);
            TextView cb = makeLabel(this, ct[1], 10f, act ? 0xFF0F172A : 0xFFE2E8F0, true);
            cb.setPadding(dp(this, 9), dp(this, 5), dp(this, 9), dp(this, 5));
            cb.setBackground(roundBox(this, act ? 0xFFFDE047 : 0xFF14203B, act ? 0xFFFFFFFF : 0x6638BDF8, 1f, 7));
            cb.setOnClickListener(v -> { shopCat = ct[0]; showShopModal(openedShopFromResult); });
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            clp.leftMargin = dp(this, 5);
            slotRow.addView(cb, clp);
        }
        box.addView(slotRow);

        // Scrollable 3-column item grid
        ScrollView sv = new ScrollView(this);
        LinearLayout grid = col(this);
        List<GameModels.ItemDef> filtered = new ArrayList<>();
        for (GameModels.ItemDef it : GameModels.ITEMS) {
            if ("all".equals(shopCat) || it.cat.equals(shopCat)) filtered.add(it);
        }
        for (int i = 0; i < filtered.size(); i += 3) {
            LinearLayout rr = row(this);
            rr.setPadding(0, 0, 0, dp(this, 6));
            for (int j = 0; j < 3; j++) {
                if (i + j < filtered.size()) {
                    GameModels.ItemDef it = filtered.get(i + j);
                    boolean own = gameView.p1Items.contains(it.id);
                    boolean can = !own && gameView.p1Items.size() < 6 && gameView.gold >= it.cost;
                    LinearLayout card = col(this);
                    card.setPadding(dp(this, 7), dp(this, 6), dp(this, 7), dp(this, 6));
                    card.setBackground(roundBox(this, 0xFF0F172A, own ? 0xFF4ADE80 : 0x5594A3B8, own ? 1.8f : 1f, 9));

                    LinearLayout top = row(this);
                    ImageView iv = new ImageView(this);
                    Bitmap b = assets.getItemIcon(it.id);
                    if (b != null) iv.setImageBitmap(b);
                    top.addView(iv, new LinearLayout.LayoutParams(dp(this, 30), dp(this, 30)));
                    LinearLayout meta = col(this);
                    meta.setPadding(dp(this, 6), 0, 0, 0);
                    meta.addView(makeLabel(this, it.name, 10.5f, 0xFFFDE047, true));
                    meta.addView(makeLabel(this, it.statText, 8.8f, 0xFF7DD3FC, false));
                    top.addView(meta, lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                    card.addView(top);

                    TextView pas = makeLabel(this, it.passiveText, 8.5f, 0xFFCBD5E1, false);
                    pas.setPadding(0, dp(this, 3), 0, dp(this, 4));
                    card.addView(pas);

                    TextView buyBtn = makeLabel(this, own ? "TERPASANG ✓" : (gameView.p1Items.size() >= 6 ? "Slot Penuh" : ("Beli " + it.cost + "g")), 10f, Color.WHITE, true);
                    buyBtn.setGravity(Gravity.CENTER);
                    buyBtn.setPadding(dp(this, 6), dp(this, 5), dp(this, 6), dp(this, 5));
                    buyBtn.setBackground(roundBox(this, own ? 0xFF15803D : (can ? 0xFFB45309 : 0xFF334155), own ? 0xFF4ADE80 : 0xFFFDE047, 1f, 7));
                    if (can) {
                        buyBtn.setOnClickListener(v -> {
                            gameView.gold -= it.cost;
                            gameView.p1Items.add(it.id);
                            gameView.refreshPlayerItemsFromShop();
                            audio.playSfx("sfx_buy");
                            showShopModal(openedShopFromResult);
                        });
                    }
                    card.addView(buyBtn);
                    LinearLayout.LayoutParams clp = lp(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
                    if (j > 0) clp.leftMargin = dp(this, 6);
                    rr.addView(card, clp);
                } else {
                    rr.addView(new View(this), lp(0, 1, 1f));
                }
            }
            grid.addView(rr);
        }
        sv.addView(grid);
        box.addView(sv, lp(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        flp.setMargins(dp(this, 18), dp(this, 10), dp(this, 18), dp(this, 10));
        modalOverlay.addView(box, flp);
    }

    private void closeShopModal() {
        modalOverlay.setVisibility(View.GONE);
        modalOverlay.removeAllViews();
        if (openedShopFromResult && lastResult != null) {
            openedShopFromResult = false;
            showResultModal(lastResult);
        } else {
            gameView.paused = false;
        }
    }

    /* ==================== 3. NATIVE MENU PENGATURAN ==================== */
    private void showSettingsModal(boolean inMatch) {
        modalOverlay.removeAllViews();
        modalOverlay.setVisibility(View.VISIBLE);
        modalOverlay.setBackgroundColor(0xD8060812);

        LinearLayout box = col(this);
        box.setPadding(dp(this, 16), dp(this, 12), dp(this, 16), dp(this, 12));
        box.setBackground(roundBox(this, 0xF50E1426, 0xBBF59E0B, 1.8f, 14));

        LinearLayout head = row(this);
        head.addView(makeLabel(this, "⚙ PENGATURAN PERMAINAN", 15f, 0xFFFDE047, true), lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(makeDarkBtn(this, "✕ Tutup", 11f, 0xFF38BDF8, v -> closeModalResume(inMatch)));
        box.addView(head);

        ScrollView sv = new ScrollView(this);
        LinearLayout body = col(this);
        body.setPadding(0, dp(this, 8), 0, dp(this, 8));

        // Audio Section
        LinearLayout audSec = sectionBox("🎵 AUDIO & SUARA");
        audSec.addView(sliderRow("Musik Latar (BGM)", cfg.bgmVol, cfg.bgmOn,
                v -> { cfg.bgmVol = v; cfg.save(this); audio.applyVolumes(); },
                () -> { cfg.bgmOn = !cfg.bgmOn; cfg.save(this); audio.applyVolumes(); showSettingsModal(inMatch); }));
        audSec.addView(sliderRow("Efek Suara (SFX)", cfg.sfxVol, cfg.sfxOn,
                v -> { cfg.sfxVol = v; cfg.save(this); },
                () -> { cfg.sfxOn = !cfg.sfxOn; cfg.save(this); showSettingsModal(inMatch); }));
        audSec.addView(sliderRow("Suara Announcer / Ulti", cfg.voiceVol, cfg.voiceOn,
                v -> { cfg.voiceVol = v; cfg.save(this); },
                () -> { cfg.voiceOn = !cfg.voiceOn; cfg.save(this); showSettingsModal(inMatch); }));

        LinearLayout testRow = row(this);
        testRow.setGravity(Gravity.END);
        testRow.addView(makeDarkBtn(this, "Tes Tebas", 10f, 0xFF38BDF8, v -> audio.playSfx("sfx_attack")));
        View t1 = new View(this); testRow.addView(t1, new LinearLayout.LayoutParams(dp(this, 6), 1));
        testRow.addView(makeDarkBtn(this, "Tes Tangkis", 10f, 0xFF38BDF8, v -> audio.playSfx("sfx_guard")));
        View t2 = new View(this); testRow.addView(t2, new LinearLayout.LayoutParams(dp(this, 6), 1));
        testRow.addView(makeDarkBtn(this, "Tes Ulti", 10f, 0xFFFDE047, v -> audio.playSfx("sfx_ult")));
        View t3 = new View(this); testRow.addView(t3, new LinearLayout.LayoutParams(dp(this, 6), 1));
        testRow.addView(makeDarkBtn(this, "Tes Voice", 10f, 0xFFC084FC, v -> audio.playVoice("voice_welcome")));
        audSec.addView(testRow);
        body.addView(audSec);

        // Visual & Gameplay Section
        LinearLayout visSec = sectionBox("✨ EFEK VISUAL & GAMEPLAY");
        visSec.addView(toggleRow("Getar Layar (Screen Shake)", cfg.shake, "ON", "OFF", () -> { cfg.shake = !cfg.shake; cfg.save(this); showSettingsModal(inMatch); }));
        visSec.addView(toggleRow("Hit-Stop & Slow-Mo K.O.", cfg.hitStopFx, "ON", "OFF", () -> { cfg.hitStopFx = !cfg.hitStopFx; cfg.save(this); showSettingsModal(inMatch); }));
        visSec.addView(toggleRow("Partikel Percikan & Bara", cfg.highParticles, "TINGGI", "RENDAH", () -> { cfg.highParticles = !cfg.highParticles; cfg.save(this); showSettingsModal(inMatch); }));
        visSec.addView(toggleRow("Angka Damage Melayang", cfg.showFloats, "ON", "OFF", () -> { cfg.showFloats = !cfg.showFloats; cfg.save(this); showSettingsModal(inMatch); }));
        visSec.addView(toggleRow("Tombol Sentuh di Layar", cfg.showTouchPad, "TAMPIL", "SEMBUNYI", () -> { cfg.showTouchPad = !cfg.showTouchPad; cfg.save(this); gameView.rebuildControlsSoon(); showSettingsModal(inMatch); }));
        visSec.addView(toggleRow("Mode Performa & Suhu HP", cfg.targetFps >= 55, "60 FPS MULUS", "40 FPS ADEM", () -> {
            cfg.targetFps = cfg.targetFps >= 55 ? 40 : 60;
            cfg.save(this);
            showSettingsModal(inMatch);
        }));

        // AI Difficulty row
        LinearLayout difRow = row(this);
        difRow.setPadding(0, dp(this, 4), 0, 0);
        difRow.addView(makeLabel(this, "Tingkat Kesulitan AI", 11.5f, 0xFFE2E8F0, true), lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        String[][] diffs = {{"easy", "Mudah"}, {"normal", "Normal"}, {"hard", "Master"}};
        for (String[] df : diffs) {
            boolean act = df[0].equals(cfg.difficulty);
            TextView b = makeLabel(this, df[1], 10.5f, act ? 0xFF0F172A : 0xFFCBD5E1, true);
            b.setPadding(dp(this, 11), dp(this, 5), dp(this, 11), dp(this, 5));
            b.setBackground(roundBox(this, act ? 0xFFFDE047 : 0xFF14203B, act ? 0xFFFFFFFF : 0x5594A3B8, 1f, 8));
            b.setOnClickListener(v -> { cfg.difficulty = df[0]; cfg.save(this); showSettingsModal(inMatch); });
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            dlp.leftMargin = dp(this, 6);
            difRow.addView(b, dlp);
        }
        visSec.addView(difRow);
        body.addView(visSec);

        sv.addView(body);
        box.addView(sv, lp(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout foot = row(this);
        foot.addView(makeDarkBtn(this, "↺ Reset Default", 11f, 0xFFF87171, v -> {
            cfg.reset(this); audio.applyVolumes(); gameView.rebuildControlsSoon(); showSettingsModal(inMatch);
        }));
        foot.addView(new View(this), lp(0, 1, 1f));
        foot.addView(makeGoldBtn(this, "✓ Simpan & Tutup", 12f, v -> closeModalResume(inMatch)));
        box.addView(foot);

        int maxW = Math.min(dp(this, 540), getResources().getDisplayMetrics().widthPixels - dp(this, 24));
        FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(maxW, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.CENTER);
        flp.setMargins(dp(this, 12), dp(this, 10), dp(this, 12), dp(this, 10));
        modalOverlay.addView(box, flp);
    }

    private LinearLayout sectionBox(String title) {
        LinearLayout s = col(this);
        s.setPadding(dp(this, 10), dp(this, 8), dp(this, 10), dp(this, 8));
        s.setBackground(roundBox(this, 0xCC080C18, 0x4438BDF8, 1f, 10));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.bottomMargin = dp(this, 8);
        s.setLayoutParams(slp);
        s.addView(makeLabel(this, title, 10.5f, 0xFF38BDF8, true));
        return s;
    }

    private interface FloatCb { void onChange(float v); }

    private LinearLayout sliderRow(String title, float val, boolean on, FloatCb onSeek, Runnable onTog) {
        LinearLayout r = row(this);
        r.setPadding(0, dp(this, 4), 0, dp(this, 4));
        r.addView(makeLabel(this, title, 11.5f, 0xFFE2E8F0, true), lp(dp(this, 145), ViewGroup.LayoutParams.WRAP_CONTENT, 0f));

        SeekBar sb = new SeekBar(this);
        sb.setMax(100);
        sb.setProgress(Math.round(val * 100));
        TextView pct = makeLabel(this, Math.round(val * 100) + "%", 11f, 0xFFFDE047, true);
        pct.setGravity(Gravity.END);
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int p, boolean fromUser) {
                pct.setText(p + "%");
                if (fromUser) onSeek.onChange(p / 100f);
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        r.addView(sb, lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        r.addView(pct, new LinearLayout.LayoutParams(dp(this, 40), ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView tog = makeToggleBtn(this, on, "ON", "OFF", v -> onTog.run());
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.leftMargin = dp(this, 6);
        r.addView(tog, tlp);
        return r;
    }

    private LinearLayout toggleRow(String title, boolean on, String onTxt, String offTxt, Runnable onTog) {
        LinearLayout r = row(this);
        r.setPadding(0, dp(this, 3), 0, dp(this, 3));
        r.addView(makeLabel(this, title, 11.5f, 0xFFE2E8F0, true), lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        r.addView(makeToggleBtn(this, on, onTxt, offTxt, v -> onTog.run()));
        return r;
    }

    private void closeModalResume(boolean inMatch) {
        modalOverlay.setVisibility(View.GONE);
        modalOverlay.removeAllViews();
        if (inMatch) gameView.paused = false;
    }

    /* ==================== 4. NATIVE LAB PENGUJIAN HERO (AI vs AI + ITEM MANUAL) ==================== */
    private void showTestLabModal(boolean fromMatch) {
        testLabOpenedFromMatch = fromMatch;
        modalOverlay.removeAllViews();
        modalOverlay.setVisibility(View.VISIBLE);
        modalOverlay.setBackgroundColor(0xDE060812);

        LinearLayout box = col(this);
        box.setPadding(dp(this, 12), dp(this, 8), dp(this, 12), dp(this, 8));
        box.setBackground(roundBox(this, 0xF50E1426, 0xFF38BDF8, 1.8f, 14));

        // Header
        LinearLayout head = row(this);
        head.addView(makeLabel(this, "🤖 LAB PENGUJIAN HERO — AI vs AI (ITEM & LEVEL MANUAL)", 13f, 0xFF38BDF8, true), lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(makeDarkBtn(this, "✕ Tutup", 10.5f, 0xFF94A3B8, v -> closeModalResume(testLabOpenedFromMatch)));
        box.addView(head);

        ScrollView sv = new ScrollView(this);
        LinearLayout scCol = col(this);

        // Two-Column Side-by-Side Fighter Panels (AI 1 Left | AI 2 Right)
        LinearLayout duo = row(this);
        duo.setPadding(0, dp(this, 6), 0, dp(this, 6));
        duo.addView(buildTestSidePanel(1), lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        duo.addView(new View(this), new LinearLayout.LayoutParams(dp(this, 8), 1));
        duo.addView(buildTestSidePanel(2), lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        scCol.addView(duo);

        // Target Switcher + Item Categories
        LinearLayout pickBar = row(this);
        pickBar.setPadding(0, dp(this, 2), 0, dp(this, 6));
        String n1 = GameModels.findHero(testCfg.p1Id).name;
        String n2 = GameModels.findHero(testCfg.p2Id).name;
        pickBar.addView(modePill("Target P1: " + n1 + " (" + testCfg.p1Items.size() + "/6)", testTargetSide == 1, v -> { testTargetSide = 1; showTestLabModal(testLabOpenedFromMatch); }));
        pickBar.addView(new View(this), new LinearLayout.LayoutParams(dp(this, 6), 1));
        pickBar.addView(modePill("Target P2: " + n2 + " (" + testCfg.p2Items.size() + "/6)", testTargetSide == 2, v -> { testTargetSide = 2; showTestLabModal(testLabOpenedFromMatch); }));
        pickBar.addView(new View(this), lp(0, 1, 1f));

        String[][] cats = {{"all", "Semua"}, {"attack", "Atk"}, {"magic", "Mag"}, {"defense", "Def"}, {"boots", "Boots"}};
        for (String[] ct : cats) {
            boolean act = ct[0].equals(testItemCat);
            TextView b = makeLabel(this, ct[1], 9.5f, act ? 0xFF0F172A : 0xFFE2E8F0, true);
            b.setPadding(dp(this, 8), dp(this, 4), dp(this, 8), dp(this, 4));
            b.setBackground(roundBox(this, act ? 0xFFFDE047 : 0xFF14203B, act ? 0xFFFFFFFF : 0x5538BDF8, 1f, 7));
            b.setOnClickListener(v -> { testItemCat = ct[0]; showTestLabModal(testLabOpenedFromMatch); });
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            clp.leftMargin = dp(this, 4);
            pickBar.addView(b, clp);
        }
        scCol.addView(pickBar);

        // 4-Column Free Item Grid
        List<String> tgtList = testTargetSide == 1 ? testCfg.p1Items : testCfg.p2Items;
        List<GameModels.ItemDef> list = new ArrayList<>();
        for (GameModels.ItemDef it : GameModels.ITEMS) {
            if ("all".equals(testItemCat) || it.cat.equals(testItemCat)) list.add(it);
        }
        for (int i = 0; i < list.size(); i += 4) {
            LinearLayout rr = row(this);
            rr.setPadding(0, 0, 0, dp(this, 5));
            for (int j = 0; j < 4; j++) {
                if (i + j < list.size()) {
                    GameModels.ItemDef it = list.get(i + j);
                    boolean own = tgtList.contains(it.id);
                    LinearLayout ic = row(this);
                    ic.setPadding(dp(this, 5), dp(this, 4), dp(this, 5), dp(this, 4));
                    ic.setBackground(roundBox(this, own ? 0xFF123322 : 0xFF0F172A, own ? 0xFF4ADE80 : 0x4494A3B8, own ? 1.5f : 1f, 8));
                    ic.setOnClickListener(v -> {
                        if (own) { tgtList.remove(it.id); audio.playSfx("sfx_guard"); }
                        else if (tgtList.size() < 6) { tgtList.add(it.id); audio.playSfx("sfx_buy"); }
                        showTestLabModal(testLabOpenedFromMatch);
                    });

                    ImageView iv = new ImageView(this);
                    Bitmap b = assets.getItemIcon(it.id);
                    if (b != null) iv.setImageBitmap(b);
                    ic.addView(iv, new LinearLayout.LayoutParams(dp(this, 24), dp(this, 24)));

                    LinearLayout tx = col(this);
                    tx.setPadding(dp(this, 5), 0, 0, 0);
                    tx.addView(makeLabel(this, it.name, 9.5f, own ? 0xFF4ADE80 : 0xFFFDE047, true));
                    tx.addView(makeLabel(this, it.statText, 8f, 0xFF94A3B8, false));
                    ic.addView(tx, lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                    LinearLayout.LayoutParams ilp = lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                    if (j > 0) ilp.leftMargin = dp(this, 5);
                    rr.addView(ic, ilp);
                } else {
                    rr.addView(new View(this), lp(0, 1, 1f));
                }
            }
            scCol.addView(rr);
        }
        sv.addView(scCol);
        box.addView(sv, lp(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // Footer: Arena / Format / Speed + Start AI vs AI Button
        LinearLayout foot = row(this);
        foot.setPadding(0, dp(this, 6), 0, 0);
        foot.addView(makeDarkBtn(this, "Arena " + (testCfg.stageIdx + 1) + "/5", 10f, 0xFF38BDF8, v -> {
            testCfg.stageIdx = (testCfg.stageIdx + 1) % GameModels.STAGES.length;
            showTestLabModal(testLabOpenedFromMatch);
        }));
        foot.addView(new View(this), new LinearLayout.LayoutParams(dp(this, 6), 1));
        foot.addView(makeDarkBtn(this, testCfg.winsNeeded == 1 ? "1 Ronde" : "Best of 3", 10f, 0xFF38BDF8, v -> {
            testCfg.winsNeeded = testCfg.winsNeeded == 1 ? 2 : 1;
            showTestLabModal(testLabOpenedFromMatch);
        }));
        foot.addView(new View(this), new LinearLayout.LayoutParams(dp(this, 6), 1));
        foot.addView(makeDarkBtn(this, "Speed " + testCfg.simSpeed + "x", 10f, 0xFFFDE047, v -> {
            testCfg.simSpeed = testCfg.simSpeed < 1.2f ? 1.5f : (testCfg.simSpeed < 1.8f ? 2.0f : 1.0f);
            showTestLabModal(testLabOpenedFromMatch);
        }));
        foot.addView(new View(this), lp(0, 1, 1f));
        foot.addView(makeGoldBtn(this, "⚔ MULAI UJI AI vs AI", 12f, v -> {
            menuOverlay.setVisibility(View.GONE);
            modalOverlay.setVisibility(View.GONE);
            modalOverlay.removeAllViews();
            gameView.startGame("ai_test", testCfg.p1Id, testCfg.p2Id);
        }));
        box.addView(foot);

        FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        flp.setMargins(dp(this, 12), dp(this, 6), dp(this, 12), dp(this, 6));
        modalOverlay.addView(box, flp);
    }

    private LinearLayout buildTestSidePanel(int side) {
        boolean isP1 = side == 1;
        String selId = isP1 ? testCfg.p1Id : testCfg.p2Id;
        int lvl = isP1 ? testCfg.p1Lvl : testCfg.p2Lvl;
        List<String> items = isP1 ? testCfg.p1Items : testCfg.p2Items;
        boolean active = testTargetSide == side;

        LinearLayout p = col(this);
        p.setPadding(dp(this, 8), dp(this, 6), dp(this, 8), dp(this, 6));
        p.setBackground(roundBox(this, 0xE0080C18, active ? (isP1 ? 0xFFFDE047 : 0xFFF87171) : 0x4494A3B8, active ? 1.6f : 1f, 10));
        p.setOnClickListener(v -> { testTargetSide = side; showTestLabModal(testLabOpenedFromMatch); });

        LinearLayout hdr = row(this);
        hdr.addView(makeLabel(this, isP1 ? "⚔ PENDEKAR 1 (AI KIRI)" : "⚔ PENDEKAR 2 (AI KANAN)", 10.5f, isP1 ? 0xFFFDE047 : 0xFFFCA5A5, true), lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        hdr.addView(makeDarkBtn(this, "Acak", 9f, 0xFF38BDF8, v -> {
            List<String> all = new ArrayList<>();
            for (GameModels.ItemDef it : GameModels.ITEMS) all.add(it.id);
            Collections.shuffle(all);
            items.clear(); items.addAll(all.subList(0, 6));
            audio.playSfx("sfx_buy");
            showTestLabModal(testLabOpenedFromMatch);
        }));
        hdr.addView(new View(this), new LinearLayout.LayoutParams(dp(this, 4), 1));
        hdr.addView(makeDarkBtn(this, "Hapus", 9f, 0xFFF87171, v -> {
            items.clear(); audio.playSfx("sfx_guard"); showTestLabModal(testLabOpenedFromMatch);
        }));
        p.addView(hdr);

        // 6 Hero mini pills (2 rows x 3)
        for (int r = 0; r < 2; r++) {
            LinearLayout rr = row(this);
            rr.setPadding(0, dp(this, 3), 0, 0);
            for (int c = 0; c < 3; c++) {
                GameModels.HeroDef h = GameModels.HEROES[r * 3 + c];
                boolean sel = h.id.equals(selId);
                TextView hb = makeLabel(this, h.name, 9.5f, sel ? (isP1 ? 0xFFFDE047 : 0xFFFCA5A5) : 0xFFCBD5E1, true);
                hb.setGravity(Gravity.CENTER);
                hb.setPadding(dp(this, 4), dp(this, 4), dp(this, 4), dp(this, 4));
                hb.setBackground(roundBox(this, sel ? (isP1 ? 0xFF2D234A : 0xFF3B1622) : 0xFF131D36, sel ? (isP1 ? 0xFFFDE047 : 0xFFF87171) : 0x4494A3B8, 1.2f, 7));
                hb.setOnClickListener(v -> {
                    if (isP1) testCfg.p1Id = h.id; else testCfg.p2Id = h.id;
                    testTargetSide = side;
                    showTestLabModal(testLabOpenedFromMatch);
                });
                LinearLayout.LayoutParams hlp = lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                if (c > 0) hlp.leftMargin = dp(this, 4);
                rr.addView(hb, hlp);
            }
            p.addView(rr);
        }

        // Level Slider
        LinearLayout lvRow = row(this);
        lvRow.setPadding(0, dp(this, 4), 0, dp(this, 2));
        TextView lvLbl = makeLabel(this, "Lv." + lvl, 10.5f, isP1 ? 0xFFFDE047 : 0xFFFCA5A5, true);
        SeekBar lvBar = new SeekBar(this);
        lvBar.setMax(14);
        lvBar.setProgress(lvl - 1);
        lvBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int prog, boolean fromUser) {
                int nl = prog + 1;
                lvLbl.setText("Lv." + nl);
                if (fromUser) { if (isP1) testCfg.p1Lvl = nl; else testCfg.p2Lvl = nl; }
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) { showTestLabModal(testLabOpenedFromMatch); }
        });
        lvRow.addView(lvLbl, new LinearLayout.LayoutParams(dp(this, 38), ViewGroup.LayoutParams.WRAP_CONTENT));
        lvRow.addView(lvBar, lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        p.addView(lvRow);

        // 6 Clickable Equipped Item Slots (tap to remove!)
        LinearLayout slots = row(this);
        for (int i = 0; i < 6; i++) {
            final int idx = i;
            FrameLayout sl = new FrameLayout(this);
            sl.setBackground(roundBox(this, 0xFF070C16, 0xFFF59E0B, 1.1f, 6));
            if (i < items.size()) {
                ImageView iv = new ImageView(this);
                Bitmap b = assets.getItemIcon(items.get(i));
                if (b != null) iv.setImageBitmap(b);
                sl.addView(iv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                sl.setOnClickListener(v -> { items.remove(idx); audio.playSfx("sfx_guard"); showTestLabModal(testLabOpenedFromMatch); });
            } else {
                TextView n = makeLabel(this, String.valueOf(i + 1), 9f, 0xFF475569, true);
                n.setGravity(Gravity.CENTER);
                sl.addView(n);
            }
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(dp(this, 28), dp(this, 28));
            slp.rightMargin = dp(this, 4);
            slots.addView(sl, slp);
        }
        p.addView(slots);

        // Live Computed Stat Preview
        GameModels.Fighter tmp = new GameModels.Fighter(GameModels.findHero(selId), isP1, 0, false, lvl, items, 1f, true);
        TextView st = makeLabel(this, "HP " + (int) tmp.maxHp + " · Atk " + Math.round(tmp.phys) + " · Mag " + Math.round(tmp.mag)
                + " · Arm " + Math.round(tmp.arm) + " · MR " + Math.round(tmp.mr) + " · Crit " + Math.round(tmp.crit * 100) + "%", 9f, 0xFF94A3B8, true);
        st.setPadding(0, dp(this, 4), 0, 0);
        p.addView(st);

        return p;
    }

    /* ==================== 5. NATIVE RESULT / AI COMPARISON OVERLAY ==================== */
    private void showResultModal(NativeGameView.MatchSummary ms) {
        lastResult = ms;
        modalOverlay.removeAllViews();
        modalOverlay.setVisibility(View.VISIBLE);
        modalOverlay.setBackgroundColor(0xD8060812);

        LinearLayout box = col(this);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setPadding(dp(this, 18), dp(this, 16), dp(this, 18), dp(this, 16));
        box.setBackground(roundBox(this, 0xF50E1426, 0xCCF59E0B, 2f, 16));

        String title;
        String sub;
        if (ms.isAiTest) {
            title = "🤖 " + (ms.p1Won ? "AI 1 (" + ms.p1Name.toUpperCase() + ")" : "AI 2 (" + ms.p2Name.toUpperCase() + ")") + " MENANG!";
            sub = "Skor Ronde " + ms.p1Wins + " - " + ms.p2Wins + " · Durasi " + String.format("%.1f", ms.fightTime) + " dtk · Lv." + ms.p1Lvl + " (" + ms.p1ItemsCount + " item) vs Lv." + ms.p2Lvl + " (" + ms.p2ItemsCount + " item)";
        } else if (ms.champion) {
            title = "🏆 PENDEKAR TERKUAT!";
            sub = "Selamat! " + ms.p1Name + " menaklukkan seluruh 5 Stage Turnamen Pendekar!";
        } else if (ms.p1Won) {
            title = "KEMENANGAN!";
            sub = ms.p1Name + " mengalahkan " + ms.p2Name + "! Hadiah +" + ms.rewardGold + "g" + (ms.leveledUp ? " · NAIK LEVEL Lv." + ms.p1Level + "!" : "");
        } else {
            title = "KALAH!";
            sub = ms.p2Name + " terlalu tangguh! Beli Pusaka baru & coba lagi!";
        }

        TextView tvT = makeLabel(this, title, 24f, ms.p1Won ? 0xFFFDE047 : 0xFFF87171, true);
        tvT.setGravity(Gravity.CENTER);
        TextView tvS = makeLabel(this, sub, 11.5f, 0xFFCBD5E1, false);
        tvS.setGravity(Gravity.CENTER);
        tvS.setPadding(0, dp(this, 4), 0, dp(this, 10));
        box.addView(tvT);
        box.addView(tvS);

        // Stats comparison card
        LinearLayout stCard = row(this);
        stCard.setPadding(dp(this, 10), dp(this, 8), dp(this, 10), dp(this, 8));
        stCard.setBackground(roundBox(this, 0xCC070A14, 0x4494A3B8, 1f, 10));
        if (ms.isAiTest) {
            stCard.addView(statBlock("Damage AI 1 (" + ms.p1Name + ")", String.valueOf(Math.round(ms.p1Dmg)),
                    Math.round(ms.p1Dmg / ms.fightTime) + " DPS · " + ms.p1Crits + " Crit · " + ms.p1Ults + " Ulti", 0xFFFDE047), lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            stCard.addView(statBlock("Sisa HP Akhir", Math.round(ms.p1Hp) + " vs " + Math.round(ms.p2Hp),
                    "Max " + Math.round(ms.p1MaxHp) + " vs " + Math.round(ms.p2MaxHp), 0xFF38BDF8), lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            stCard.addView(statBlock("Damage AI 2 (" + ms.p2Name + ")", String.valueOf(Math.round(ms.p2Dmg)),
                    Math.round(ms.p2Dmg / ms.fightTime) + " DPS · " + ms.p2Crits + " Crit · " + ms.p2Ults + " Ulti", 0xFFFCA5A5), lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        } else {
            stCard.addView(statBlock("Total Damage", String.valueOf(Math.round(ms.p1Dmg)), "", 0xFFFDE047), lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            stCard.addView(statBlock("Kombo Tertinggi", ms.maxCombo + " HITS", "", 0xFF38BDF8), lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            stCard.addView(statBlock("Hadiah Emas", "+" + ms.rewardGold + "g", "", 0xFF4ADE80), lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        box.addView(stCard, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Action Buttons Row
        LinearLayout btns = row(this);
        btns.setGravity(Gravity.CENTER);
        btns.setPadding(0, dp(this, 12), 0, 0);

        if (ms.isAiTest) {
            btns.addView(makeDarkBtn(this, "Ubah Hero & Item", 11.5f, 0xFF38BDF8, v -> showTestLabModal(false)));
        } else {
            btns.addView(makeDarkBtn(this, "🛒 Belanja Pusaka", 11.5f, 0xFF38BDF8, v -> showShopModal(true)));
        }
        btns.addView(new View(this), new LinearLayout.LayoutParams(dp(this, 8), 1));

        String nextTxt = ms.isAiTest ? "🔄 UJI ULANG"
                : (ms.champion ? "🔄 MAIN TURNAMEN LAGI"
                : (ms.p1Won && "tournament".equals(ms.gameMode) ? ("⚔ LANJUT STAGE " + (ms.stageIdx + 2) + "/5") : "🔄 TANDING ULANG"));
        btns.addView(makeGoldBtn(this, nextTxt, 12.5f, v -> {
            modalOverlay.setVisibility(View.GONE);
            modalOverlay.removeAllViews();
            gameView.nextStageOrRematch();
        }));
        btns.addView(new View(this), new LinearLayout.LayoutParams(dp(this, 8), 1));
        btns.addView(makeDarkBtn(this, "🏠 Menu Utama", 11.5f, 0xFF94A3B8, v -> {
            modalOverlay.setVisibility(View.GONE);
            modalOverlay.removeAllViews();
            gameView.returnToMenu();
            renderMainMenu();
        }));
        box.addView(btns);

        int maxW = Math.min(dp(this, 560), getResources().getDisplayMetrics().widthPixels - dp(this, 24));
        FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(maxW, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        modalOverlay.addView(box, flp);
    }

    private LinearLayout statBlock(String label, String big, String sub, int bigCol) {
        LinearLayout c = col(this);
        c.setGravity(Gravity.CENTER);
        TextView t1 = makeLabel(this, label, 9.5f, 0xFF94A3B8, true); t1.setGravity(Gravity.CENTER);
        TextView t2 = makeLabel(this, big, 16f, bigCol, true); t2.setGravity(Gravity.CENTER);
        c.addView(t1); c.addView(t2);
        if (sub != null && !sub.isEmpty()) {
            TextView t3 = makeLabel(this, sub, 8.5f, 0xFFCBD5E1, false); t3.setGravity(Gravity.CENTER);
            c.addView(t3);
        }
        return c;
    }

    /* ==================== HOST CALLBACKS FROM NATIVE GAME VIEW ==================== */
    @Override public void onOpenShop(boolean fromResult) { showShopModal(fromResult); }
    @Override public void onOpenSettings() { showSettingsModal(true); }
    @Override public void onOpenTestLab(boolean fromMatch) { showTestLabModal(fromMatch); }
    @Override public void onMatchFinished(NativeGameView.MatchSummary summary) { showResultModal(summary); }
    @Override public void onBackToMenu() {
        modalOverlay.setVisibility(View.GONE);
        modalOverlay.removeAllViews();
        renderMainMenu();
    }

    /* ==================== ANDROID LIFECYCLE & FULLSCREEN ==================== */
    private void applyImmersive() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            getWindow().setDecorFitsSystemWindows(false);
            WindowInsetsController ctrl = getWindow().getInsetsController();
            if (ctrl != null) {
                ctrl.hide(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
                ctrl.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
            @SuppressWarnings("deprecation")
            int flags = View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    | View.SYSTEM_UI_FLAG_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN;
            getWindow().getDecorView().setSystemUiVisibility(flags);
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) applyImmersive();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (gameView != null) {
            if (gameView.state != NativeGameView.STATE_MENU) gameView.paused = true;
            gameView.stopLoop();
        }
        if (audio != null) audio.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        applyImmersive();
        if (gameView != null) gameView.startLoop();
        if (audio != null) audio.onResume();
    }

    @Override
    public void onBackPressed() {
        if (modalOverlay.getVisibility() == View.VISIBLE) {
            if (openedShopFromResult && lastResult != null) {
                closeShopModal();
            } else if (gameView.state == NativeGameView.STATE_RESULT) {
                modalOverlay.setVisibility(View.GONE);
                gameView.returnToMenu();
                renderMainMenu();
            } else {
                closeModalResume(gameView.state != NativeGameView.STATE_MENU);
            }
            return;
        }
        if (gameView.state != NativeGameView.STATE_MENU) {
            gameView.paused = true;
            showSettingsModal(true);
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastBackMs < 2000L) {
            finish();
        } else {
            lastBackMs = now;
            Toast.makeText(this, "Tekan Kembali sekali lagi untuk keluar", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onDestroy() {
        if (gameView != null) gameView.stopLoop();
        if (audio != null) audio.release();
        super.onDestroy();
    }
}
