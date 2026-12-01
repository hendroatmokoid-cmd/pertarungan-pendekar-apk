package com.hendroatmoko.pertarunganpendekar;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Complete game database & runtime models for Pertarungan Pendekar (100% Native Android).
 */
public final class GameModels {

    public static final String[] ACTIONS = {
            "idle", "walk", "attack", "skill1", "skill2", "skill3",
            "recall", "heal", "respawn", "dead", "freestyle"
    };

    public static final class SkillDef {
        public final String name, desc, type;
        public final float cd, mana, base, physScale, magScale, stun, dash, shield, healPct;
        public final boolean proj, aoe;

        public SkillDef(String name, String desc, float cd, float mana, float base,
                        float physScale, float magScale, String type,
                        float stun, float dash, float shield, float healPct,
                        boolean proj, boolean aoe) {
            this.name = name; this.desc = desc; this.cd = cd; this.mana = mana;
            this.base = base; this.physScale = physScale; this.magScale = magScale;
            this.type = type; this.stun = stun; this.dash = dash;
            this.shield = shield; this.healPct = healPct; this.proj = proj; this.aoe = aoe;
        }
    }

    public static final class HeroDef {
        public final String id, name, title, role, folder, ultFx, portrait;
        public final int accentColor;
        public final boolean ranged;
        public final float hp, mana, phys, mag, arm, mr, spd, rng, crit, ls;
        public final SkillDef[] skills;

        public HeroDef(String id, String name, String title, String role, String folder,
                       String ultFx, String portrait, int accentColor, boolean ranged,
                       float hp, float mana, float phys, float mag, float arm, float mr,
                       float spd, float rng, float crit, float ls, SkillDef[] skills) {
            this.id = id; this.name = name; this.title = title; this.role = role;
            this.folder = folder; this.ultFx = ultFx; this.portrait = portrait;
            this.accentColor = accentColor; this.ranged = ranged;
            this.hp = hp; this.mana = mana; this.phys = phys; this.mag = mag;
            this.arm = arm; this.mr = mr; this.spd = spd; this.rng = rng;
            this.crit = crit; this.ls = ls; this.skills = skills;
        }
    }

    public static final class ItemDef {
        public final String id, name, cat, statText, passiveText;
        public final int cost;
        public final float hp, mana, phys, mag, arm, mr, spd, crit, critDmg, ls, pPen, mPen, mpRegen;

        public ItemDef(String id, String name, String cat, int cost, String statText, String passiveText,
                       float hp, float mana, float phys, float mag, float arm, float mr,
                       float spd, float crit, float critDmg, float ls, float pPen, float mPen, float mpRegen) {
            this.id = id; this.name = name; this.cat = cat; this.cost = cost;
            this.statText = statText; this.passiveText = passiveText;
            this.hp = hp; this.mana = mana; this.phys = phys; this.mag = mag;
            this.arm = arm; this.mr = mr; this.spd = spd; this.crit = crit;
            this.critDmg = critDmg; this.ls = ls; this.pPen = pPen; this.mPen = mPen; this.mpRegen = mpRegen;
        }
    }

    public static final class StageTheme {
        public final String name;
        public final int sky1, sky2, mtnBack, mtnFront, floorTop, accent, particle;

        public StageTheme(String name, int sky1, int sky2, int mtnBack, int mtnFront, int floorTop, int accent, int particle) {
            this.name = name; this.sky1 = sky1; this.sky2 = sky2;
            this.mtnBack = mtnBack; this.mtnFront = mtnFront;
            this.floorTop = floorTop; this.accent = accent; this.particle = particle;
        }
    }

