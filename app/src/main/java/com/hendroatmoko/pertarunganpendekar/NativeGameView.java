package com.hendroatmoko.pertarunganpendekar;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.Build;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * 100% Native Android SurfaceView 60 FPS Fighting Engine, Full-Bleed Arena Renderer,
 * Code-Animated Wuxia HUD, and Multi-Touch Action RPG Controls (Zero WebView!).
 */
public final class NativeGameView extends SurfaceView implements SurfaceHolder.Callback, Runnable {

    public interface HostCallbacks {
        void onOpenShop(boolean fromResult);
        void onOpenSettings();
        void onOpenTestLab(boolean fromMatch);
        void onMatchFinished(MatchSummary summary);
        void onBackToMenu();
    }

    public static final class MatchSummary {
        public boolean p1Won, champion, isAiTest, leveledUp;
        public String p1Name, p2Name, gameMode;
        public int p1Wins, p2Wins, stageIdx, p1Level, rewardGold, maxCombo;
        public int p1ItemsCount, p2ItemsCount, p1Lvl, p2Lvl;
        public float p1Dmg, p2Dmg, p1Hp, p1MaxHp, p2Hp, p2MaxHp, fightTime;
        public int p1Crits, p2Crits, p1Ults, p2Ults;
    }

    private static final float STAGE_W = 1280f;
    private static final float STAGE_H = 720f;
    private static final float GROUND_Y = 585f;

    public static final int STATE_MENU = 0;
    public static final int STATE_INTRO = 1;
    public static final int STATE_FIGHT = 2;
    public static final int STATE_KO = 3;
    public static final int STATE_RESULT = 4;

    private final AssetStore assets;
    private final AudioEngine audio;
    private final GameModels.GameConfig cfg;
    private final GameModels.TestLabConfig testCfg;
    private final HostCallbacks callbacks;
    private final WuxiaBarRenderer barRenderer = new WuxiaBarRenderer();

    private Thread loopThread;
    private volatile boolean running = false;
    private volatile boolean surfaceReady = false;

    // Match State
    public volatile int state = STATE_MENU;
    public volatile boolean paused = false;
    public String gameMode = "tournament"; // tournament | duel | ai_test
    public String selP1 = "bastion", selP2 = "kael";
    public int stageIdx = 0, roundNum = 1, p1Wins = 0, p2Wins = 0;
    public float timer = 99f, simSpeed = 1f;
    public int gold = 450, p1Level = 1, p1Exp = 0, p1MaxExp = 160;
    public final List<String> p1Items = new ArrayList<>();
    private final List<String> tournOrder = new ArrayList<>();

    public GameModels.Fighter p1, p2;
    private float totalDmg, p1Dmg, p2Dmg, fightTime;
    private int combo, maxCombo, p1Crits, p2Crits, p1Ults, p2Ults;
    private float comboTimer, hitStop, slowMo = 1f, shake, ultFlash, phaseTimer, bannerTimer;
    private String bannerBig = "", bannerSub = "";
    private float clock = 0f, menuPvAcc = 0f;
    private int menuPvFrame = 0;

    // Projectiles, VFX, Floating Text, Sparks
    private static final class Proj {
        GameModels.Fighter atk, target;
        float x, y, vx, dmg, r, stun;
        String type; int col; boolean canCrit, dead;
    }
    private static final class Vfx {
        String key; float x, y, size, life, maxLife;
    }
    private static final class FloatTxt {
        float x, y, size, life; String text; int col;
    }
    private static final class Spark {
        float x, y, vx, vy, sz, life; int col;
    }
    private final List<Proj> projectiles = new ArrayList<>();
    private final List<Vfx> vfxs = new ArrayList<>();
    private final List<FloatTxt> floats = new ArrayList<>();
    private final List<Spark> sparks = new ArrayList<>();

    // Multi-Touch Hitboxes (computed dynamically per screen size!)
    private static final class TouchBtn {
        String id, label, sub;
        float cx, cy, r;
        RectF rect = new RectF();
        boolean isCircle = true;
        int colFill, colStroke;
    }
    private final List<TouchBtn> touchBtns = new ArrayList<>();
    private int leftPtrId = -1, rightPtrId = -1, guardPtrId = -1;
    private boolean holdLeft = false, holdRight = false, holdGuard = false;
    private int lastW = 0, lastH = 0;

    // Reusable Paints, Rects & Pre-Baked Caches (ZERO GC allocations per frame!)
    private static final float[] PILLAR_XS = {125f, 1155f};
    private final Paint pFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pTxt = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pBmp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint pGlow = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Path mtnPath = new Path();
    private final Rect srcRect = new Rect();
    private final RectF dstRect = new RectF();

    private Bitmap bgCache;
    private int bgCacheW = -1, bgCacheH = -1, bgCacheStage = -1;
    private final Bitmap glowGoldBmp = WuxiaBarRenderer.makeGlowBitmap(0xFFFDE047);
    private final Bitmap glowOrangeBmp = WuxiaBarRenderer.makeGlowBitmap(0xFFFB923C);
    private final Bitmap glowCyanBmp = WuxiaBarRenderer.makeGlowBitmap(0xFF38BDF8);
    private LinearGradient centerClockGrad;
    private float centerClockGradH = -1f;

    public NativeGameView(Context ctx, AssetStore assets, AudioEngine audio,
                          GameModels.GameConfig cfg, GameModels.TestLabConfig testCfg,
                          HostCallbacks callbacks) {
        super(ctx);
        this.assets = assets;
        this.audio = audio;
        this.cfg = cfg;
        this.testCfg = testCfg;
        this.callbacks = callbacks;

        getHolder().addCallback(this);
        setFocusable(true);
        pStroke.setStyle(Paint.Style.STROKE);
        pTxt.setFakeBoldText(true);
        pTxt.setTextAlign(Paint.Align.CENTER);
    }

    public void setMenuHero(String heroId) {
        this.selP1 = heroId;
        GameModels.HeroDef h = GameModels.findHero(heroId);
        assets.pinActiveHeroes(h.folder, "");
    }

    public synchronized void startGame(String mode, String p1Id, String p2Id) {
        this.gameMode = mode;
        this.selP1 = p1Id;
        this.selP2 = p2Id;
        this.paused = false;
        this.stageIdx = "ai_test".equals(mode) ? testCfg.stageIdx : 0;
        this.gold = "ai_test".equals(mode) ? 0 : 450;
        this.p1Level = "ai_test".equals(mode) ? testCfg.p1Lvl : 1;
        this.p1Exp = 0; this.p1MaxExp = 160;
        this.p1Items.clear();
        if ("ai_test".equals(mode)) this.p1Items.addAll(testCfg.p1Items);
        this.totalDmg = 0; this.maxCombo = 0;
        this.simSpeed = "ai_test".equals(mode) ? testCfg.simSpeed : 1f;

        tournOrder.clear();
        for (GameModels.HeroDef h : GameModels.HEROES) {
            if (!h.id.equals(p1Id)) tournOrder.add(h.id);
        }
        startStage();
    }

    public synchronized void startStage() {
        roundNum = 1; p1Wins = 0; p2Wins = 0;
        p1Dmg = 0; p2Dmg = 0; p1Crits = 0; p2Crits = 0; p1Ults = 0; p2Ults = 0; fightTime = 0;
        startRound();
    }

    public synchronized void nextStageOrRematch() {
        paused = false;
        if ("ai_test".equals(gameMode)) {
            startGame("ai_test", testCfg.p1Id, testCfg.p2Id);
            return;
        }
        if ("tournament".equals(gameMode) && p1Wins >= 2) {
            if (stageIdx >= 4) { startGame("tournament", selP1, selP2); return; }
            stageIdx++;
        }
        startStage();
    }

    public synchronized void returnToMenu() {
        state = STATE_MENU;
        paused = false;
        clearTouchHolds();
        audio.playBgm("bgm_menu");
    }

    public synchronized void refreshPlayerItemsFromShop() {
        if (p1 != null) {
            p1.items.clear();
            p1.items.addAll(p1Items);
            p1.computeStats(false);
        }
    }

