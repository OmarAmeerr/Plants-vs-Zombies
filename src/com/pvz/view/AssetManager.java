package com.pvz.view;

import javafx.scene.image.Image;

import java.io.File;
import java.io.FileInputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class AssetManager {
    private static final Map<String, Image> CACHE = new HashMap<>();
    private static final Map<String, List<Image>> FOLDER_CACHE = new HashMap<>();
    private static final Map<String, File> DISK_INDEX = new HashMap<>();
    private static final Map<String, File> PATH_INDEX = new HashMap<>();
    private static boolean indexed = false;

    private static final Map<String, List<String>> ALIASES = Map.ofEntries(
            // Plants
            Map.entry("sunflower", List.of("sunflower")),
            Map.entry("peashooter", List.of("peashooter")),
            Map.entry("snow_pea", List.of("snowpea", "snowpeashooter", "frozenpeashooter")),
            Map.entry("wallnut", List.of("wallnut", "walnut")),
            Map.entry("wallnut_cracked1", List.of("wallnutcracked1", "walnutcracked1", "wallnutcracked1gif")),
            Map.entry("wallnut_cracked2", List.of("wallnutcracked2", "walnutcracked2", "wallnutcracked2gif")),
            Map.entry("cherry_bomb", List.of("cherrybomb", "cherry")),

            // Chapter 1: Classic Zombies
            Map.entry("zombie_default", List.of("zombiedefault", "zombie", "normalzombie", "zombieidle")),
            Map.entry("zombie_default_eat", List.of("zombiedefaulteat", "zombieattack", "zombieeat")),
            Map.entry("zombie_cone", List.of("zombiecone", "coneheadzombie", "conezombie", "coneidle")),
            Map.entry("zombie_cone_eat", List.of("zombieconeeat", "coneheadzombieattack", "conezombieeat")),
            Map.entry("zombie_helmet", List.of("zombiehelmet", "bucketheadzombie", "bucketzombie", "bucketidle")),
            Map.entry("zombie_helmet_eat", List.of("zombiehelmeteat", "bucketheadzombieattack", "bucketzombieeat")),
            Map.entry("zombie_die", List.of("zombiedie", "zombiedeath")),
            Map.entry("zombie_charred", List.of("zombiecharred", "zombieburnt", "charredzombie", "zombieash")),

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

            // Projectiles & Effects
            Map.entry("pea", List.of("pea", "peanormal", "peanormal0")),
            Map.entry("frozen_pea", List.of("frozenpea", "icepea", "peafrozen")),
            Map.entry("pea_splat", List.of("peasplat", "peabullethit", "splat")),
            Map.entry("boom", List.of("boom", "explosion", "cherryboom")),

            // Maps
            Map.entry("lawn", List.of("lawn", "background1", "frontyard")),
            Map.entry("lawn2", List.of("lawn2", "background2")),
            Map.entry("lawn3", List.of("lawn3", "background3", "winterfell", "beyondthewall", "snowlawn")),

            // UI, Menus & Backgrounds
            Map.entry("sun", List.of("sun")),
            Map.entry("lawnmower", List.of("lawnmower", "mower")),
            Map.entry("shovel", List.of("shovel")),
            Map.entry("mm", List.of("mm", "mainmenu")),
            Map.entry("menu_bg", List.of("menubg", "selectorscreen", "titlescreen")),
            Map.entry("loading_screen", List.of("loadingscreen")),
            Map.entry("choose_your_plants", List.of("chooseyourplants")),
            Map.entry("pause_menu", List.of("pausemenu")),
            Map.entry("pfp", List.of("pfp", "icon", "appicon")),
            Map.entry("delete_acc", List.of("deleteacc")),
            Map.entry("bgup_in", List.of("bgupin")),
            Map.entry("menu_btn", List.of("menubtn")),
            Map.entry("wave_frame", List.of("waveframe")),
            Map.entry("seed_card", List.of("seedcard")),
            Map.entry("logo", List.of("logo", "pvzlogo")),

            // Seed Cards
            Map.entry("card_sunflower", List.of("cardsunflower", "sunflowercard")),
            Map.entry("card_peashooter", List.of("cardpeashooter", "peashootercard")),
            Map.entry("card_snow_pea", List.of("cardsnowpea", "snowpeacard")),
            Map.entry("card_wallnut", List.of("cardwallnut", "wallnutcard")),
            Map.entry("card_cherry_bomb", List.of("cardcherrybomb", "cherrybombcard"))
    );

    private AssetManager() {}

public static void loadAll() {
        ensureIndexed();
        getFolderFrames("effects/explosion");
        getImage("zombie_charred");
    }

    public static Image getImage(String key) {
        if (key == null || key.isBlank()) return null;
        String cacheKey = key.trim().toLowerCase(Locale.ROOT);
        if (CACHE.containsKey(cacheKey)) {
            return CACHE.get(cacheKey);
        }

        ensureIndexed();
        Image loaded = loadByKey(key);
        CACHE.put(cacheKey, loaded);
        return loaded;
    }

    public static Image getFreshImage(String key) {
        if (key == null || key.isBlank()) return null;
        ensureIndexed();
        return loadByKey(key);
    }

   public static List<Image> getFolderFrames(String folderSubpath) {
        if (folderSubpath == null || folderSubpath.isBlank()) return List.of();
        ensureIndexed();

        String prefix = normalizeSubpath(folderSubpath);
        if (!prefix.endsWith("/")) prefix += "/";

        if (FOLDER_CACHE.containsKey(prefix)) {
            return FOLDER_CACHE.get(prefix);
        }

        List<String> keys = new ArrayList<>();
        for (String p : PATH_INDEX.keySet()) {
            if (p.startsWith(prefix) && !p.substring(prefix.length()).contains("/")) {
                keys.add(p);
            }
        }
        Collections.sort(keys);

        List<Image> frames = new ArrayList<>(keys.size());
        for (String k : keys) {
            Image img = tryLoadFile(PATH_INDEX.get(k));
            if (img != null) {
                frames.add(img);
            }
        }
        FOLDER_CACHE.put(prefix, frames);
        return frames;
    }

    private static synchronized void ensureIndexed() {
        if (indexed) return;
        indexed = true;
        File root = resolveImagesDir();
        if (root != null && root.exists() && root.isDirectory()) {
            scan(root, "");
        }
    }

    private static void scan(File dir, String relativePrefix) {
        File[] files = dir.listFiles();
        if (files == null) return;
        Arrays.sort(files, Comparator.comparing(File::getName));

        for (File f : files) {
            if (f.isDirectory()) {
                String nextPrefix = relativePrefix.isEmpty()
                        ? f.getName()
                        : relativePrefix + "/" + f.getName();
                scan(f, nextPrefix);
            } else if (isImageFile(f.getName())) {
                String stem = normalizeStem(f.getName());
                DISK_INDEX.putIfAbsent(stem, f);

                String rawRel = relativePrefix.isEmpty()
                        ? f.getName()
                        : relativePrefix + "/" + f.getName();
                PATH_INDEX.putIfAbsent(normalizeSubpath(rawRel), f);
            }
        }
    }

    private static Image loadByKey(String key) {
        if (key.contains("/") || key.contains("\\")) {
            File pathMatch = PATH_INDEX.get(normalizeSubpath(key));
            Image img = tryLoadFile(pathMatch);
            if (img != null) return img;
        }

        List<String> candidates = new ArrayList<>();
        candidates.add(normalize(key));
        if (ALIASES.containsKey(key)) {
            candidates.addAll(ALIASES.get(key));
        }
        if (ALIASES.containsKey(key.toLowerCase(Locale.ROOT))) {
            candidates.addAll(ALIASES.get(key.toLowerCase(Locale.ROOT)));
        }

        for (String term : candidates) {
            if (term.contains("/") || term.contains("\\")) {
                Image img = tryLoadFile(PATH_INDEX.get(normalizeSubpath(term)));
                if (img != null) return img;
                continue;
            }
            Image img = tryLoadFile(DISK_INDEX.get(term));
            if (img != null) return img;
        }
        return null;
    }

    private static Image tryLoadFile(File file) {
        if (file == null || !file.exists()) return null;
        Image img = new Image(file.toURI().toString());
        if (!img.isError() && img.getWidth() > 0) {
            return img;
        }
        System.err.println("[AssetManager] Failed to decode " + file.getAbsolutePath()
                + (isWebpFile(file) ? " (File is WebP — open in MS Paint and Save As PNG)" : ""));
        return null;
    }

    private static boolean isWebpFile(File f) {
        try (FileInputStream fis = new FileInputStream(f)) {
            byte[] header = new byte[12];
            if (fis.read(header) >= 12) {
                return "RIFF".equals(new String(header, 0, 4, StandardCharsets.US_ASCII))
                        && "WEBP".equals(new String(header, 8, 4, StandardCharsets.US_ASCII));
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    private static File resolveImagesDir() {
        File direct = new File("images");
        if (direct.exists() && direct.isDirectory()) return direct;

        try {
            URI codeUri = AssetManager.class.getProtectionDomain().getCodeSource().getLocation().toURI();
            File cursor = new File(codeUri);
            for (int i = 0; i < 4 && cursor != null; i++) {
                File candidate = new File(cursor, "images");
                if (candidate.exists() && candidate.isDirectory()) return candidate;
                cursor = cursor.getParentFile();
            }
        } catch (Exception ignored) {
        }
        return direct;
    }

    private static boolean isImageFile(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        return lower.endsWith(".gif") || lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg");
    }

    private static String normalizeStem(String name) {
        int dot = name.lastIndexOf('.');
        String stem = (dot > 0) ? name.substring(0, dot) : name;
        return normalize(stem);
    }

    private static String normalizeSubpath(String rawPath) {
        String p = rawPath.trim().replace('\\', '/').toLowerCase(Locale.ROOT);
        while (p.startsWith("/")) p = p.substring(1);
        if (p.startsWith("images/")) p = p.substring("images/".length());
        int dot = p.lastIndexOf('.');
        int slash = p.lastIndexOf('/');
        if (dot > slash) {
            p = p.substring(0, dot);
        }
        return p;
    }

    private static String normalize(String s) {
        return s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }
}