    public static final HeroDef[] HEROES = {
            new HeroDef("bastion", "Bastion", "Pendekar Perisai Singa", "Tank", "tank",
                    "effect_ulti_tank", "bastion.jpg", Color.parseColor("#F59E0B"), false,
                    1750, 450, 96, 0, 40, 30, 270, 155, 0.08f, 0.05f,
                    new SkillDef[]{
                            new SkillDef("Hantaman Perisai", "Hantaman perisai baja + Stun 0.9s", 4.5f, 45, 155, 1.0f, 0, "phys", 0.9f, 70, 0, 0, false, false),
                            new SkillDef("Terjangan Singa", "Terjang maju menabrak & melempar lawan", 6.0f, 55, 185, 1.1f, 0, "phys", 0.5f, 190, 0, 0, false, false),
                            new SkillDef("Benteng Cahaya Emas", "Ulti: Benteng emas + Stun + Shield 380", 13.0f, 100, 310, 1.4f, 0, "phys", 1.3f, 0, 380, 0, false, true)
                    }),
            new HeroDef("kael", "Kael", "Pendekar Bayangan", "Assassin", "assasin",
                    "effect_ulti_assasin", "kael.jpg", Color.parseColor("#A855F7"), false,
                    1220, 460, 124, 0, 18, 18, 355, 150, 0.26f, 0.12f,
                    new SkillDef[]{
                            new SkillDef("Langkah Bayangan", "Meluncur cepat menembus & menebas", 4.0f, 40, 170, 1.2f, 0, "phys", 0, 220, 0, 0, false, false),
                            new SkillDef("Tebasan Belati Ganda", "Kombo belati ganda berdamage tinggi", 5.5f, 45, 205, 1.25f, 0, "phys", 0, 80, 0, 0, false, false),
                            new SkillDef("Gerhana Maut", "Ulti: Blink & Tebasan Bayangan Silang", 12.0f, 90, 370, 1.75f, 0, "phys", 0.55f, 260, 0, 0, false, false)
                    }),
            new HeroDef("lyra", "Lyra", "Pendekar Sihir Kosmik", "Mage", "mage",
                    "effect_ulti_mage", "lyra.jpg", Color.parseColor("#C084FC"), true,
                    1150, 720, 55, 132, 16, 26, 295, 440, 0.08f, 0.05f,
                    new SkillDef[]{
                            new SkillDef("Bola Api Astral", "Lontaran bola api jarak jauh", 3.8f, 45, 185, 0, 1.15f, "mag", 0, 0, 0, 0, true, false),
                            new SkillDef("Ledakan Gravitasi", "Ledakan cincin kosmik + Stun 0.9s", 6.0f, 60, 215, 0, 1.2f, "mag", 0.9f, 0, 0, 0, false, true),
                            new SkillDef("Hujan Meteor Ungu", "Ulti: Ledakan Bintang Kosmik raksasa", 13.0f, 105, 390, 0, 1.75f, "mag", 0.6f, 0, 0, 0, false, true)
                    }),
            new HeroDef("sylva", "Sylva", "Pendekar Panah Bulan", "Marksman", "marksman",
                    "effect_ulti_marksman", "sylva.jpg", Color.parseColor("#38BDF8"), true,
                    1180, 520, 115, 0, 16, 18, 320, 480, 0.24f, 0.10f,
                    new SkillDef[]{
                            new SkillDef("Panah Ganda", "Tembakan panah cahaya super cepat", 3.8f, 40, 175, 1.2f, 0, "phys", 0, 0, 0, 0, true, false),
                            new SkillDef("Hujan Panah Es", "Panah es melukai & membekukan lawan", 6.0f, 55, 205, 1.15f, 0, "phys", 0.7f, 0, 0, 0, true, false),
                            new SkillDef("Panah Bintang Sejati", "Ulti: Panah True Damage tembus Zirah", 12.5f, 95, 365, 1.7f, 0, "true", 0.5f, 0, 0, 0, true, false)
                    }),
            new HeroDef("valen", "Valen", "Pendekar Tinju Api", "Fighter", "fighter",
                    "effect_ulti_tank", "valen.jpg", Color.parseColor("#EF4444"), false,
                    1520, 480, 110, 0, 26, 22, 325, 158, 0.16f, 0.18f,
                    new SkillDef[]{
                            new SkillDef("Terjang Api", "Terjang cepat pukulan api beruntun", 4.5f, 45, 175, 1.2f, 0, "phys", 0, 170, 0, 0, false, false),
                            new SkillDef("Kombo Meteor", "Pukulan gauntlet berapi + Stun 0.6s", 5.5f, 50, 210, 1.3f, 0, "phys", 0.6f, 90, 0, 0, false, false),
                            new SkillDef("Tinju Vulkanik", "Ulti: Ledakan Api + Pulihkan 20% HP", 12.5f, 95, 360, 1.65f, 0, "phys", 0.6f, 140, 0, 0.20f, false, false)
                    }),
            new HeroDef("aurelia", "Aurelia", "Pendekar Cahaya Suci", "Support", "support",
                    "effect_ulti_support", "aurelia.jpg", Color.parseColor("#4ADE80"), true,
                    1380, 740, 62, 105, 24, 30, 300, 410, 0.08f, 0.06f,
                    new SkillDef[]{
                            new SkillDef("Sinar Suci", "Lontaran cahaya suci jarak jauh", 4.0f, 45, 170, 0, 1.1f, "mag", 0, 0, 0, 0, true, false),
                            new SkillDef("Aura Penyembuh", "Pulihkan 22% HP + cahaya di sekitar", 7.0f, 60, 140, 0, 1.0f, "mag", 0, 0, 0, 0.22f, false, true),
                            new SkillDef("Kubah Malaikat", "Ulti: Perisai 450 HP + Cahaya Suci AoE", 13.0f, 100, 285, 0, 1.45f, "mag", 0.6f, 0, 450, 0, false, true)
                    })
    };