    public synchronized void startRound() {
        boolean isAiTest = "ai_test".equals(gameMode);
        GameModels.HeroDef d1 = GameModels.findHero(isAiTest ? testCfg.p1Id : selP1);
        String oppId = isAiTest ? testCfg.p2Id
                : ("tournament".equals(gameMode) ? tournOrder.get(stageIdx % tournOrder.size()) : selP2);
        GameModels.HeroDef d2 = GameModels.findHero(oppId);

        assets.pinActiveHeroes(d1.folder, d2.folder);

        float diffMul = "easy".equals(cfg.difficulty) ? 0.78f : ("hard".equals(cfg.difficulty) ? 1.24f : 1.0f);
        float aiScale = isAiTest ? 1.0f : (("tournament".equals(gameMode) ? (0.86f + stageIdx * 0.14f) : 1.0f) * diffMul);
        int lv1 = isAiTest ? testCfg.p1Lvl : p1Level;
        int lv2 = isAiTest ? testCfg.p2Lvl : Math.max(1, stageIdx + 1);
        List<String> it1 = isAiTest ? testCfg.p1Items : p1Items;
        List<String> it2 = new ArrayList<>();
        if (isAiTest) it2.addAll(testCfg.p2Items);
        else if ("tournament".equals(gameMode)) {
            for (int i = 0; i < Math.min(stageIdx, GameModels.ITEMS.length); i++) it2.add(GameModels.ITEMS[i].id);
        }

        p1 = new GameModels.Fighter(d1, true, 320f, false, lv1, it1, 1.0f, isAiTest);
        p2 = new GameModels.Fighter(d2, false, 960f, true, lv2, it2, aiScale, true);

        timer = 99f;
        projectiles.clear(); vfxs.clear(); floats.clear(); sparks.clear();
        combo = 0; comboTimer = 0; slowMo = 1f; hitStop = 0; ultFlash = 0;
        clearTouchHolds();
        state = STATE_INTRO;
        phaseTimer = 1.35f;

        GameModels.StageTheme stg = GameModels.STAGES[stageIdx % GameModels.STAGES.length];
        int winsNeed = isAiTest ? testCfg.winsNeeded : 2;
        boolean finalRnd = winsNeed >= 2 && p1Wins == winsNeed - 1 && p2Wins == winsNeed - 1;
        showBanner(finalRnd ? "RONDE PENENTUAN" : ("RONDE " + roundNum), d1.name + " VS " + d2.name + " · " + stg.name, 1.35f);

        audio.playBgm("bgm_fight");
        if (finalRnd) audio.playVoice("voice_final_round");
        else if (roundNum == 1 && stageIdx == 0 && !isAiTest) audio.playVoice("voice_welcome");
        else if (roundNum == 2) audio.playVoice("voice_round2");
        else audio.playVoice("voice_round1");

        lastW = 0; // Force touch button layout refresh for new mode
    }

    private void showBanner(String big, String sub, float dur) {
        bannerBig = big; bannerSub = sub; bannerTimer = dur;
    }

    private void clearTouchHolds() {
        leftPtrId = -1; rightPtrId = -1; guardPtrId = -1;
        holdLeft = false; holdRight = false; holdGuard = false;
    }

    /* ==================== COMBAT ENGINE ==================== */
    private void addFloat(float x, float y, String txt, int col, float sz) {
        if (!cfg.showFloats) return;
        FloatTxt ft = new FloatTxt();
        ft.x = x; ft.y = y; ft.text = txt; ft.col = col; ft.size = sz; ft.life = 0.95f;
        floats.add(ft);
    }

    private void spawnSparks(float x, float y, int col, int n) {
        int cnt = cfg.highParticles ? n : Math.max(2, n / 3);
        for (int i = 0; i < cnt; i++) {
            double a = Math.random() * Math.PI * 2;
            float s = 120f + (float) Math.random() * 260f;
            Spark sp = new Spark();
            sp.x = x; sp.y = y; sp.vx = (float) Math.cos(a) * s; sp.vy = (float) Math.sin(a) * s - 80f;
            sp.col = col; sp.life = 0.35f + (float) Math.random() * 0.2f; sp.sz = 4f + (float) Math.random() * 4f;
            sparks.add(sp);
        }
    }

    private void spawnVfx(String key, float x, float y, float size, float dur) {
        Vfx v = new Vfx();
        v.key = key; v.x = x; v.y = y; v.size = size; v.life = dur; v.maxLife = dur;
        vfxs.add(v);
    }

    private void dealHit(GameModels.Fighter atk, GameModels.Fighter def, float rawDmg,
                         String type, float knockX, float stunDur, boolean isUlt, boolean canCrit) {
        if (!def.alive || state != STATE_FIGHT) return;
        float dmg = rawDmg;
        boolean isCrit = false;

        if (atk.hasItem("blade_of_despair") && def.hp / def.maxHp < 0.5f) dmg *= 1.25f;
        if (canCrit && Math.random() < atk.crit) { isCrit = true; dmg *= (1.7f + atk.critDmg); }
        if (atk.hasItem("glowing_wand") && "mag".equals(type)) dmg += def.maxHp * 0.03f;
        if (atk.hasItem("windtalker") && canCrit) dmg += 40f;
        if (atk.endlessT > 0 && canCrit) { atk.endlessT = 0; dmg += atk.phys * 0.6f; }
        if (atk.hasItem("dire_hit") && def.hp / def.maxHp < 0.4f) dmg += 110f;
        if (def.hasItem("antique_cuirass") && "phys".equals(type)) dmg *= 0.82f;
        if (def.hasItem("athenas_shield") && "mag".equals(type)) dmg *= 0.75f;

        if ("phys".equals(type)) dmg *= 100f / (100f + Math.max(0f, def.arm - atk.pPen));
        else if ("mag".equals(type)) dmg *= 100f / (100f + Math.max(0f, def.mr - atk.mPen));

        boolean blocked = def.guarding && !isUlt && !"true".equals(type);
        if (blocked) {
            dmg *= 0.35f; knockX *= 0.4f; stunDur = 0f;
            addFloat(def.x, def.y - 190f, "TANGKIS!", 0xFF38BDF8, 22f);
            spawnSparks(def.x, def.y - 110f, 0xFF38BDF8, 8);
            audio.playSfx("sfx_guard");
        }

        if (def.shield > 0) {
            float ab = Math.min(def.shield, dmg);
            def.shield -= ab; dmg -= ab;
        }
        def.hp -= dmg;

        float pushDir = (def.x >= atk.x) ? 1f : -1f;
        def.vx = pushDir * knockX;
        if (stunDur > 0) def.stunT = Math.max(def.stunT, stunDur);

        atk.mana = Math.min(atk.maxMana, atk.mana + 18f);
        if (atk.ls > 0 && "phys".equals(type)) {
            atk.hp = Math.min(atk.maxHp, atk.hp + dmg * atk.ls * (atk.hasItem("oracle") ? 1.35f : 1f));
        }

        if (atk.isP1) {
            p1Dmg += dmg; if (isCrit) p1Crits++;
            totalDmg += dmg; if (!atk.isAI) gold += Math.round(dmg * 0.08f) + 4;
            combo++; comboTimer = 2.0f; maxCombo = Math.max(maxCombo, combo);
        } else {
            p2Dmg += dmg; if (isCrit) p2Crits++;
        }

        int col = "true".equals(type) ? 0xFFFFFFFF : (isCrit ? 0xFFFDE047 : ("mag".equals(type) ? 0xFFC084FC : 0xFFF87171));
        addFloat(def.x + ((float) Math.random() - 0.5f) * 40f, def.y - 165f,
                (isCrit ? "CRIT! " : "") + Math.round(dmg), col, isCrit || isUlt ? 32f : 24f);
        spawnSparks(def.x, def.y - 110f, isCrit ? 0xFFFDE047 : atk.def.accentColor, isUlt ? 24 : 12);
        if (cfg.hitStopFx) hitStop = isUlt ? 0.09f : (isCrit ? 0.055f : 0.032f);
        if (cfg.shake) shake = Math.max(shake, isUlt ? 16f : (isCrit ? 9f : 4f));
        audio.playSfx(isUlt ? "sfx_ult" : (isCrit ? "sfx_crit" : "sfx_hit"));

        if (def.hp <= 0f) {
            if (def.hasItem("immortality") && !def.immortalUsed) {
                def.immortalUsed = true;
                def.hp = def.maxHp * 0.35f;
                def.delayedHp = def.hp;
                def.shield += 320f;
                spawnVfx("level_up", def.x, def.y - 120f, 260f, 0.7f);
                addFloat(def.x, def.y - 210f, "IMMORTALITY!", 0xFFFDE047, 28f);
                audio.playSfx("sfx_heal");
                return;
            }
            triggerKO(atk, def);
        }
    }

    private void triggerKO(GameModels.Fighter winner, GameModels.Fighter loser) {
        loser.hp = 0f; loser.alive = false;
        loser.setAnim("dead", 99f, 8f, false);
        winner.setAnim("freestyle", 99f, 10f, true);
        state = STATE_KO;
        slowMo = cfg.hitStopFx ? 0.35f : 1.0f;
        phaseTimer = 2.6f;
        if (cfg.shake) shake = 18f;
        if (winner.isP1) p1Wins++; else p2Wins++;
        showBanner("K.O.!", winner.def.name.toUpperCase() + " MEMENANGKAN RONDE " + roundNum + "!", 2.5f);
        audio.playSfx("sfx_ko");
        audio.playVoice("voice_ko");
    }

    private boolean doAttack(GameModels.Fighter f, GameModels.Fighter opp) {
        if (state != STATE_FIGHT || !f.alive || f.stunT > 0 || f.atkCd > 0) return false;
        f.guarding = false; f.aiGuardT = 0; f.atkCd = 0.44f;
        if (Math.abs(opp.x - f.x) > 2f) f.facingLeft = opp.x < f.x;
        f.setAnim("attack", 0.38f, 17f, false);
        float d = Math.abs(f.x - opp.x);
        if (f.def.ranged) {
            float dir = f.facingLeft ? -1f : 1f;
            Proj pr = new Proj();
            pr.atk = f; pr.target = opp; pr.x = f.x + dir * 55f; pr.y = f.y - 115f; pr.vx = dir * 760f;
            boolean isMage = "Mage".equals(f.def.role);
            pr.dmg = isMage ? Math.max(f.phys, f.mag * 0.72f) : f.phys;
            pr.type = isMage ? "mag" : "phys"; pr.col = f.def.accentColor; pr.r = 14f; pr.canCrit = !isMage;
            projectiles.add(pr);
            audio.playSfx("sfx_attack");
        } else if (d <= f.rng + 25f && Math.abs(f.y - opp.y) < 110f) {
            audio.playSfx("sfx_attack");
            dealHit(f, opp, f.phys, "phys", 180f, 0.14f, false, true);
        } else {
            audio.playSfx("sfx_attack");
        }
        return true;
    }

