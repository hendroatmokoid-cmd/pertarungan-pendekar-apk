package com.hendroatmoko.pertarunganpendekar;

import android.content.Context;
import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Map;

/**
 * Memory-safe LRU Native Bitmap loader.
 * Prevents mid-match hero eviction/re-decoding and keeps RAM footprint low & phone cool!
 */
public final class AssetStore {

    private static final String BASE = "game/assets/";
    private final AssetManager am;
    private final Map<String, Bitmap> portraits = new HashMap<>();
    private final Map<String, Bitmap> items = new HashMap<>();
    private final Map<String, Bitmap> effects = new HashMap<>();
    private final Map<String, Bitmap> heroSheets = new HashMap<>();
    private final LinkedHashSet<String> loadedFolders = new LinkedHashSet<>();
    private String pinnedFolder1 = "tank", pinnedFolder2 = "";
    private Bitmap goldCoin;

    public AssetStore(Context ctx) {
        this.am = ctx.getAssets();
        preloadLightweight();
    }

    private void preloadLightweight() {
        for (GameModels.HeroDef h : GameModels.HEROES) {
            Bitmap p = decode(BASE + "portraits/" + h.portrait, 1);
            if (p != null) portraits.put(h.id, p);
        }
        for (GameModels.ItemDef it : GameModels.ITEMS) {
            Bitmap b = decode(BASE + "items/" + it.id + ".png", 1);
            if (b != null) items.put(it.id, b);
        }
        goldCoin = decode(BASE + "ui/gold_coin.png", 1);
        String[] fxList = {
                "effect_ulti_assasin", "effect_ulti_mage", "effect_ulti_marksman",
                "effect_ulti_support", "effect_ulti_tank", "level_up"
        };
        for (String fx : fxList) {
            Bitmap b = decode(BASE + "effects/" + fx + ".png", 1);
            if (b != null) effects.put(fx, b);
        }
        ensureHeroLoaded("tank");
    }

    /** Pin the 2 active fighting heroes so they are NEVER evicted during combat! */
    public synchronized void pinActiveHeroes(String folder1, String folder2) {
        this.pinnedFolder1 = folder1 != null ? folder1 : "";
        this.pinnedFolder2 = folder2 != null ? folder2 : "";
        if (!pinnedFolder1.isEmpty()) ensureHeroLoaded(pinnedFolder1);
        if (!pinnedFolder2.isEmpty()) ensureHeroLoaded(pinnedFolder2);
    }

    public synchronized void ensureHeroLoaded(String folder) {
        if (folder == null || folder.isEmpty()) return;
        if (loadedFolders.contains(folder)) {
            // Refresh LRU recency
            loadedFolders.remove(folder);
            loadedFolders.add(folder);
            return;
        }
        // Evict oldest NON-pinned hero if > 2 folders loaded (keeps RAM super lean!)
        while (loadedFolders.size() >= 2) {
            String victim = null;
            for (Iterator<String> it = loadedFolders.iterator(); it.hasNext(); ) {
                String cand = it.next();
                if (!cand.equals(pinnedFolder1) && !cand.equals(pinnedFolder2)) {
                    victim = cand;
                    break;
                }
            }
            if (victim == null) break;
            loadedFolders.remove(victim);
            for (String act : GameModels.ACTIONS) {
                Bitmap old = heroSheets.remove(victim + "_" + act);
                if (old != null && !old.isRecycled()) old.recycle();
            }
        }
        for (String act : GameModels.ACTIONS) {
            Bitmap b = decode(BASE + "heroes/" + folder + "/" + act + ".png", 1);
            if (b != null) heroSheets.put(folder + "_" + act, b);
        }
        loadedFolders.add(folder);
    }

    public synchronized Bitmap getHeroSheet(String folder, String action) {
        if (!loadedFolders.contains(folder)) ensureHeroLoaded(folder);
        Bitmap b = heroSheets.get(folder + "_" + action);
        if (b == null || b.isRecycled()) b = heroSheets.get(folder + "_idle");
        return (b != null && !b.isRecycled()) ? b : null;
    }

    public Bitmap getPortrait(String heroId) { return portraits.get(heroId); }
    public Bitmap getItemIcon(String itemId) { return items.get(itemId); }
    public Bitmap getEffect(String key) { return effects.get(key); }
    public Bitmap getGoldCoin() { return goldCoin; }

    private Bitmap decode(String assetPath, int sampleSize) {
        try (InputStream is = am.open(assetPath)) {
            BitmapFactory.Options opt = new BitmapFactory.Options();
            opt.inSampleSize = sampleSize;
            opt.inPreferredConfig = Bitmap.Config.ARGB_8888;
            return BitmapFactory.decodeStream(is, null, opt);
        } catch (Exception ignored) {
            return null;
        }
    }
}
