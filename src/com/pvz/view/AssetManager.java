package com.pvz.view;

import javafx.scene.image.Image;

import java.io.File;
import java.util.*;

public class AssetManager {
    private static final Map<String, Image> CACHE = new HashMap<>();
    private static final Map<String, File> DISK_INDEX = new HashMap<>();
    private static boolean indexed = false;

    private static final Map<String, List<String>> ALIASES = Map.ofEntries(
            Map.entry("sunflower", List.of("sunflower")),
            Map.entry("peashooter", List.of("peashooter")),
            Map.entry("snow_pea", List.of("snowpea", "snowpeashooter", "frozenpeashooter")),
            Map.entry("wallnut", List.of("wallnut", "walnut")),
            Map.entry("wallnut_cracked1", List.of("wallnutcracked1", "walnutcracked1", "wallnutcracked1gif")),
            Map.entry("wallnut_cracked2", List.of("wallnutcracked2", "walnutcracked2", "wallnutcracked2gif")),
            Map.entry("cherry_bomb", List.of("cherrybomb", "cherry")),
            Map.entry("zombie_default", List.of("zombiedefault", "zombie", "normalzombie", "zombieidle")),
            Map.entry("zombie_default_eat", List.of("zombiedefaulteat", "zombieattack", "zombieeat")),
            Map.entry("zombie_cone", List.of("zombiecone", "coneheadzombie", "conezombie", "coneidle")),
            Map.entry("zombie_cone_eat", List.of("zombieconeeat", "coneheadzombieattack", "conezombieeat")),
            Map.entry("zombie_helmet", List.of("zombiehelmet", "bucketheadzombie", "bucketzombie", "bucketidle")),
            Map.entry("zombie_helmet_eat", List.of("zombiehelmeteat", "bucketheadzombieattack", "bucketzombieeat")),
            Map.entry("zombie_die", List.of("zombiedie", "zombiedeath")),

            // Chapter 2: Clicker & Infected Types
            Map.entry("zombie_clicker", List.of("zombieclicker", "clicker", "clickerwalkb", "clickerwalk", "clickeridle")),
            Map.entry("zombie_clicker_eat", List.of("zombieclickereat", "clickerattack", "clickereat", "clickerbite", "clickerwalkb", "clickeridle")),
            Map.entry("zombie_runner", List.of("zombierunner", "runner", "runnerwalk", "runneridle", "stalker")),
            Map.entry("zombie_runner_eat", List.of("zombierunnereat", "runnerattack", "runnereat", "stalkereat")),
            Map.entry("zombie_shambler", List.of("zombieshambler", "shambler", "shamblerwalk", "shambleridle")),
            Map.entry("zombie_shambler_eat", List.of("zombieshamblereat", "shamblerattack", "shamblereat")),
            Map.entry("zombie_bloater", List.of("zombiebloater", "bloater", "bloaterwalk", "bloateridle")),
            Map.entry("zombie_bloater_eat", List.of("zombiebloatereat", "bloaterattack", "bloatereat")),

            // Chapter 3: White Walker / Ice Zombie
            Map.entry("zombie_white_walker", List.of(
                    "zombiewhitewalker", "whitewalker", "icezombie",
                    "icezombiewalkslowtransparent", "icezombiewalk", "icezombieidle",
                    "frostzombie", "winterzombie"
            )),
            Map.entry("zombie_white_walker_eat", List.of(
                    "zombiewhitewalkereat", "whitewalkerattack", "whitewalkereat",
                    "icezombieattack", "icezombieeat",
                    "icezombiewalkslowtransparent", "icezombiewalk", "icezombieidle",
                    "whitewalker", "icezombie"
            )),

            Map.entry("pea", List.of("pea", "peanormal", "peanormal0")),
            Map.entry("frozen_pea", List.of("frozenpea", "icepea", "peafrozen")),
            Map.entry("pea_splat", List.of("peasplat", "peabullethit", "splat")),
            Map.entry("boom", List.of("boom", "explosion", "cherryboom")),
            Map.entry("sun", List.of("sun")),
            Map.entry("lawnmower", List.of("lawnmower", "mower")),
            Map.entry("shovel", List.of("shovel")),
            Map.entry("lawn", List.of("lawn", "background1", "frontyard")),
            Map.entry("lawn2", List.of("lawn2", "background2")),
            Map.entry("lawn3", List.of("lawn3", "background3", "winterfell", "beyondthewall", "snowlawn")),
            Map.entry("menu_bg", List.of("menubg", "selectorscreen", "titlescreen")),
            Map.entry("logo", List.of("logo", "pvzlogo")),
            Map.entry("card_sunflower", List.of("cardsunflower", "sunflowercard")),
            Map.entry("card_peashooter", List.of("cardpeashooter", "peashootercard")),
            Map.entry("card_wallnut", List.of("cardwallnut", "wallnutcard")),
            Map.entry("card_cherry_bomb", List.of("cardcherrybomb", "cherrybombcard"))
    );

    private AssetManager() {}

    public static Image getImage(String key) {
        if (key == null || key.isBlank()) return null;
        if (CACHE.containsKey(key)) {
            return CACHE.get(key);
        }

        ensureIndexed();
        Image loaded = loadByKey(key);
        CACHE.put(key, loaded);
        return loaded;
    }

    private static void ensureIndexed() {
        if (indexed) return;
        indexed = true;
        File root = new File("images");
        if (root.exists() && root.isDirectory()) {
            scan(root);
        }
    }

    private static void scan(File dir) {
        File[] files = dir.listFiles();
        if (files == null) return;
        Arrays.sort(files, Comparator.comparing(File::getName));

        for (File f : files) {
            if (f.isDirectory()) {
                scan(f);
            } else if (isImageFile(f.getName())) {
                DISK_INDEX.putIfAbsent(normalizeStem(f.getName()), f);
            }
        }
    }

    private static Image loadByKey(String key) {
        List<String> candidates = new ArrayList<>();
        candidates.add(normalize(key));
        if (ALIASES.containsKey(key)) {
            candidates.addAll(ALIASES.get(key));
        }

        for (String term : candidates) {
            File match = DISK_INDEX.get(term);
            if (match != null) {
                Image img = new Image(match.toURI().toString());
                if (!img.isError()) return img;
            }
        }

        // Partial-match fallback (e.g. if the file in images/ is named ice_zombie_anything.gif)
        for (String term : candidates) {
            if (term.length() < 6) continue;
            for (Map.Entry<String, File> entry : DISK_INDEX.entrySet()) {
                if (entry.getKey().contains(term)) {
                    Image img = new Image(entry.getValue().toURI().toString());
                    if (!img.isError()) return img;
                }
            }
        }
        return null;
    }

    private static boolean isImageFile(String name) {
        String lower = name.toLowerCase();
        return lower.endsWith(".gif") || lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg");
    }

    private static String normalizeStem(String name) {
        int dot = name.lastIndexOf('.');
        String stem = (dot > 0) ? name.substring(0, dot) : name;
        return normalize(stem);
    }

    private static String normalize(String s) {
        return s.toLowerCase().replaceAll("[^a-z0-9]", "");
    }
}
