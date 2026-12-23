package com.wajumod.plushie;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Automatically maps every plushie ID in PlushieCatalog (across all outfit versions!)
 * to her canonical BanG Dream! character key and builds the full 12-band roster table
 * with official BanG Dream! band colors!
 *
 * Because classification is by canonical character key, mixing outfit versions
 * (e.g. stage outfit Tomori + uniform Anon + uniform Soyo + stage Taki + stage Rana)
 * seamlessly triggers full band reunions and CP easter eggs!
 */
public final class PlushieBandRoster {

    public record BandDefinition(
            String id,
            String displayName,
            int officialColor,
            Set<String> requiredMembers
    ) {
        public float r() { return ((officialColor >> 16) & 0xFF) / 255.0f; }
        public float g() { return ((officialColor >> 8) & 0xFF) / 255.0f; }
        public float b() { return (officialColor & 0xFF) / 255.0f; }
    }

    public static final List<BandDefinition> BANDS = List.of(
            new BandDefinition("popipa", "Poppin'Party", 0xFF3377,
                    Set.of("kasumi", "tae", "rimi", "saaya", "arisa")),
            new BandDefinition("afterglow", "Afterglow", 0xE53344,
                    Set.of("ran", "moca", "himari", "tomoe", "tsugumi")),
            new BandDefinition("pasupare", "Pastel＊Palettes", 0x33DDAA,
                    Set.of("aya", "hina", "chisato", "maya", "eve")),
            new BandDefinition("roselia", "Roselia", 0x6655EE,
                    Set.of("yukina", "sayo", "lisa", "ako", "rinko")),
            new BandDefinition("hhw", "Hello, Happy World!", 0xFFBB22,
                    Set.of("kokoro", "kaoru", "hagumi", "kanon", "michelle")),
            new BandDefinition("morfonica", "Morfonica", 0x55AAFF,
                    Set.of("mashiro", "touko", "nanami", "tsukushi", "rui")),
            new BandDefinition("ras", "RAISE A SUILEN", 0x33CCCC,
                    Set.of("layer", "lock", "masking", "pareo", "chu2")),
            new BandDefinition("mygo", "MyGO!!!!!", 0x3388BB,
                    Set.of("tomori", "anon", "rana", "soyo", "taki")),
            new BandDefinition("crychic", "CRYCHIC", 0x7799AA,
                    Set.of("tomori", "sakiko", "mutsumi", "soyo", "taki")),
            new BandDefinition("avemujica", "Ave Mujica", 0xAA2244,
                    Set.of("uika", "mutsumi", "umiri", "nyamu", "sakiko")),
            new BandDefinition("sumimi", "sumimi", 0xFFAA55,
                    Set.of("mana", "uika")),
            new BandDefinition("mewtype", "夢限大MewType", 0xFF66CC,
                    Set.of("arale", "nonoka", "ritsu", "miyako", "yuno")),
            new BandDefinition("all_vocals", "全樂團主唱大齊聚", 0xFFD700,
                    Set.of("kasumi", "ran", "aya", "yukina", "kokoro", "mashiro", "layer", "tomori", "uika", "arale"))
    );

    private static final Map<String, String> PLUSHIE_TO_CHARACTER;

    static {
        Map<String, String> map = new LinkedHashMap<>();
        // Automatically derive canonical character keys for all 74 plushies in PlushieCatalog.ALL
        for (PlushieCatalog.PlushieInfo info : PlushieCatalog.ALL) {
            map.put(info.id(), deriveCanonicalKey(info.id()));
        }
        PLUSHIE_TO_CHARACTER = Collections.unmodifiableMap(map);
    }

    private static String deriveCanonicalKey(String plushieId) {
        // Explicit multi-persona / special puppet mappings (Ave Mujica stage personas <-> real names)
        return switch (plushieId) {
            case "avemujica_doloris", "avemujica_doloris_masked", "avemujica_uika_uniform", "sumimi_uika" -> "uika";
            case "avemujica_mortis", "avemujica_mortis_masked", "avemujica_mutsumi_uniform", "crychic_mutsumi" -> "mutsumi";
            case "avemujica_timoris", "avemujica_timoris_masked", "avemujica_umiri_uniform" -> "umiri";
            case "avemujica_amoris", "avemujica_amoris_masked", "avemujica_nyamu_casual" -> "nyamu";
            case "avemujica_oblivionis", "avemujica_oblivionis_masked", "avemujica_sakiko_uniform", "crychic_sakiko" -> "sakiko";
            case "avemujica_mortis_doll", "avemujica_mortis_doll_large" -> "mortis_doll";
            default -> {
                // Strip band prefix (e.g. "mygo_", "popipa_", "crychic_") & outfit suffix ("_uniform", "_casual", "_masked")
                String s = plushieId;
                int firstUnderscore = s.indexOf('_');
                if (firstUnderscore >= 0 && firstUnderscore + 1 < s.length()) {
                    s = s.substring(firstUnderscore + 1);
                }
                for (String suffix : new String[]{"_uniform", "_casual", "_masked"}) {
                    if (s.endsWith(suffix)) {
                        s = s.substring(0, s.length() - suffix.length());
                    }
                }
                yield s;
            }
        };
    }

    public static String getCanonicalCharacter(String plushieId) {
        return PLUSHIE_TO_CHARACTER.getOrDefault(plushieId, deriveCanonicalKey(plushieId));
    }

    /** Returns true if a band matches the plushie's own listed band (used as tie-breaker when a character is in 2 bands). */
    public static boolean isNativeBand(String plushieId, BandDefinition band) {
        PlushieCatalog.PlushieInfo info = PlushieCatalog.BY_ID.get(plushieId);
        return info != null && band.displayName().equals(info.band());
    }

    private PlushieBandRoster() {}
}