    private boolean doSkill(GameModels.Fighter f, GameModels.Fighter opp, int idx) {
        if (state != STATE_FIGHT || !f.alive || f.stunT > 0) return false;
        GameModels.SkillDef sk = f.def.skills[idx];
        if (sk == null || f.skCds[idx] > 0) return false;
        if (f.mana < sk.mana) {
            if (f.isP1 && !f.isAI) addFloat(f.x, f.y - 185f, "Chi / Mana Kurang!", 0xFF38BDF8, 20f);
            return false;
        }
        f.guarding = false; f.aiGuardT = 0; f.mana -= sk.mana; f.skCds[idx] = sk.cd;
        if (f.hasItem("endless_battle")) f.endlessT = 4.0f;
        if (Math.abs(opp.x - f.x) > 2f) f.facingLeft = opp.x < f.x;
        float dir = f.facingLeft ? -1f : 1f;
        f.setAnim(idx == 0 ? "skill1" : (idx == 1 ? "skill2" : "skill3"), idx == 2 ? 0.72f : 0.50f, 12f, false);

        float power = sk.base + f.phys * sk.physScale + f.mag * sk.magScale + (f.lvl - 1) * 24f;
        float oracleM = f.hasItem("oracle") ? 1.35f : 1.0f;

        if (sk.dash > 0) {
            float gap = Math.max(0f, Math.abs(opp.x - f.x) - 85f);
            f.vx = dir * Math.min(sk.dash * 2.6f, gap * 5.2f + 120f);
        }
        if (sk.shield > 0) {
            int sh = Math.round(sk.shield * oracleM);
            f.shield += sh;
            addFloat(f.x, f.y - 190f, "+" + sh + " SHIELD", 0xFFBAE6FD, 21f);
        }
        if (sk.healPct > 0) {
            int hl = Math.round(f.maxHp * sk.healPct * oracleM);
            f.hp = Math.min(f.maxHp, f.hp + hl);
            addFloat(f.x, f.y - 195f, "+" + hl + " HP", 0xFF4ADE80, 22f);
        }

        if (idx == 2) {
            ultFlash = 0.55f;
            if (f.isP1) p1Ults++; else p2Ults++;
            spawnVfx(f.def.ultFx, opp.x, opp.y - 115f, 360f, 0.80f);
            audio.playSfx("sfx_ult");
            audio.playVoice("ult_" + f.def.id);
            if (Math.abs(f.x - opp.x) <= ((f.def.ranged || sk.aoe) ? 780f : 420f)) {
                dealHit(f, opp, power, sk.type, 380f, sk.stun > 0 ? sk.stun : 0.55f, true, false);
            }
            return true;
        }

        audio.playSfx("sfx_skill");
        if (sk.proj) {
            Proj pr = new Proj();
            pr.atk = f; pr.target = opp; pr.x = f.x + dir * 60f; pr.y = f.y - 115f; pr.vx = dir * 840f;
            pr.dmg = power; pr.type = sk.type; pr.col = f.def.accentColor; pr.r = 22f; pr.stun = sk.stun; pr.canCrit = false;
            projectiles.add(pr);
        } else if (Math.abs(f.x - opp.x) <= (sk.aoe ? 540f : f.rng + 170f)) {
            dealHit(f, opp, power, sk.type, 260f, sk.stun > 0 ? sk.stun : 0.25f, false, false);
        }
        return true;
    }

    private void playerJump() {
        if (state == STATE_FIGHT && p1 != null && !p1.isAI && p1.alive && p1.onGround && p1.stunT <= 0) {
            p1.vy = -660f; p1.onGround = false;
            audio.playSfx("sfx_jump");
        }
    }

    private void playerDash() {
        if (state == STATE_FIGHT && p1 != null && !p1.isAI && p1.alive && p1.dashCd <= 0 && p1.stunT <= 0) {
            p1.dashCd = 2.6f;
            float dir = holdLeft ? -1f : (holdRight ? 1f : (p1.facingLeft ? -1f : 1f));
            p1.vx = dir * 780f;
            spawnSparks(p1.x, p1.y - 80f, 0xFF38BDF8, 10);
            audio.playSfx("sfx_dash");
        }
    }

    private void playerMeditate() {
        if (state == STATE_FIGHT && p1 != null && !p1.isAI && p1.alive && p1.chiCd <= 0 && p1.stunT <= 0) {
            p1.chiCd = 7f;
            p1.mana = Math.min(p1.maxMana, p1.mana + p1.maxMana * 0.38f);
            p1.setAnim("recall", 0.75f, 11f, false);
            addFloat(p1.x, p1.y - 190f, "+CHI MANA!", 0xFF38BDF8, 22f);
            audio.playSfx("sfx_heal");
        }
    }

    private void playerHeal() {
        if (state == STATE_FIGHT && p1 != null && !p1.isAI && p1.alive && p1.healCd <= 0 && p1.stunT <= 0) {
            p1.healCd = 14f;
            int hl = Math.round(p1.maxHp * 0.24f * (p1.hasItem("oracle") ? 1.35f : 1f));
            p1.hp = Math.min(p1.maxHp, p1.hp + hl);
            p1.setAnim("heal", 0.78f, 11f, false);
            addFloat(p1.x, p1.y - 195f, "+" + hl + " HP", 0xFF4ADE80, 23f);
            audio.playSfx("sfx_heal");
        }
    }

    private void updateFighter(GameModels.Fighter f, GameModels.Fighter opp, float dt) {
        f.atkCd = Math.max(0f, f.atkCd - dt);
        for (int i = 0; i < 3; i++) f.skCds[i] = Math.max(0f, f.skCds[i] - dt);
        f.dashCd = Math.max(0f, f.dashCd - dt);
        f.healCd = Math.max(0f, f.healCd - dt);
        f.chiCd = Math.max(0f, f.chiCd - dt);
        f.stunT = Math.max(0f, f.stunT - dt);
        f.endlessT = Math.max(0f, f.endlessT - dt);
        f.aiGuardT = Math.max(0f, f.aiGuardT - dt);
        if (f.alive) f.mana = Math.min(f.maxMana, f.mana + f.mpRegen * dt);

        // Smooth delayed damage trail ("ghost bar") drain!
        if (f.delayedHp > f.hp) {
            f.delayedHp = Math.max(f.hp, f.delayedHp - (f.maxHp * 0.42f + (f.delayedHp - f.hp) * 2.2f) * dt);
        } else {
            f.delayedHp = f.hp;
        }

        // Advance 8-frame animation
        f.acc += dt * f.fps;
        while (f.acc >= 1f) {
            f.acc -= 1f;
            if (f.frame < 7) f.frame++;
            else if (f.loop) f.frame = 0;
        }

        // Physics
        f.vy += 1750f * dt;
        f.x += f.vx * dt; f.y += f.vy * dt;
        f.vx *= (float) Math.pow(0.001, dt);
        if (f.y >= GROUND_Y) { f.y = GROUND_Y; f.vy = 0f; f.onGround = true; }
        f.x = Math.max(85f, Math.min(STAGE_W - 85f, f.x));

        if (!f.alive || state != STATE_FIGHT) return;
        if (Math.abs(opp.x - f.x) > 8f) f.facingLeft = opp.x < f.x;

        float moveDir = 0f;
        f.guarding = false;
        if (f.stunT <= 0f && f.lockT <= 0f) {
            if (f.isP1 && !f.isAI) {
                if (holdLeft) moveDir -= 1f;
                if (holdRight) moveDir += 1f;
                if (holdGuard) { f.guarding = true; moveDir = 0f; }
            } else if (f.aiGuardT > 0f) {
                f.guarding = true; moveDir = 0f;
            } else {
                // Smart Tactical Fighting AI (identical & fair for both AI 1 & AI 2!)
                f.aiThinkT -= dt;
                float dist = Math.abs(f.x - opp.x);
                float toOpp = (opp.x >= f.x) ? 1f : -1f;
                float prefDist = f.def.ranged ? 340f : 125f;
                if (dist > prefDist + 30f) moveDir = toOpp;
                else if (f.def.ranged && dist < 170f) {
                    float back = -toOpp;
                    boolean cornered = (back < 0 && f.x <= 105f) || (back > 0 && f.x >= STAGE_W - 105f);
                    moveDir = cornered ? 0f : back;
                }

                if (f.aiThinkT <= 0f) {
                    float diffDelay = "easy".equals(cfg.difficulty) ? 0.22f : ("hard".equals(cfg.difficulty) ? -0.14f : 0f);
                    float stageBonus = "tournament".equals(gameMode) ? stageIdx * 0.06f : 0.08f;
                    f.aiThinkT = Math.max(0.16f, 0.50f - stageBonus + diffDelay);
                    double r = Math.random();
                    boolean acted = false;
                    if (opp.lockT > 0.15f && dist < 240f && r < 0.28) {
                        f.aiGuardT = 0.42f; f.guarding = true; acted = true;
                    } else if (f.hp / f.maxHp < 0.35f && f.healCd <= 0 && r < 0.50) {
                        f.healCd = 16f;
                        int hl = Math.round(f.maxHp * 0.20f * (f.hasItem("oracle") ? 1.35f : 1f));
                        f.hp = Math.min(f.maxHp, f.hp + hl);
                        f.setAnim("heal", 0.75f, 10f, false);
                        addFloat(f.x, f.y - 190f, "+" + hl + " HP", 0xFF4ADE80, 21f);
                        audio.playSfx("sfx_heal");
                        acted = true;
                    } else if (f.mana / f.maxMana < 0.22f && f.chiCd <= 0 && dist > 230f && r < 0.45) {
                        f.chiCd = 8f; f.mana = Math.min(f.maxMana, f.mana + f.maxMana * 0.35f);
                        f.setAnim("recall", 0.7f, 11f, false);
                        addFloat(f.x, f.y - 185f, "+CHI!", 0xFF38BDF8, 19f);
                        acted = true;
                    } else if (f.skCds[2] <= 0 && f.mana >= f.def.skills[2].mana && dist < (f.def.ranged ? 650f : 320f) && r < 0.38) {
                        acted = doSkill(f, opp, 2);
                    } else if (f.skCds[1] <= 0 && f.mana >= f.def.skills[1].mana && dist < (f.def.ranged ? 540f : 250f) && r < 0.44) {
                        acted = doSkill(f, opp, 1);
                    } else if (f.skCds[0] <= 0 && f.mana >= f.def.skills[0].mana && dist < (f.def.ranged ? 540f : 240f) && r < 0.54) {
                        acted = doSkill(f, opp, 0);
                    } else if (dist <= f.rng + 35f) {
                        acted = doAttack(f, opp);
                    } else if (!f.def.ranged && f.dashCd <= 0 && dist > 270f && r < 0.24) {
                        f.dashCd = 3.2f; f.vx = toOpp * 680f;
                        spawnSparks(f.x, f.y - 80f, 0xFF38BDF8, 8);
                        audio.playSfx("sfx_dash"); acted = true;
                    } else if (f.def.ranged && f.dashCd <= 0 && dist < 150f && r < 0.28) {
                        float back = -toOpp;
                        if (!((back < 0 && f.x <= 150f) || (back > 0 && f.x >= STAGE_W - 150f))) {
                            f.dashCd = 3.4f; f.vx = back * 620f;
                            spawnSparks(f.x, f.y - 80f, 0xFF38BDF8, 8);
                            audio.playSfx("sfx_dash"); acted = true;
                        }
                    } else if (r < 0.12 && f.onGround) {
                        f.vy = -620f; f.onGround = false;
                    }
                    if (acted || f.lockT > 0) moveDir = 0f;
                }
            }
        }

        if (moveDir != 0f && f.lockT <= 0f) {
            f.x = Math.max(85f, Math.min(STAGE_W - 85f, f.x + moveDir * f.spd * dt));
        }
        if (Math.abs(opp.x - f.x) > 8f) f.facingLeft = opp.x < f.x;

        if (f.lockT > 0f) f.lockT -= dt;
        else {
            String want = moveDir != 0f ? "walk" : "idle";
            if (!want.equals(f.anim)) f.setAnim(want, 0f, "walk".equals(want) ? 12f : 8f, true);
        }
    }