    public static final StageTheme[] STAGES = {
            new StageTheme("Kuil Senja Pegunungan", 0xFF140B29, 0xFF7C2D12, 0xFF351A3D, 0xFF211230, 0xFF3F342C, 0xFFFB923C, 0xFFFDE047),
            new StageTheme("Hutan Bambu Kabut",     0xFF051C1B, 0xFF134E4A, 0xFF0E3833, 0xFF092622, 0xFF233629, 0xFF4ADE80, 0xFF86EFAC),
            new StageTheme("Jembatan Sungai Perak", 0xFF09162E, 0xFF0369A1, 0xFF15315C, 0xFF0E2140, 0xFF3F4E63, 0xFF38BDF8, 0xFFBAE6FD),
            new StageTheme("Istana Bulan Purnama",  0xFF110824, 0xFF4C1D95, 0xFF2B1454, 0xFF1D0D3B, 0xFF2D2542, 0xFFC084FC, 0xFFE9D5FF),
            new StageTheme("Puncak Gunung Berapi",  0xFF1A0606, 0xFF991B1B, 0xFF451010, 0xFF2B0909, 0xFF2B1C1C, 0xFFEF4444, 0xFFFCA5A5)
    };

    public static final ItemDef[] ITEMS = {
            new ItemDef("berserkers_fury", "Berserker's Fury", "attack", 480, "+55 Atk · +25% Crit", "Crit +40% lebih mematikan", 0, 0, 55, 0, 0, 0, 0, 0.25f, 0.40f, 0, 0, 0, 0),
            new ItemDef("blade_of_despair", "Blade of Despair", "attack", 680, "+110 Atk · +25 Spd", "+25% damage saat HP lawan < 50%", 0, 0, 110, 0, 0, 0, 25, 0, 0, 0, 0, 0, 0),
            new ItemDef("windtalker", "Windtalker", "attack", 420, "+45 Spd · +15% Crit", "Bonus +40 damage angin tiap hit", 0, 0, 0, 0, 0, 0, 45, 0.15f, 0, 0, 0, 0, 0),
            new ItemDef("endless_battle", "Endless Battle", "attack", 520, "+55 Atk · +220 HP · 15% LS", "Serangan usai Jurus beri True Dmg", 220, 0, 55, 0, 0, 0, 0, 0, 0, 0.15f, 0, 0, 0),
            new ItemDef("malefic_roar", "Malefic Roar", "attack", 460, "+60 Atk · +35 Arm Pen", "Menembus zirah tebal Tank", 0, 0, 60, 0, 0, 0, 0, 0, 0, 0, 35, 0, 0),

            new ItemDef("blood_wings", "Blood Wings", "magic", 640, "+130 Mag · +420 HP", "Perisai 150% Magic tiap ronde", 420, 0, 0, 130, 0, 0, 0, 0, 0, 0, 0, 0, 0),
            new ItemDef("clock_of_destiny", "Clock of Destiny", "magic", 440, "+65 Mag · +360 HP · +300 MP", "Stamina & tenaga dalam masif", 360, 300, 0, 65, 0, 0, 0, 0, 0, 0, 0, 0, 0),
            new ItemDef("genius_wand", "Genius Wand", "magic", 460, "+75 Mag · +18 M.Pen", "Tembus pertahanan sihir lawan", 0, 0, 0, 75, 0, 0, 0, 0, 0, 0, 0, 18, 0),
            new ItemDef("holy_crystal", "Holy Crystal", "magic", 580, "+115 Magic Power", "+20% Total Magic Power!", 0, 0, 0, 115, 0, 0, 0, 0, 0, 0, 0, 0, 0),
            new ItemDef("glowing_wand", "Glowing Wand", "magic", 480, "+70 Mag · +280 HP", "Bakar +3% Max HP lawan per sihir", 280, 0, 0, 70, 0, 0, 0, 0, 0, 0, 0, 0, 0),
            new ItemDef("divine_glaive", "Divine Glaive", "magic", 520, "+65 Mag · +35 M.Pen", "Menembus Magic Resist tinggi", 0, 0, 0, 65, 0, 0, 0, 0, 0, 0, 0, 35, 0),

            new ItemDef("antique_cuirass", "Antique Cuirass", "defense", 480, "+650 HP · +36 Arm", "Kurangi -18% serangan fisik", 650, 0, 0, 0, 36, 0, 0, 0, 0, 0, 0, 0, 0),
            new ItemDef("athenas_shield", "Athena's Shield", "defense", 500, "+620 HP · +44 MR", "Tahan -25% serangan sihir", 620, 0, 0, 0, 0, 44, 0, 0, 0, 0, 0, 0, 0),
            new ItemDef("immortality", "Immortality", "defense", 620, "+680 HP · +28 Arm", "Bangkit otomatis 1x saat K.O.!", 680, 0, 0, 0, 28, 0, 0, 0, 0, 0, 0, 0, 0),
            new ItemDef("oracle", "Oracle", "defense", 460, "+580 HP · +30 MR", "+35% Pemulihan & Perisai", 580, 0, 0, 0, 0, 30, 0, 0, 0, 0, 0, 0, 0),
            new ItemDef("dominance_ice", "Dominance Ice", "defense", 440, "+420 HP · +40 Arm · +250 MP", "Zirah es penahan serangan dekat", 420, 250, 0, 0, 40, 0, 0, 0, 0, 0, 0, 0, 0),

            new ItemDef("boots", "Boots", "boots", 180, "+35 Move Speed", "Langkah lebih lincah", 0, 0, 0, 0, 0, 0, 35, 0, 0, 0, 0, 0, 0),
            new ItemDef("arcane_boots", "Arcane Boots", "boots", 340, "+50 Spd · +15 M.Pen", "Sepatu sihir lincah", 0, 0, 0, 0, 0, 0, 50, 0, 0, 0, 0, 15, 0),
            new ItemDef("demon_boots", "Demon Boots", "boots", 340, "+50 Spd · +240 MP · Regen", "Regenerasi Chi jauh lebih cepat", 0, 240, 0, 0, 0, 0, 50, 0, 0, 0, 0, 0, 16),
            new ItemDef("warrior_boots", "Warrior Boots", "boots", 340, "+50 Spd · +24 Arm", "Sepatu baja kuat adu dekat", 0, 0, 0, 0, 24, 0, 50, 0, 0, 0, 0, 0, 0),
            new ItemDef("bloody_retribution", "Bloody Retribution", "boots", 360, "+30 Atk · +15% LS", "Menyerap nyawa tiap tebasan", 0, 0, 30, 0, 0, 0, 0, 0, 0, 0.15f, 0, 0, 0),
            new ItemDef("flame_retribution", "Flame Retribution", "boots", 360, "+40 Atk · +40 Mag", "Aura api memperkuat jurus", 0, 0, 40, 40, 0, 0, 0, 0, 0, 0, 0, 0, 0),
            new ItemDef("conceal", "Conceal", "boots", 340, "+65 Spd · +12% Crit", "Gerakan secepat bayangan", 0, 0, 0, 0, 0, 0, 65, 0.12f, 0, 0, 0, 0, 0),
            new ItemDef("dire_hit", "Dire Hit", "boots", 380, "+35 Atk · +35 Mag", "+110 True Dmg saat HP < 40%", 0, 0, 35, 35, 0, 0, 0, 0, 0, 0, 0, 0, 0)
    };

