package com.wajumod.block;

import net.minecraft.ChatFormatting;

/**
 * Shared lighting modes & high-saturation concert palettes for the upgraded 厄介孔雀燈 (Peacock Light).
 */
public final class PeacockLightMode {
    public static final int MODE_STROBE = 0;         // 高頻爆閃（1-2 Tick 死白↔高飽和螢光色極速跳動）
    public static final int MODE_RAINBOW_CHAOS = 1;  // 厄介彩虹亂閃（11 根燈條獨立隨機狂閃高飽和螢光色）
    public static final int MODE_BAND_OVERDRIVE = 2; // 應援純色爆亮（各團應援色最高過曝亮度）
    public static final int MODE_COUNT = 3;

    public record BandColor(String nameZh, int rgb, ChatFormatting chatColor) {
        public float r() { return ((rgb >> 16) & 0xFF) / 255.0f; }
        public float g() { return ((rgb >> 8) & 0xFF) / 255.0f; }
        public float b() { return (rgb & 0xFF) / 255.0f; }
    }

    // 0: Classic Ultra-Orange (UO) + 1..10: All 10 BanG Dream! Band Support Colors!
    public static final BandColor[] BAND_COLORS = {
            new BandColor("UO 究極橘",             0xFF5500, ChatFormatting.GOLD),
            new BandColor("Poppin'Party 粉紅",     0xFF2E88, ChatFormatting.LIGHT_PURPLE),
            new BandColor("Afterglow 緋紅",         0xFF1A2A, ChatFormatting.RED),
            new BandColor("Pastel＊Palettes 薄荷綠", 0x18FFA8, ChatFormatting.GREEN),
            new BandColor("Roselia 皇家紫",         0x8A2BFF, ChatFormatting.DARK_PURPLE),
            new BandColor("Hello, Happy World! 陽光黃", 0xFFE600, ChatFormatting.YELLOW),
            new BandColor("Morfonica 冰藍",         0x2CC2FF, ChatFormatting.AQUA),
            new BandColor("RAISE A SUILEN 電光青",  0x00FFF2, ChatFormatting.AQUA),
            new BandColor("MyGO!!!!! 天空藍",       0x2299FF, ChatFormatting.BLUE),
            new BandColor("Ave Mujica 緋暗紅",      0xE60039, ChatFormatting.DARK_RED),
            new BandColor("夢限大MewType 霓虹桃",   0xFF22D4, ChatFormatting.LIGHT_PURPLE)
    };

    // Ultra-saturated chaotic fluorescent palette for 厄介彩虹亂閃 (pink, cyan, blinding white, yellow, electric purple, UO orange, neon green)
    public static final int[] CHAOS_NEON_PALETTE = {
            0xFF1493, // 螢光粉
            0x00FFFF, // 亮青
            0xFFFFFF, // 刺眼死白
            0xFFEE00, // 亮黃
            0xBF00FF, // 電光紫
            0xFF5500, // UO 究極橘
            0x39FF14, // 螢光綠
            0xFFFFFF  // 加權死白，強化過曝感
    };

    public static int clampMode(int mode) {
        if (mode < 0 || mode >= MODE_COUNT) return MODE_STROBE;
        return mode;
    }

    public static int clampColor(int colorIndex) {
        if (colorIndex < 0 || colorIndex >= BAND_COLORS.length) return 0;
        return colorIndex;
    }

    public static BandColor getBandColor(int colorIndex) {
        return BAND_COLORS[clampColor(colorIndex)];
    }

    public static String getModeNameZh(int mode) {
        return switch (clampMode(mode)) {
            case MODE_STROBE -> "高頻爆閃（極速過曝頻閃）";
            case MODE_RAINBOW_CHAOS -> "厄介彩虹亂閃（全燈條隨機狂閃）";
            case MODE_BAND_OVERDRIVE -> "應援純色爆亮（極致過曝常亮）";
            default -> "高頻爆閃";
        };
    }

    public static ChatFormatting getModeChatColor(int mode) {
        return switch (clampMode(mode)) {
            case MODE_STROBE -> ChatFormatting.GOLD;
            case MODE_RAINBOW_CHAOS -> ChatFormatting.LIGHT_PURPLE;
            case MODE_BAND_OVERDRIVE -> ChatFormatting.AQUA;
            default -> ChatFormatting.GOLD;
        };
    }

    /** Fast deterministic hash selecting a chaotic neon color per rod per 1-2 tick step! */
    public static int chaosColorForRod(long posSeed, int rodIndex, long step) {
        long h = posSeed * 0x9E3779B97F4A7C15L ^ (rodIndex * 0xBF58476D1CE4E5B9L) ^ (step * 0x94D049BB133111EBL);
        h ^= (h >>> 30);
        h *= 0xBF58476D1CE4E5B9L;
        h ^= (h >>> 27);
        int idx = (int) (Math.abs(h) % CHAOS_NEON_PALETTE.length);
        return CHAOS_NEON_PALETTE[idx];
    }

    private PeacockLightMode() {}
}