    private synchronized void step(float rawDt) {
        clock += rawDt;
        if (state == STATE_MENU) {
            menuPvAcc += rawDt * 10f;
            while (menuPvAcc >= 1f) { menuPvAcc -= 1f; menuPvFrame = (menuPvFrame + 1) % 8; }
            return;
        }
        if (paused || state == STATE_RESULT || p1 == null || p2 == null) return;

        float spdMul = "ai_test".equals(gameMode) ? simSpeed : 1f;
        float sRaw = rawDt * spdMul;
        if (hitStop > 0f) { hitStop -= sRaw; return; }
        float dt = sRaw * slowMo;

        shake = Math.max(0f, shake - rawDt * 34f);
        ultFlash = Math.max(0f, ultFlash - sRaw);
        if (bannerTimer > 0f) bannerTimer -= rawDt;
        if (comboTimer > 0f) { comboTimer -= sRaw; if (comboTimer <= 0f) combo = 0; }

        if (state == STATE_INTRO) {
            phaseTimer -= sRaw;
            if (phaseTimer <= 0f) {
                state = STATE_FIGHT;
                showBanner("BERTARUNG!", "ai_test".equals(gameMode) ? "Simulasi AI vs AI Dimulai!" : "Gunakan Jurus & Tangkisan!", 0.9f);
                audio.playVoice("voice_fight");
            }
        } else if (state == STATE_FIGHT) {
            timer -= dt; fightTime += dt;
            if (timer <= 0f) {
                timer = 0f;
                if (p1.hp >= p2.hp) triggerKO(p1, p2); else triggerKO(p2, p1);
            }
        } else if (state == STATE_KO) {
            phaseTimer -= sRaw;
            if (phaseTimer <= 0f) {
                slowMo = 1f;
                int winsNeed = "ai_test".equals(gameMode) ? testCfg.winsNeeded : 2;
                if (p1Wins >= winsNeed || p2Wins >= winsNeed) finishMatch(p1Wins >= winsNeed);
                else { roundNum++; startRound(); }
                return;
            }
        }

        updateFighter(p1, p2, dt);
        updateFighter(p2, p1, dt);

        // Anti-overlap body pushbox
        if (state == STATE_FIGHT && p1.alive && p2.alive && Math.abs(p1.y - p2.y) < 95f) {
            float dx = p2.x - p1.x;
            float minGap = 78f;
            if (Math.abs(dx) < minGap) {
                float sign = dx == 0f ? (p1.facingLeft ? -1f : 1f) : (dx > 0f ? 1f : -1f);
                float push = (minGap - Math.abs(dx)) * 0.5f;
                p1.x = Math.max(85f, Math.min(STAGE_W - 85f, p1.x - sign * push));
                p2.x = Math.max(85f, Math.min(STAGE_W - 85f, p2.x + sign * push));
                p1.facingLeft = p2.x < p1.x;
                p2.facingLeft = p1.x < p2.x;
            }
        }

        // Projectiles
        for (Iterator<Proj> it = projectiles.iterator(); it.hasNext(); ) {
            Proj p = it.next();
            p.x += p.vx * dt;
            if (p.x < -60 || p.x > STAGE_W + 60) { it.remove(); continue; }
            if (p.target.alive && Math.abs(p.x - p.target.x) < 55f && Math.abs(p.y - (p.target.y - 115f)) < 95f) {
                dealHit(p.atk, p.target, p.dmg, p.type, 190f, p.stun > 0 ? p.stun : 0.12f, false, p.canCrit);
                it.remove();
            }
        }
        for (Iterator<Vfx> it = vfxs.iterator(); it.hasNext(); ) {
            Vfx v = it.next(); v.life -= dt; if (v.life <= 0) it.remove();
        }
        for (Iterator<FloatTxt> it = floats.iterator(); it.hasNext(); ) {
            FloatTxt f = it.next(); f.life -= rawDt; f.y -= 52f * rawDt; if (f.life <= 0) it.remove();
        }
        for (Iterator<Spark> it = sparks.iterator(); it.hasNext(); ) {
            Spark s = it.next(); s.life -= rawDt; s.x += s.vx * rawDt; s.y += s.vy * rawDt; s.vy += 650f * rawDt;
            if (s.life <= 0) it.remove();
        }
    }

    private void finishMatch(boolean p1Won) {
        state = STATE_RESULT;
        boolean isAiTest = "ai_test".equals(gameMode);
        int rewGold = 0;
        boolean lvlUp = false;
        if (!isAiTest) {
            rewGold = p1Won ? (320 + stageIdx * 110) : 140;
            int rewExp = p1Won ? 165 : 70;
            gold += rewGold; p1Exp += rewExp;
            while (p1Exp >= p1MaxExp && p1Level < 15) {
                p1Exp -= p1MaxExp; p1Level++; p1MaxExp = Math.round(p1MaxExp * 1.25f); lvlUp = true;
            }
        }
        boolean champ = p1Won && "tournament".equals(gameMode) && stageIdx >= 4;
        audio.playVoice(champ ? "voice_champion" : (p1Won || isAiTest ? "voice_victory" : "voice_defeat"));

        MatchSummary ms = new MatchSummary();
        ms.p1Won = p1Won; ms.champion = champ; ms.isAiTest = isAiTest; ms.leveledUp = lvlUp;
        ms.gameMode = gameMode; ms.p1Name = p1.def.name; ms.p2Name = p2.def.name;
        ms.p1Wins = p1Wins; ms.p2Wins = p2Wins; ms.stageIdx = stageIdx; ms.p1Level = p1Level;
        ms.rewardGold = rewGold; ms.maxCombo = maxCombo;
        ms.p1ItemsCount = p1.items.size(); ms.p2ItemsCount = p2.items.size();
        ms.p1Lvl = p1.lvl; ms.p2Lvl = p2.lvl;
        ms.p1Dmg = p1Dmg; ms.p2Dmg = p2Dmg; ms.fightTime = Math.max(1f, fightTime);
        ms.p1Hp = Math.max(0f, p1.hp); ms.p1MaxHp = p1.maxHp;
        ms.p2Hp = Math.max(0f, p2.hp); ms.p2MaxHp = p2.maxHp;
        ms.p1Crits = p1Crits; ms.p2Crits = p2Crits; ms.p1Ults = p1Ults; ms.p2Ults = p2Ults;

        post(() -> callbacks.onMatchFinished(ms));
    }