    public static HeroDef findHero(String id) {
        for (HeroDef h : HEROES) if (h.id.equals(id)) return h;
        return HEROES[0];
    }

    public static ItemDef findItem(String id) {
        for (ItemDef it : ITEMS) if (it.id.equals(id)) return it;
        return null;
    }

    public static final class Fighter {
        public final HeroDef def;
        public final boolean isP1;
        public boolean isAI;
        public float x, y, vx, vy;
        public boolean facingLeft;
        public int lvl;
        public final List<String> items = new ArrayList<>();
        public float hp, delayedHp, maxHp, mana, maxMana, shield;
        public float phys, mag, arm, mr, spd, rng, crit, critDmg, ls, pPen, mPen, mpRegen;
        public boolean guarding, alive = true, onGround = true, immortalUsed = false;
        public float stunT, atkCd, dashCd, healCd, chiCd, endlessT, aiThinkT, aiGuardT, aiScale;
        public final float[] skCds = new float[3];
        public String anim = "respawn";
        public int frame = 0;
        public float acc = 0, fps = 10, lockT = 0.75f;
        public boolean loop = false;

        public Fighter(HeroDef def, boolean isP1, float x, boolean facingLeft, int lvl, List<String> initItems, float aiScale, boolean isAI) {
            this.def = def; this.isP1 = isP1; this.isAI = isAI;
            this.x = x; this.y = 590f; this.facingLeft = facingLeft;
            this.lvl = Math.max(1, lvl); this.aiScale = aiScale;
            this.rng = def.rng;
            this.aiThinkT = 0.35f + (float) Math.random() * 0.2f;
            if (initItems != null) this.items.addAll(initItems);
            computeStats(true);
        }

