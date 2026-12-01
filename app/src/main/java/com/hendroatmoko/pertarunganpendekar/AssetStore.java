package com.hendroatmoko.pertarunganpendekar;

import android.content.Context;
import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import java.io.InputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Native Bitmap loader with automatic memory-friendly hero caching.
 * Reads directly from assets/game/assets/... (100% compatible with existing GitHub bundles!).
 */
public final class AssetStore {

    private static final String BASE = "game/assets/";
    private final AssetManager am;
    private final Map<String, Bitmap> portraits = new HashMap<>();
    private final Map<String, Bitmap> items = new HashMap<>();
    private final Map<String, Bitmap> effects = new HashMap<>();
    private final Map<String, Bitmap> heroSheets = new HashMap<>();
    private final Set<String> loadedFolders = new HashSet<>();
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
        // Preload default preview hero freestyle
        ensureHeroLoaded("tank");
    }

    public synchronized void ensureHeroLoaded(String folder) {
        if (loadedFolders.contains(folder)) return;
        // Keep at most 3 hero folders in memory (~33 bitmaps) for silky smooth low-RAM Android performance
        if (loadedFolders.size() >= 3) {
            String drop = loadedFolders.iterator().next();
            loadedFolders.remove(drop);
            for (String act : GameModels.ACTIONS) {
                Bitmap old = heroSheets.remove(drop + "_" + act);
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