    /* ==================== FULL-BLEED NATIVE RENDERER ==================== */
    private synchronized void renderFrame(Canvas c) {
        int W = c.getWidth(), H = c.getHeight();
        if (W <= 0 || H <= 0) return;
        if (W != lastW || H != lastH) {
            lastW = W; lastH = H;
            rebuildTouchButtons(W, H);
        }

        float sc = Math.min(W / STAGE_W, H / STAGE_H);
        float ox = (W - STAGE_W * sc) * 0.5f;
        float oy = (H - STAGE_H * sc) * 0.5f;
        float vL = -ox / sc - 40f, vR = (W - ox) / sc + 40f;
        float vT = -oy / sc - 40f, vB = (H - oy) / sc + 40f;

        // 1) Blit Pre-Baked Full-Bleed Static Arena Background (0.1ms GPU copy, ZERO shaders/paths!)
        ensureBgCache(W, H, stageIdx % GameModels.STAGES.length, sc, ox, oy, vL, vR, vT, vB);
        float shX = (state != STATE_MENU && shake > 0.2f) ? ((float) Math.random() - 0.5f) * shake * 2f : 0f;
        float shY = (state != STATE_MENU && shake > 0.2f) ? ((float) Math.random() - 0.5f) * shake * 2f : 0f;
        if (bgCache != null && !bgCache.isRecycled()) {
            c.drawBitmap(bgCache, shX, shY, null);
        }

        c.save();
        c.translate(ox + shX, oy + shY);
        c.scale(sc, sc);

        drawDynamicArenaLayer(c, vL, vR, vT, vB);

        if (state == STATE_MENU) {
            // Live Animated Hero Showcase Pedestal on the Left Third of Screen!
            GameModels.HeroDef h = GameModels.findHero(selP1);
            float hx = vL + (vR - vL) * 0.20f;
            float hy = GROUND_Y + 8f;
            pFill.setShader(null);
            pFill.setColor(0x88000000);
            c.drawOval(hx - 105, hy - 18, hx + 105, hy + 26, pFill);
            pStroke.setColor(h.accentColor); pStroke.setStrokeWidth(4f);
            c.drawOval(hx - 118, hy - 22, hx + 118, hy + 30, pStroke);
            Bitmap bmp = assets.getHeroSheet(h.folder, "freestyle");
            if (bmp != null) {
                int cw = bmp.getWidth() / 8, ch = bmp.getHeight();
                srcRect.set(menuPvFrame * cw, 0, (menuPvFrame + 1) * cw, ch);
                float sz = 360f;
                dstRect.set(hx - sz * 0.5f, hy - sz + 18f, hx + sz * 0.5f, hy + 18f);
                c.drawBitmap(bmp, srcRect, dstRect, pBmp);
            }
            c.restore();
            return;
        }

        if (p2 != null) drawFighter(c, p2);
        if (p1 != null) drawFighter(c, p1);

        // Projectiles with pre-baked glow bitmap (ZERO RadialGradient alloc!)
        pGlow.setAlpha(185);
        for (Proj pr : projectiles) {
            dstRect.set(pr.x - pr.r * 2f, pr.y - pr.r * 2f, pr.x + pr.r * 2f, pr.y + pr.r * 2f);
            c.drawBitmap("mag".equals(pr.type) ? glowCyanBmp : glowGoldBmp, null, dstRect, pGlow);
            pFill.setColor(pr.col); c.drawCircle(pr.x, pr.y, pr.r, pFill);
            pFill.setColor(0xFFFFFFFF); c.drawCircle(pr.x, pr.y, pr.r * 0.45f, pFill);
        }

        // 8-Frame Ultimate VFX
        for (Vfx v : vfxs) {
            Bitmap im = assets.getEffect(v.key);
            if (im != null) {
                int fr = Math.min(7, Math.max(0, (int) ((1f - Math.max(0f, v.life / v.maxLife)) * 8f)));
                int cw = im.getWidth() / 8, ch = im.getHeight();
                srcRect.set(fr * cw, 0, (fr + 1) * cw, ch);
                dstRect.set(v.x - v.size * 0.5f, v.y - v.size * 0.5f, v.x + v.size * 0.5f, v.y + v.size * 0.5f);
                c.drawBitmap(im, srcRect, dstRect, pBmp);
            }
        }

        // Sparks
        for (Spark s : sparks) {
            int a = (int) (Math.min(1f, s.life * 2.5f) * 255);
            pFill.setColor(Color.argb(a, Color.red(s.col), Color.green(s.col), Color.blue(s.col)));
            c.drawRect(s.x, s.y, s.x + s.sz, s.y + s.sz, pFill);
        }

        // Outlined Floating Damage Numbers
        for (FloatTxt ft : floats) {
            int a = (int) (Math.min(1f, ft.life * 1.4f) * 255);
            pTxt.setTextSize(ft.size);
            pTxt.setStyle(Paint.Style.STROKE); pTxt.setStrokeWidth(5f);
            pTxt.setColor(Color.argb(a, 0, 0, 0));
            c.drawText(ft.text, ft.x, ft.y, pTxt);
            pTxt.setStyle(Paint.Style.FILL);
            pTxt.setColor(Color.argb(a, Color.red(ft.col), Color.green(ft.col), Color.blue(ft.col)));
            c.drawText(ft.text, ft.x, ft.y, pTxt);
        }
        c.restore();

        // Native Screen-Space Fighting HUD & Multi-Touch Controls
        drawNativeHud(c, W, H);
    }