        public boolean hasItem(String id) { return items.contains(id); }

        public void computeStats(boolean fullHeal) {
            int lv = lvl - 1;
            float sc = aiScale > 0 ? aiScale : 1f;
            float nHp = (def.hp + lv * 140f) * sc;
            float nMp = def.mana + lv * 50f;
            float nPhys = (def.phys + lv * 12f) * sc;
            float nMag = (def.mag + lv * 13f) * sc;
            float nArm = def.arm + lv * 2.5f;
            float nMr = def.mr + lv * 2.0f;
            float nSpd = def.spd;
            float nCrit = def.crit, nCritDmg = 0, nLs = def.ls, nPPen = 0, nMPen = 0, nMpRegen = 18f;
            boolean hc = false, bw = false, or = false;

            for (String id : items) {
                ItemDef it = findItem(id);
                if (it == null) continue;
                nHp += it.hp; nMp += it.mana; nPhys += it.phys; nMag += it.mag;
                nArm += it.arm; nMr += it.mr; nSpd += it.spd; nCrit += it.crit;
                nCritDmg += it.critDmg; nLs += it.ls; nPPen += it.pPen; nMPen += it.mPen; nMpRegen += it.mpRegen;
                if ("holy_crystal".equals(it.id)) hc = true;
                if ("blood_wings".equals(it.id)) bw = true;
                if ("oracle".equals(it.id)) or = true;
            }
            if (hc) nMag *= 1.2f;
            float oldMax = maxHp;
            maxHp = Math.round(nHp); maxMana = Math.round(nMp);
            phys = nPhys; mag = nMag; arm = nArm; mr = nMr; spd = nSpd;
            crit = Math.min(0.85f, nCrit); critDmg = nCritDmg; ls = Math.min(0.6f, nLs);
            pPen = nPPen; mPen = nMPen; mpRegen = nMpRegen;
            if (fullHeal) {
                hp = maxHp; delayedHp = maxHp; mana = maxMana;
                shield = bw ? Math.round(mag * 1.5f * (or ? 1.3f : 1f)) : 0;
            } else {
                if (maxHp > oldMax) hp = Math.min(maxHp, hp + (maxHp - oldMax));
                if (delayedHp < hp) delayedHp = hp;
                if (bw && shield < mag * 1.5f) shield = Math.round(mag * 1.5f * (or ? 1.3f : 1f));
            }
        }

