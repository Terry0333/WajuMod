package com.wajumod.config;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Client-side configuration for WajuMod (saved in config/wajumod-client.toml).
 * Includes the Eye-Safe / Reduced Flicker toggle for photosensitive players!
 */
public final class WajuClientConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue EYE_SAFE_MODE;
    public static final ForgeConfigSpec.DoubleValue SCREEN_GLARE_INTENSITY;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.push("peacock_light");

        EYE_SAFE_MODE = builder
                .comment("護眼模式 / Eye-Safe Mode: 啟用後大幅降低孔雀燈閃爍頻率、關閉鏡頭震動並大幅壓低螢幕白光覆蓋（適合對高頻閃爍敏感的玩家）。遊戲內預設按 K 鍵可即時切換。")
                .define("eyeSafeMode", false);

        SCREEN_GLARE_INTENSITY = builder
                .comment("直視孔雀燈時的螢幕致盲白光／炫光強度倍率 (0.0 = 關閉螢幕覆蓋, 1.0 = 預設極致致盲, 1.5 = 超級核爆)")
                .defineInRange("screenGlareIntensity", 1.0, 0.0, 1.5);

        builder.pop();
        SPEC = builder.build();
    }

    public static boolean isEyeSafeMode() {
        try {
            return EYE_SAFE_MODE.get();
        } catch (IllegalStateException e) {
            return false;
        }
    }

    public static boolean toggleEyeSafeMode() {
        boolean next = !isEyeSafeMode();
        try {
            EYE_SAFE_MODE.set(next);
            SPEC.save();
        } catch (Exception ignored) {
        }
        return next;
    }

    public static float getScreenGlareIntensity() {
        try {
            return SCREEN_GLARE_INTENSITY.get().floatValue();
        } catch (IllegalStateException e) {
            return 1.0f;
        }
    }

    private WajuClientConfig() {}
}