    /** Pre-bake static Wuxia arena into an RGB_565 Bitmap ONCE per stage/size (huge thermal win!) */
    private void ensureBgCache(int W, int H, int stgIdx, float sc, float ox, float oy,
                               float vL, float vR, float vT, float vB) {
        if (bgCache != null && !bgCache.isRecycled() && bgCacheW == W && bgCacheH == H && bgCacheStage == stgIdx) {
            return;
        }
        if (bgCache != null && !bgCache.isRecycled()) bgCache.recycle();
        bgCacheW = W; bgCacheH = H; bgCacheStage = stgIdx;
        bgCache = Bitmap.createBitmap(W, H, Bitmap.Config.RGB_565);
        Canvas bc = new Canvas(bgCache);
        bc.translate(ox, oy);
        bc.scale(sc, sc);

        GameModels.StageTheme stg = GameModels.STAGES[stgIdx];
        float vW = vR - vL;

        // 1) Full-Bleed Sky Gradient
        pFill.setShader(new LinearGradient(0, vT, 0, GROUND_Y, stg.sky1, stg.sky2, Shader.TileMode.CLAMP));
        bc.drawRect(vL, vT, vR, vB, pFill);
        pFill.setShader(null);

        // Static Starfield
        for (int i = 0; i < 24; i++) {
            float sx = vL + ((i * 173 + stgIdx * 97) % Math.max(100, (int) vW));
            float sy = vT + 20f + ((i * 53) % 210);
            pFill.setColor(0x58FFFFFF);
            bc.drawRect(sx, sy, sx + 3f, sy + 3f, pFill);
        }

        // 2) Radiant Sun / Moon with Halo
        int haloC = Color.argb(95, Color.red(stg.accent), Color.green(stg.accent), Color.blue(stg.accent));
        pFill.setShader(new RadialGradient(STAGE_W * 0.5f, 210f, 220f, haloC, 0x00000000, Shader.TileMode.CLAMP));
        bc.drawCircle(STAGE_W * 0.5f, 210f, 220f, pFill);
        pFill.setShader(null);
        pFill.setColor(Color.argb(230, Color.red(stg.accent), Color.green(stg.accent), Color.blue(stg.accent)));
        bc.drawCircle(STAGE_W * 0.5f, 210f, 74f, pFill);

        // 3) Back Parallax Mountain Layer
        mtnPath.reset();
        mtnPath.moveTo(vL, GROUND_Y);
        for (float x = (float) Math.floor(vL / 140f) * 140f; x <= vR + 140f; x += 140f) {
            float y = 315f + (float) Math.sin(x * 0.007 + stgIdx * 1.7) * 72f + (float) Math.cos(x * 0.015) * 26f;
            mtnPath.lineTo(x, y);
        }
        mtnPath.lineTo(vR + 140f, GROUND_Y); mtnPath.close();
        pFill.setColor(stg.mtnBack); bc.drawPath(mtnPath, pFill);

        // 4) Foreground Mountain Silhouette
        mtnPath.reset();
        mtnPath.moveTo(vL, GROUND_Y);
        for (float x = (float) Math.floor(vL / 120f) * 120f; x <= vR + 120f; x += 120f) {
            mtnPath.lineTo(x, 405f + (float) Math.sin(x * 0.011 + stgIdx) * 76f);
        }
        mtnPath.lineTo(vR + 120f, GROUND_Y); mtnPath.close();
        pFill.setColor(stg.mtnFront); bc.drawPath(mtnPath, pFill);

        // Horizon Mist Band
        int mistC = Color.argb(72, Color.red(stg.sky2), Color.green(stg.sky2), Color.blue(stg.sky2));
        pFill.setShader(new LinearGradient(0, GROUND_Y - 120f, 0, GROUND_Y, 0x00000000, mistC, Shader.TileMode.CLAMP));
        bc.drawRect(vL, GROUND_Y - 120f, vR, GROUND_Y, pFill);
        pFill.setShader(null);

        // 5) Ornate Wuxia Temple Pillars
        for (float px : PILLAR_XS) {
            pFill.setColor(0xB80A0C16);
            bc.drawRect(px - 22f, 225f, px + 22f, GROUND_Y, pFill);
            mtnPath.reset();
            mtnPath.moveTo(px - 68f, 232f); mtnPath.lineTo(px - 44f, 206f);
            mtnPath.lineTo(px + 44f, 206f); mtnPath.lineTo(px + 68f, 232f);
            mtnPath.close(); bc.drawPath(mtnPath, pFill);
        }

        // 6) Full-Bleed Stone Dojo Floor + Perspective Seams
        float floorBot = Math.max(STAGE_H, vB);
        pFill.setShader(new LinearGradient(0, GROUND_Y - 22f, 0, floorBot,
                new int[]{stg.floorTop, 0xFF141824, 0xFF070910},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        bc.drawRect(vL, GROUND_Y - 22f, vR, floorBot, pFill);
        pFill.setShader(null);

        pStroke.setColor(0x14FFFFFF); pStroke.setStrokeWidth(2f);
        for (float x = (float) Math.floor(vL / 140f) * 140f; x <= vR + 140f; x += 140f) {
            bc.drawLine(x, GROUND_Y - 22f, x + (x - STAGE_W * 0.5f) * 0.32f, floorBot, pStroke);
        }
        pStroke.setColor(Color.argb(145, Color.red(stg.accent), Color.green(stg.accent), Color.blue(stg.accent)));
        pStroke.setStrokeWidth(3f);
        bc.drawLine(vL, GROUND_Y - 22f, vR, GROUND_Y - 22f, pStroke);
    }

    /** Lightweight dynamic arena accents only (ZERO Shader allocations!) */
    private void drawDynamicArenaLayer(Canvas c, float vL, float vR, float vT, float vB) {
        GameModels.StageTheme stg = GameModels.STAGES[stageIdx % GameModels.STAGES.length];
        float vW = vR - vL;

        // Swaying temple lanterns with pre-baked glow bitmap
        pGlow.setAlpha(115);
        for (float px : PILLAR_XS) {
            float sway = (float) Math.sin(clock * 2.2f + px) * 3.5f;
            dstRect.set(px + sway - 36f, 230f, px + sway + 36f, 302f);
            c.drawBitmap(glowOrangeBmp, null, dstRect, pGlow);
            pFill.setColor(stg.accent);
            c.drawOval(px + sway - 9f, 253f, px + sway + 9f, 279f, pFill);
        }

        // Ambient Drifting Embers / Fireflies
        int ambCount = cfg.highParticles ? 14 : 5;
        for (int i = 0; i < ambCount; i++) {
            float rawX = (i * 197f + clock * (22f + (i % 4) * 9f)) % (vW + 40f);
            if (rawX < 0) rawX += (vW + 40f);
            float px = vL + rawX - 20f;
            float py = 120f + ((i * 89f + (float) Math.sin(clock * 2f + i) * 40f) % 430f);
            int a = (int) ((0.25f + 0.35f * Math.abs(Math.sin(clock * 2.5f + i))) * 255);
            pFill.setColor(Color.argb(a, Color.red(stg.particle), Color.green(stg.particle), Color.blue(stg.particle)));
            c.drawCircle(px, py, 2.8f + (i % 3), pFill);
        }

        // Full-Screen Ulti Dim Flash
        if (ultFlash > 0f) {
            int a = (int) (Math.min(0.62f, ultFlash * 1.1f) * 255);
            pFill.setColor(Color.argb(a, 4, 6, 18));
            c.drawRect(vL, vT, vR, vB, pFill);
        }
    }

    private void drawFighter(Canvas c, GameModels.Fighter f) {
        float airSc = Math.max(0.45f, 1f - (GROUND_Y - f.y) / 380f);
        pFill.setShader(null);
        pFill.setColor(0x84000000);
        c.drawOval(f.x - 68f * airSc, GROUND_Y - 10f * airSc, f.x + 68f * airSc, GROUND_Y + 22f * airSc, pFill);

        if (f.guarding) {
            pStroke.setColor(0xFF38BDF8); pStroke.setStrokeWidth(5f);
            float gx = f.x + (f.facingLeft ? -36f : 36f), gy = f.y - 110f;
            dstRect.set(gx - 74f, gy - 74f, gx + 74f, gy + 74f);
            c.drawArc(dstRect, f.facingLeft ? 115f : -65f, 130f, false, pStroke);
        }
        if (f.shield > 1f) {
            pStroke.setColor(0xB8BAE6FD); pStroke.setStrokeWidth(3.5f);
            c.drawOval(f.x - 92f, f.y - 228f, f.x + 92f, f.y + 8f, pStroke);
        }

        Bitmap im = assets.getHeroSheet(f.def.folder, f.anim);
        float sz = "Tank".equals(f.def.role) ? 276f : 258f;
        if (im != null) {
            int cw = im.getWidth() / 8, ch = im.getHeight();
            srcRect.set(f.frame * cw, 0, (f.frame + 1) * cw, ch);
            c.save();
            c.translate(f.x, f.y + 18f);
            if (f.facingLeft) c.scale(-1f, 1f);
            dstRect.set(-sz * 0.5f, -sz, sz * 0.5f, 0f);
            c.drawBitmap(im, srcRect, dstRect, pBmp);
            c.restore();
        }
    }

    /* ==================== NATIVE AAA MOBILE HUD & MULTI-TOUCH ==================== */
    private void drawNativeHud(Canvas c, int W, int H) {
        if (p1 == null || p2 == null) return;
        float dp = getResources().getDisplayMetrics().density;
        float padX = Math.max(16f * dp, W * 0.025f);
        float topY = 8f * dp;
        float centerW = Math.min(108f * dp, W * 0.13f);
        float sideW = (W - padX * 2f - centerW - 14f * dp) * 0.5f;

        // Draw P1 (Left) & P2 (Right) Fighter Panels with Code-Animated Wuxia HP & Mana Bars!
        drawFighterHudPanel(c, p1, padX, topY, sideW, dp, false);
        drawFighterHudPanel(c, p2, W - padX - sideW, topY, sideW, dp, true);

        // Center Stage / Timer / Gold Crest (cached gradient, ZERO per-frame allocation!)
        float cx = W * 0.5f;
        dstRect.set(cx - centerW * 0.5f, topY, cx + centerW * 0.5f, topY + 64f * dp);
        if (centerClockGrad == null || Math.abs(centerClockGradH - dstRect.bottom) > 1f) {
            centerClockGradH = dstRect.bottom;
            centerClockGrad = new LinearGradient(0, dstRect.top, 0, dstRect.bottom, 0xEA121A32, 0xF0080C18, Shader.TileMode.CLAMP);
        }
        pFill.setShader(centerClockGrad);
        c.drawRoundRect(dstRect, 12f * dp, 12f * dp, pFill);
        pFill.setShader(null);
        pStroke.setColor(0x99F59E0B); pStroke.setStrokeWidth(1.8f * dp);
        c.drawRoundRect(dstRect, 12f * dp, 12f * dp, pStroke);

        String stageLbl = "ai_test".equals(gameMode) ? ("UJI AI · R" + roundNum)
                : ("tournament".equals(gameMode) ? ("STAGE " + (stageIdx + 1) + "/5") : ("DUEL · R" + roundNum));
        pTxt.setStyle(Paint.Style.FILL);
        pTxt.setTextSize(8.5f * dp); pTxt.setColor(0xFF7DD3FC);
        c.drawText(stageLbl, cx, topY + 13f * dp, pTxt);

        pTxt.setTextSize(23f * dp); pTxt.setColor(0xFFFDE047);
        c.drawText(String.valueOf((int) Math.ceil(timer)), cx, topY + 38f * dp, pTxt);

        pTxt.setTextSize(9.5f * dp); pTxt.setColor(0xFFFDE047);
        String goldLbl = "ai_test".equals(gameMode) ? "Ubah Item" : (gold + "g · Toko");
        c.drawText(goldLbl, cx, topY + 55f * dp, pTxt);

        // Combo Badge
        if (combo >= 2 && p1 != null && !p1.isAI) {
            pTxt.setTextAlign(Paint.Align.LEFT);
            pTxt.setTextSize(26f * dp);
            pTxt.setStyle(Paint.Style.STROKE); pTxt.setStrokeWidth(4f * dp); pTxt.setColor(0xDD000000);
            c.drawText(combo + " HITS!", padX + 4f * dp, topY + 106f * dp, pTxt);
            pTxt.setStyle(Paint.Style.FILL); pTxt.setColor(0xFFFDE047);
            c.drawText(combo + " HITS!", padX + 4f * dp, topY + 106f * dp, pTxt);
            pTxt.setTextSize(10f * dp); pTxt.setColor(0xFFFB923C);
            c.drawText("KOMBO PENDEKAR", padX + 4f * dp, topY + 119f * dp, pTxt);
            pTxt.setTextAlign(Paint.Align.CENTER);
        }

        // Dramatic Center Banner (RONDE / BERTARUNG / K.O.!)
        if (bannerTimer > 0f) {
            float by = H * 0.42f;
            pTxt.setTextSize(42f * dp);
            pTxt.setStyle(Paint.Style.STROKE); pTxt.setStrokeWidth(6f * dp); pTxt.setColor(0xE8000000);
            c.drawText(bannerBig, cx, by, pTxt);
            pTxt.setStyle(Paint.Style.FILL); pTxt.setColor(0xFFFDE047);
            c.drawText(bannerBig, cx, by, pTxt);

            pTxt.setTextSize(13f * dp);
            pTxt.setStyle(Paint.Style.STROKE); pTxt.setStrokeWidth(3f * dp); pTxt.setColor(0xE0000000);
            c.drawText(bannerSub, cx, by + 22f * dp, pTxt);
            pTxt.setStyle(Paint.Style.FILL); pTxt.setColor(0xFFFFFFFF);
            c.drawText(bannerSub, cx, by + 22f * dp, pTxt);
        }

        // Draw Top Utility Pills & Bottom Multi-Touch Buttons (or AI Control Bar)
        drawTouchButtons(c, dp);
    }

    private void drawFighterHudPanel(Canvas c, GameModels.Fighter f, float x, float y, float w, float dp, boolean right) {
        float avSz = 42f * dp;
        float avX = right ? (x + w - avSz) : x;
        float avY = y + 4f * dp;

        // Portrait with rounded golden/red frame
        Bitmap port = assets.getPortrait(f.def.id);
        dstRect.set(avX, avY, avX + avSz, avY + avSz);
        if (port != null) c.drawBitmap(port, null, dstRect, pBmp);
        pStroke.setColor(right ? 0xFFF87171 : 0xFFFDE047); pStroke.setStrokeWidth(2f * dp);
        c.drawRoundRect(dstRect, 7f * dp, 7f * dp, pStroke);

        // Level Badge
        float lvX = right ? avX : (avX + avSz);
        float lvY = avY + avSz;
        pFill.setColor(0xFFFDE047); c.drawCircle(lvX, lvY, 8.5f * dp, pFill);
        pStroke.setColor(0xFFFFFFFF); pStroke.setStrokeWidth(1.2f * dp); c.drawCircle(lvX, lvY, 8.5f * dp, pStroke);
        pTxt.setStyle(Paint.Style.FILL); pTxt.setTextSize(8.5f * dp); pTxt.setColor(0xFF0F172A);
        c.drawText(String.valueOf(f.lvl), lvX, lvY + 3f * dp, pTxt);

        // Bars area beside portrait
        float bx = right ? x : (x + avSz + 7f * dp);
        float bw = w - avSz - 7f * dp;

        // Hero Name + Round Win Orbs
        String nm = ("ai_test".equals(gameMode) ? (right ? "[AI 2] " : "[AI 1] ") : "") + f.def.name;
        pTxt.setTextSize(10.5f * dp);
        pTxt.setColor(right ? 0xFFFCA5A5 : 0xFFFDE047);
        pTxt.setTextAlign(right ? Paint.Align.RIGHT : Paint.Align.LEFT);
        c.drawText(nm, right ? (bx + bw) : bx, y + 11f * dp, pTxt);
        pTxt.setTextAlign(Paint.Align.CENTER);

        int need = "ai_test".equals(gameMode) ? testCfg.winsNeeded : 2;
        int won = right ? p2Wins : p1Wins;
        for (int i = 0; i < need; i++) {
            float ox = right ? (bx + 6f * dp + i * 13f * dp) : (bx + bw - 6f * dp - i * 13f * dp);
            float oy = y + 7f * dp;
            pFill.setColor(won >= i + 1 ? 0xFFFDE047 : 0xFF1E293B);
            c.drawCircle(ox, oy, 4.5f * dp, pFill);
            pStroke.setColor(won >= i + 1 ? 0xFFFFFFFF : 0xFF94A3B8); pStroke.setStrokeWidth(1.2f * dp);
            c.drawCircle(ox, oy, 4.5f * dp, pStroke);
        }

        // 100% CODE-ANIMATED AAA WUXIA HP & MANA BARS!
        float hpH = 22f * dp, mpH = 15f * dp;
        String hpTxt = (int) Math.ceil(Math.max(0, f.hp)) + " / " + (int) f.maxHp + (f.shield > 1 ? " (+" + Math.round(f.shield) + ")" : "");
        String mpTxt = (int) Math.ceil(Math.max(0, f.mana)) + " / " + (int) f.maxMana;
        barRenderer.drawHpBar(c, bx, y + 14f * dp, bw, hpH, f.hp / f.maxHp, f.delayedHp / f.maxHp, f.shield / f.maxHp, right, clock, hpTxt);
        boolean ultReady = f.skCds[2] <= 0.05f && f.mana >= f.def.skills[2].mana;
        barRenderer.drawManaBar(c, bx, y + 14f * dp + hpH + 2f * dp, bw, mpH, f.mana / f.maxMana, ultReady, right, clock, mpTxt);

        // Mini Equipped Item Icons strip
        float iy = y + 14f * dp + hpH + mpH + 5f * dp;
        float isz = 15f * dp;
        for (int i = 0; i < Math.min(6, f.items.size()); i++) {
            Bitmap ic = assets.getItemIcon(f.items.get(i));
            if (ic == null) continue;
            float ix = right ? (bx + bw - (i + 1) * (isz + 2f * dp)) : (bx + i * (isz + 2f * dp));
            dstRect.set(ix, iy, ix + isz, iy + isz);
            c.drawBitmap(ic, null, dstRect, pBmp);
            pStroke.setColor(0x99FACC15); pStroke.setStrokeWidth(1f * dp);
            c.drawRect(dstRect, pStroke);
        }
    }

    private void rebuildTouchButtons(int W, int H) {
        touchBtns.clear();
        float dp = getResources().getDisplayMetrics().density;
        float cx = W * 0.5f;

        // Top quick pills (always active in match)
        addPill("top_shop", "ai_test".equals(gameMode) ? "Item AI" : "Toko", cx - 98f * dp, 74f * dp, 60f * dp, 24f * dp, 0xD0111827, 0xBBF59E0B);
        addPill("top_set",  "Atur", cx - 30f * dp, 74f * dp, 60f * dp, 24f * dp, 0xD0111827, 0xBB38BDF8);
        addPill("top_menu", "Menu", cx + 38f * dp, 74f * dp, 60f * dp, 24f * dp, 0xD0111827, 0xBB94A3B8);

        if ("ai_test".equals(gameMode)) {
            float by = H - 36f * dp;
            addPill("ai_lab",   "Ubah Hero & Item", cx - 190f * dp, by, 118f * dp, 30f * dp, 0xE60E172A, 0xFF38BDF8);
            addPill("ai_speed", "Speed " + simSpeed + "x", cx - 64f * dp, by, 80f * dp, 30f * dp, 0xE60E172A, 0xFFFDE047);
            addPill("ai_pause", paused ? "Lanjut" : "Pause", cx + 24f * dp, by, 72f * dp, 30f * dp, 0xE60E172A, 0xFF4ADE80);
            addPill("ai_retry", "Ulangi", cx + 104f * dp, by, 76f * dp, 30f * dp, 0xE60E172A, 0xFFF59E0B);
            return;
        }

        if (!cfg.showTouchPad) return;

        // Left Ergonomic Thumb Pad
        float padL = Math.max(22f * dp, W * 0.03f);
        float botY = H - 16f * dp;
        float rDir = 25f * dp;
        addCircle("left",  "◀", "KIRI",   padL + rDir, botY - rDir - 4f * dp, rDir, 0xC80F172A, 0xAA94A3B8);
        addCircle("right", "▶", "KANAN",  padL + rDir * 3.3f, botY - rDir - 4f * dp, rDir, 0xC80F172A, 0xAA94A3B8);
        addCircle("jump",  "▲", "LOMPAT", padL + rDir * 2.15f, botY - rDir * 3.1f, 22f * dp, 0xC80F172A, 0xBB38BDF8);
        addCircle("guard", "🛡", "TANGKIS", padL + rDir * 5.45f, botY - rDir - 2f * dp, 23f * dp, 0xC80E223D, 0xFF38BDF8);
        addCircle("dash",  "»", "DASH",   padL + rDir * 4.55f, botY - rDir * 3.0f, 21f * dp, 0xC8111E36, 0xFF7DD3FC);

        // Right Ergonomic Mobile Fighting Arc (2 clean rows!)
        float padR = W - Math.max(22f * dp, W * 0.03f);
        float rAtk = 34f * dp;
        float atkCx = padR - rAtk - 2f * dp;
        float atkCy = botY - rAtk - 2f * dp;
        addCircle("atk",  "⚔", "SERANG", atkCx, atkCy, rAtk, 0xDC991B1B, 0xFFFDE047);
        addCircle("sk3",  "★", "ULTI",   atkCx - 72f * dp, atkCy - 8f * dp, 27f * dp, 0xDC581C87, 0xFFFDE047);
        addCircle("sk2",  "J2", "JURUS 2", atkCx - 134f * dp, atkCy + 6f * dp, 24f * dp, 0xD81E3A8A, 0xFF38BDF8);
        addCircle("sk1",  "J1", "JURUS 1", atkCx - 188f * dp, atkCy + 10f * dp, 24f * dp, 0xD81E3A8A, 0xFF38BDF8);
        // Utility row cleanly above skills
        addCircle("heal", "+", "HEAL",   atkCx - 48f * dp, atkCy - 72f * dp, 20f * dp, 0xD80D3322, 0xFF4ADE80);
        addCircle("chi",  "◎", "CHI",    atkCx - 102f * dp, atkCy - 66f * dp, 20f * dp, 0xD80D2542, 0xFF38BDF8);
    }

    private void addCircle(String id, String lbl, String sub, float cx, float cy, float r, int fill, int stroke) {
        TouchBtn b = new TouchBtn();
        b.id = id; b.label = lbl; b.sub = sub; b.cx = cx; b.cy = cy; b.r = r; b.isCircle = true;
        b.colFill = fill; b.colStroke = stroke;
        touchBtns.add(b);
    }

    private void addPill(String id, String lbl, float x, float y, float w, float h, int fill, int stroke) {
        TouchBtn b = new TouchBtn();
        b.id = id; b.label = lbl; b.isCircle = false;
        b.rect.set(x, y, x + w, y + h); b.cx = x + w * 0.5f; b.cy = y + h * 0.5f;
        b.colFill = fill; b.colStroke = stroke;
        touchBtns.add(b);
    }

    private void drawTouchButtons(Canvas c, float dp) {
        for (TouchBtn b : touchBtns) {
            if ("ai_speed".equals(b.id)) b.label = "Speed " + simSpeed + "x";
            if ("ai_pause".equals(b.id)) b.label = paused ? "Lanjut" : "Pause";

            boolean pressed = ("left".equals(b.id) && holdLeft) || ("right".equals(b.id) && holdRight) || ("guard".equals(b.id) && holdGuard);
            float cd = getButtonCooldown(b.id);
            boolean ultGlow = "sk3".equals(b.id) && p1 != null && p1.skCds[2] <= 0.05f && p1.mana >= p1.def.skills[2].mana;

            if (b.isCircle) {
                if (ultGlow) {
                    int ga = (int) (95 + 85 * Math.sin(clock * 6f));
                    pGlow.setAlpha(Math.max(0, Math.min(255, ga)));
                    dstRect.set(b.cx - b.r * 1.48f, b.cy - b.r * 1.48f, b.cx + b.r * 1.48f, b.cy + b.r * 1.48f);
                    c.drawBitmap(glowGoldBmp, null, dstRect, pGlow);
                }
                pFill.setColor(pressed ? 0xCC38BDF8 : b.colFill);
                c.drawCircle(b.cx, b.cy, b.r, pFill);
                pStroke.setColor(pressed ? 0xFFFDE047 : b.colStroke);
                pStroke.setStrokeWidth((ultGlow ? 3f : 2f) * dp);
                c.drawCircle(b.cx, b.cy, b.r, pStroke);

                pTxt.setStyle(Paint.Style.FILL);
                pTxt.setTextSize(b.r * 0.62f); pTxt.setColor(0xFFFFFFFF);
                c.drawText(b.label, b.cx, b.cy + b.r * 0.14f, pTxt);
                if (b.sub != null) {
                    pTxt.setTextSize(Math.max(7.5f * dp, b.r * 0.28f)); pTxt.setColor(0xFFFDE047);
                    c.drawText(b.sub, b.cx, b.cy + b.r * 0.64f, pTxt);
                }
                if (cd > 0.1f) {
                    pFill.setColor(0xBB050810);
                    c.drawCircle(b.cx, b.cy, b.r, pFill);
                    pTxt.setTextSize(b.r * 0.65f); pTxt.setColor(0xFFFDE047);
                    c.drawText(String.valueOf((int) Math.ceil(cd)), b.cx, b.cy + b.r * 0.24f, pTxt);
                }
            } else {
                pFill.setColor(b.colFill);
                c.drawRoundRect(b.rect, 11f * dp, 11f * dp, pFill);
                pStroke.setColor(b.colStroke); pStroke.setStrokeWidth(1.4f * dp);
                c.drawRoundRect(b.rect, 11f * dp, 11f * dp, pStroke);
                pTxt.setStyle(Paint.Style.FILL);
                pTxt.setTextSize(10f * dp); pTxt.setColor(0xFFF8FAFC);
                c.drawText(b.label, b.cx, b.cy + 3.5f * dp, pTxt);
            }
        }
    }

    private float getButtonCooldown(String id) {
        if (p1 == null) return 0f;
        if ("sk1".equals(id)) return p1.skCds[0];
        if ("sk2".equals(id)) return p1.skCds[1];
        if ("sk3".equals(id)) return p1.skCds[2];
        if ("chi".equals(id)) return p1.chiCd;
        if ("heal".equals(id)) return p1.healCd;
        if ("dash".equals(id)) return p1.dashCd;
        return 0f;
    }

    @Override
    public boolean onTouchEvent(MotionEvent ev) {
        if (state == STATE_MENU || state == STATE_RESULT) return false;
        int act = ev.getActionMasked();
        int idx = ev.getActionIndex();
        int pid = ev.getPointerId(idx);

        if (act == MotionEvent.ACTION_DOWN || act == MotionEvent.ACTION_POINTER_DOWN) {
            float x = ev.getX(idx), y = ev.getY(idx);
            TouchBtn hit = findHitButton(x, y);
            if (hit != null) {
                handleButtonDown(hit.id, pid);
                return true;
            }
        } else if (act == MotionEvent.ACTION_UP || act == MotionEvent.ACTION_POINTER_UP || act == MotionEvent.ACTION_CANCEL) {
            if (act == MotionEvent.ACTION_CANCEL) { clearTouchHolds(); return true; }
            if (pid == leftPtrId)  { leftPtrId = -1; holdLeft = false; }
            if (pid == rightPtrId) { rightPtrId = -1; holdRight = false; }
            if (pid == guardPtrId) { guardPtrId = -1; holdGuard = false; }
            return true;
        }
        return true;
    }

    private TouchBtn findHitButton(float x, float y) {
        for (int i = touchBtns.size() - 1; i >= 0; i--) {
            TouchBtn b = touchBtns.get(i);
            if (b.isCircle) {
                float dx = x - b.cx, dy = y - b.cy;
                if (dx * dx + dy * dy <= (b.r * 1.18f) * (b.r * 1.18f)) return b;
            } else if (b.rect.contains(x, y)) {
                return b;
            }
        }
        return null;
    }

    private synchronized void handleButtonDown(String id, int pid) {
        switch (id) {
            case "top_shop":
                if ("ai_test".equals(gameMode)) { paused = true; post(() -> callbacks.onOpenTestLab(true)); }
                else { paused = true; post(() -> callbacks.onOpenShop(false)); }
                break;
            case "top_set":
                paused = true; post(callbacks::onOpenSettings); break;
            case "top_menu":
                returnToMenu(); post(callbacks::onBackToMenu); break;
            case "ai_lab":
                paused = true; post(() -> callbacks.onOpenTestLab(true)); break;
            case "ai_speed":
                simSpeed = (simSpeed < 1.2f) ? 1.5f : (simSpeed < 1.8f ? 2.0f : 1.0f);
                testCfg.simSpeed = simSpeed; break;
            case "ai_pause":
                paused = !paused; break;
            case "ai_retry":
                startGame("ai_test", testCfg.p1Id, testCfg.p2Id); break;
            case "left":  leftPtrId = pid; holdLeft = true; break;
            case "right": rightPtrId = pid; holdRight = true; break;
            case "guard": guardPtrId = pid; holdGuard = true; break;
            case "jump":  playerJump(); break;
            case "dash":  playerDash(); break;
            case "chi":   playerMeditate(); break;
            case "heal":  playerHeal(); break;
            case "atk":   if (p1 != null && !p1.isAI) doAttack(p1, p2); break;
            case "sk1":   if (p1 != null && !p1.isAI) doSkill(p1, p2, 0); break;
            case "sk2":   if (p1 != null && !p1.isAI) doSkill(p1, p2, 1); break;
            case "sk3":   if (p1 != null && !p1.isAI) doSkill(p1, p2, 2); break;
        }
    }

    public void rebuildControlsSoon() { lastW = 0; }

    /* ==================== 60 FPS GAME LOOP THREAD ==================== */
    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        surfaceReady = true;
        startLoop();
    }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
        lastW = 0;
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        surfaceReady = false;
        stopLoop();
    }

