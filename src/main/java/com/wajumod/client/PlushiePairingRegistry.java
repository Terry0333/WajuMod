package com.wajumod.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.wajumod.WajuMod;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Loads the clean, human-editable CP & iconic pairings table from:
 *   config/wajumod_pairings.json  (auto-exported & auto-merged with new built-in pairings!)
 *
 * Players can freely add/edit pairings, quotes, pair radius, or bubble intervals in
 * config/wajumod_pairings.json and press F3+T in-game to hot-reload immediately!
 * When WajuMod updates with newly added built-in pairings (higher presetVersion),
 * new entries are cleanly merged into config/wajumod_pairings.json WITHOUT overwriting
 * any custom user edits!
 */
public final class PlushiePairingRegistry {
    private static final Logger LOGGER = LoggerFactory.getLogger(PlushiePairingRegistry.class);
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final ResourceLocation BUNDLED_JSON =
            new ResourceLocation(WajuMod.MOD_ID, "plushie_pairings.json");
    private static final String CONFIG_FILE_NAME = "wajumod_pairings.json";

    public record PairingRule(
            String id,
            String title,
            Set<String> members,
            int accentColor,
            double customRadius, // <= 0 means use global pairRadius
            List<String> quotes
    ) {
        public double effectiveRadius(double defaultRadius) {
            return customRadius > 0.0 ? customRadius : defaultRadius;
        }
    }

    private static volatile boolean loaded = false;
    private static volatile double pairRadius = 1.5;
    private static volatile int bubbleMinIntervalTicks = 200; // 10s
    private static volatile int bubbleMaxIntervalTicks = 400; // 20s
    private static volatile int bubbleDurationTicks = 64;     // 3.2s
    private static volatile List<PairingRule> rules = Collections.emptyList();

    public static void ensureLoaded() {
        if (!loaded) {
            reload();
        }
    }

    public static void reload() {
        Path configPath = FMLPaths.CONFIGDIR.get().resolve(CONFIG_FILE_NAME);
        String bundledText = readBundledJson();
        String activeText = null;

        if (!Files.exists(configPath)) {
            if (bundledText != null) {
                writeQuietly(configPath, bundledText);
                activeText = bundledText;
            }
        } else {
            try {
                String existingText = Files.readString(configPath, StandardCharsets.UTF_8);
                activeText = mergeIfNeeded(configPath, existingText, bundledText);
            } catch (Exception e) {
                LOGGER.warn("WajuMod: Failed reading {}, falling back to bundled pairings JSON", configPath, e);
                activeText = bundledText;
            }
        }

        if (activeText != null) {
            parseJson(activeText);
        }
        loaded = true;
    }

    /**
     * If the mod's bundled presetVersion is newer than the user's config file,
     * cleanly appends any newly added built-in pairings by ID without touching user edits!
     */
    private static String mergeIfNeeded(Path configPath, String existingText, String bundledText) {
        if (bundledText == null) return existingText;
        try {
            JsonObject userRoot = GSON.fromJson(existingText, JsonObject.class);
            JsonObject bundledRoot = GSON.fromJson(bundledText, JsonObject.class);
            if (userRoot == null || bundledRoot == null) return existingText;

            int userVer = userRoot.has("presetVersion") ? userRoot.get("presetVersion").getAsInt() : 1;
            int bundledVer = bundledRoot.has("presetVersion") ? bundledRoot.get("presetVersion").getAsInt() : 1;
            if (userVer >= bundledVer) {
                return existingText;
            }

            JsonArray userArr = userRoot.getAsJsonArray("pairings");
            JsonArray bundledArr = bundledRoot.getAsJsonArray("pairings");
            if (userArr == null) {
                userArr = new JsonArray();
                userRoot.add("pairings", userArr);
            }

            Set<String> removedIds = new HashSet<>();
            if (bundledRoot.has("removedBuiltins") && bundledRoot.get("removedBuiltins").isJsonArray()) {
                for (JsonElement el : bundledRoot.getAsJsonArray("removedBuiltins")) {
                    removedIds.add(el.getAsString());
                }
            }

            JsonArray cleanedUserArr = new JsonArray();
            Set<String> existingIds = new HashSet<>();
            int removed = 0;
            for (JsonElement el : userArr) {
                if (el.isJsonObject() && el.getAsJsonObject().has("id")) {
                    String id = el.getAsJsonObject().get("id").getAsString();
                    if (removedIds.contains(id)) {
                        removed++;
                        continue;
                    }
                    existingIds.add(id);
                }
                cleanedUserArr.add(el);
            }

            int added = 0;
            if (bundledArr != null) {
                for (JsonElement el : bundledArr) {
                    if (el.isJsonObject() && el.getAsJsonObject().has("id")) {
                        String id = el.getAsJsonObject().get("id").getAsString();
                        if (!existingIds.contains(id)) {
                            cleanedUserArr.add(el);
                            existingIds.add(id);
                            added++;
                        }
                    }
                }
            }

            userRoot.add("pairings", cleanedUserArr);
            userRoot.addProperty("presetVersion", bundledVer);
            String merged = GSON.toJson(userRoot);
            writeQuietly(configPath, merged);
            LOGGER.info("WajuMod: Updated {} (+{} added, -{} retired built-ins, presetVersion {} -> {})",
                    configPath, added, removed, userVer, bundledVer);
            return merged;
        } catch (Exception e) {
            LOGGER.warn("WajuMod: Could not merge pairings config, keeping existing file", e);
            return existingText;
        }
    }