        public void setAnim(String name, float lockSec, float animFps, boolean isLoop) {
            if (!alive && !"dead".equals(name)) return;
            anim = name; frame = 0; acc = 0; lockT = lockSec; fps = animFps; loop = isLoop;
        }
    }

    public static final class GameConfig {
        public boolean bgmOn = true, sfxOn = true, voiceOn = true;
        public float bgmVol = 0.45f, sfxVol = 0.85f, voiceVol = 0.80f;
        public boolean shake = true, hitStopFx = true, highParticles = true, showFloats = true, showTouchPad = true;
        public String difficulty = "normal"; // easy | normal | hard
        public int targetFps = 60; // 60 (Mulus) or 40 (Adem / Hemat Baterai)

        private static final String PREF = "pendekar_native_cfg_v2";

        public void load(Context ctx) {
            SharedPreferences p = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE);
            bgmOn = p.getBoolean("bgmOn", true);
            sfxOn = p.getBoolean("sfxOn", true);
            voiceOn = p.getBoolean("voiceOn", true);
            bgmVol = p.getFloat("bgmVol", 0.45f);
            sfxVol = p.getFloat("sfxVol", 0.85f);
            voiceVol = p.getFloat("voiceVol", 0.80f);
            shake = p.getBoolean("shake", true);
            hitStopFx = p.getBoolean("hitStopFx", true);
            highParticles = p.getBoolean("highParticles", true);
            showFloats = p.getBoolean("showFloats", true);
            showTouchPad = p.getBoolean("showTouchPad", true);
            difficulty = p.getString("difficulty", "normal");
            targetFps = p.getInt("targetFps", 60);
        }

        public void save(Context ctx) {
            ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
                    .putBoolean("bgmOn", bgmOn).putBoolean("sfxOn", sfxOn).putBoolean("voiceOn", voiceOn)
                    .putFloat("bgmVol", bgmVol).putFloat("sfxVol", sfxVol).putFloat("voiceVol", voiceVol)
                    .putBoolean("shake", shake).putBoolean("hitStopFx", hitStopFx)
                    .putBoolean("highParticles", highParticles).putBoolean("showFloats", showFloats)
                    .putBoolean("showTouchPad", showTouchPad).putString("difficulty", difficulty)
                    .putInt("targetFps", targetFps)
                    .apply();
        }

        public void reset(Context ctx) {
            bgmOn = true; sfxOn = true; voiceOn = true;
            bgmVol = 0.45f; sfxVol = 0.85f; voiceVol = 0.80f;
            shake = true; hitStopFx = true; highParticles = true; showFloats = true; showTouchPad = true;
            difficulty = "normal";
            targetFps = 60;
            save(ctx);
        }
    }

    public static final class TestLabConfig {
        public String p1Id = "bastion", p2Id = "kael";
        public int p1Lvl = 5, p2Lvl = 5;
        public final List<String> p1Items = new ArrayList<>(Arrays.asList("blade_of_despair", "antique_cuirass"));
        public final List<String> p2Items = new ArrayList<>(Arrays.asList("berserkers_fury", "endless_battle"));
        public int stageIdx = 0;
        public int winsNeeded = 2;
        public float simSpeed = 1.0f;
    }
}