    public void startLoop() {
        if (running || !surfaceReady) return;
        running = true;
        loopThread = new Thread(this, "PendekarNativeLoop");
        loopThread.start();
    }

    public void stopLoop() {
        running = false;
        if (loopThread != null) {
            try { loopThread.join(400); } catch (InterruptedException ignored) {}
            loopThread = null;
        }
    }

    @Override
    public void run() {
        long lastNs = System.nanoTime();
        SurfaceHolder holder = getHolder();
        while (running) {
            long frameStart = System.nanoTime();
            float dt = Math.min(0.05f, (frameStart - lastNs) / 1_000_000_000f);
            lastNs = frameStart;

            // Smart Adaptive Thermal FPS:
            // - Paused / Result Modal open: 10 FPS (lets CPU/GPU cool completely!)
            // - Main Menu: 24 FPS (Freestyle sprite is 10 FPS — saves 60% power!)
            // - Active Fight: User-selected 60 FPS (Mulus) or 40 FPS (Adem / Hemat Baterai)
            boolean lowPowerState = paused || state == STATE_RESULT;
            int desiredFps = lowPowerState ? 10 : (state == STATE_MENU ? 24 : Math.max(30, cfg.targetFps));
            long frameBudgetMs = Math.max(14L, 1000L / desiredFps);

            step(dt);

            Canvas c = null;
            try {
                // CRITICAL THERMAL FIX: Use GPU Hardware-Accelerated Canvas on Android 8.0+ (API 26+)!
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    c = holder.lockHardwareCanvas();
                } else {
                    c = holder.lockCanvas();
                }
                if (c != null) renderFrame(c);
            } catch (Exception ignored) {
            } finally {
                if (c != null) {
                    try { holder.unlockCanvasAndPost(c); } catch (Exception ignored) {}
                }
            }

            long elapsedMs = (System.nanoTime() - frameStart) / 1_000_000L;
            long sleepMs = frameBudgetMs - elapsedMs;
            if (sleepMs > 1L) {
                try { Thread.sleep(sleepMs); } catch (InterruptedException ignored) {}
            }
        }
    }
}