    private static void writeQuietly(Path path, String content) {
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, content, StandardCharsets.UTF_8);
        } catch (Exception e) {
            LOGGER.warn("WajuMod: Could not save {}", path, e);
        }
    }

    private static String readBundledJson() {
        try {
            Optional<Resource> res = Minecraft.getInstance().getResourceManager().getResource(BUNDLED_JSON);
            if (res.isPresent()) {
                try (InputStream is = res.get().open()) {
                    return new String(is.readAllBytes(), StandardCharsets.UTF_8);
                }
            }
        } catch (Exception ignored) {
        }
        try (InputStream is = PlushiePairingRegistry.class.getResourceAsStream("/assets/wajumod/plushie_pairings.json")) {
            if (is != null) {
                return new String(is.readAllBytes(), StandardCharsets.UTF_8);
            }
        } catch (Exception e) {
            LOGGER.error("WajuMod: Failed reading bundled plushie_pairings.json", e);
        }
        return null;
    }

    private static void parseJson(String jsonText) {
        try {
            JsonObject root = GSON.fromJson(jsonText, JsonObject.class);
            if (root == null) return;

            if (root.has("pairRadius")) {
                pairRadius = Math.max(0.6, Math.min(6.0, root.get("pairRadius").getAsDouble()));
            }
            if (root.has("bubbleMinIntervalSeconds")) {
                bubbleMinIntervalTicks = Math.max(60, (int) Math.round(root.get("bubbleMinIntervalSeconds").getAsDouble() * 20.0));
            }
            if (root.has("bubbleMaxIntervalSeconds")) {
                bubbleMaxIntervalTicks = Math.max(bubbleMinIntervalTicks + 20,
                        (int) Math.round(root.get("bubbleMaxIntervalSeconds").getAsDouble() * 20.0));
            }
            if (root.has("bubbleDurationSeconds")) {
                bubbleDurationTicks = Math.max(30, (int) Math.round(root.get("bubbleDurationSeconds").getAsDouble() * 20.0));
            }

            List<PairingRule> parsed = new ArrayList<>();
            JsonArray arr = root.getAsJsonArray("pairings");
            if (arr != null) {
                for (JsonElement elem : arr) {
                    if (!elem.isJsonObject()) continue;
                    JsonObject obj = elem.getAsJsonObject();
                    String id = obj.has("id") ? obj.get("id").getAsString() : ("pair_" + parsed.size());
                    String title = obj.has("title") ? obj.get("title").getAsString() : id;
                    int color = parseHexColor(obj.has("color") ? obj.get("color").getAsString() : "#FF88BB");

                    Set<String> members = new LinkedHashSet<>();
                    JsonArray memArr = obj.getAsJsonArray("members");
                    if (memArr != null) {
                        for (JsonElement m : memArr) {
                            String key = m.getAsString().trim().toLowerCase();
                            if (!key.isEmpty()) members.add(key);
                        }
                    }

                    List<String> quotes = new ArrayList<>();
                    JsonArray qArr = obj.getAsJsonArray("quotes");
                    if (qArr != null) {
                        for (JsonElement q : qArr) {
                            String txt = q.getAsString().trim();
                            if (!txt.isEmpty()) quotes.add(txt);
                        }
                    }

                    double customRadius = obj.has("radius") ? obj.get("radius").getAsDouble() : -1.0;

                    if (members.size() >= 2 && !quotes.isEmpty()) {
                        parsed.add(new PairingRule(id, title, Collections.unmodifiableSet(members), color,
                                customRadius, Collections.unmodifiableList(quotes)));
                    }
                }
            }
            parsed.sort((a, b) -> Integer.compare(b.members().size(), a.members().size()));
            rules = Collections.unmodifiableList(parsed);
            LOGGER.info("WajuMod: Loaded {} CP/pairing rules (radius={}m, bubble={}..{}s)",
                    rules.size(), pairRadius, bubbleMinIntervalTicks / 20.0, bubbleMaxIntervalTicks / 20.0);
        } catch (Exception e) {
            LOGGER.error("WajuMod: Error parsing plushie_pairings.json", e);
        }
    }

    private static int parseHexColor(String hex) {
        try {
            String clean = hex.trim();
            if (clean.startsWith("#")) clean = clean.substring(1);
            return Integer.parseInt(clean, 16) & 0xFFFFFF;
        } catch (Exception e) {
            return 0xFF88BB;
        }
    }

    public static List<PairingRule> getRules() {
        ensureLoaded();
        return rules;
    }

    public static double getPairRadius() {
        ensureLoaded();
        return pairRadius;
    }

    public static int getBubbleMinIntervalTicks() {
        ensureLoaded();
        return bubbleMinIntervalTicks;
    }

    public static int getBubbleMaxIntervalTicks() {
        ensureLoaded();
        return bubbleMaxIntervalTicks;
    }

    public static int getBubbleDurationTicks() {
        ensureLoaded();
        return bubbleDurationTicks;
    }

    private PlushiePairingRegistry() {}
}
