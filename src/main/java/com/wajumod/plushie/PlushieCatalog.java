package com.wajumod.plushie;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class PlushieCatalog {

    public record PlushieInfo(
            String id,
            String band,
            String nameZh,
            String versionZh,
            String nameEn,
            int bandColor,
            float defaultScale
    ) {
        public String itemId() {
            return "plushie_" + id;
        }
    }

    public static final List<PlushieInfo> ALL = List.of(
            // Poppin'Party (5)
            new PlushieInfo("popipa_kasumi", "Poppin'Party", "戶山香澄", "樂團服", "Toyama Kasumi", 0xFF3377, 1.0f),
            new PlushieInfo("popipa_tae", "Poppin'Party", "花園多惠", "樂團服", "Hanazono Tae", 0xFF3377, 1.0f),
            new PlushieInfo("popipa_rimi", "Poppin'Party", "牛込里美", "樂團服", "Ushigome Rimi", 0xFF3377, 1.0f),
            new PlushieInfo("popipa_saaya", "Poppin'Party", "山吹沙綾", "樂團服", "Yamabuki Saaya", 0xFF3377, 1.0f),
            new PlushieInfo("popipa_arisa", "Poppin'Party", "市谷有咲", "樂團服", "Ichigaya Arisa", 0xFF3377, 1.0f),

            // Afterglow (5)
            new PlushieInfo("afterglow_ran", "Afterglow", "美竹蘭", "樂團服", "Mitake Ran", 0xE53344, 1.0f),
            new PlushieInfo("afterglow_moca", "Afterglow", "青葉摩卡", "樂團服", "Aoba Moca", 0xE53344, 1.0f),
            new PlushieInfo("afterglow_himari", "Afterglow", "上原緋瑪麗", "樂團服", "Uehara Himari", 0xE53344, 1.0f),
            new PlushieInfo("afterglow_tomoe", "Afterglow", "宇田川巴", "樂團服", "Udagawa Tomoe", 0xE53344, 1.0f),
            new PlushieInfo("afterglow_tsugumi", "Afterglow", "羽澤鶇", "樂團服", "Hazawa Tsugumi", 0xE53344, 1.0f),

            // Pastel＊Palettes (5)
            new PlushieInfo("pasupare_aya", "Pastel＊Palettes", "丸山彩", "樂團服", "Maruyama Aya", 0x33DDAA, 1.0f),
            new PlushieInfo("pasupare_hina", "Pastel＊Palettes", "冰川日菜", "樂團服", "Hikawa Hina", 0x33DDAA, 1.0f),
            new PlushieInfo("pasupare_chisato", "Pastel＊Palettes", "白鷺千聖", "樂團服", "Shirasagi Chisato", 0x33DDAA, 1.0f),
            new PlushieInfo("pasupare_maya", "Pastel＊Palettes", "大和麻彌", "樂團服", "Yamato Maya", 0x33DDAA, 1.0f),
            new PlushieInfo("pasupare_eve", "Pastel＊Palettes", "若宮伊芙", "樂團服", "Wakamiya Eve", 0x33DDAA, 1.0f),

            // Roselia (5)
            new PlushieInfo("roselia_yukina", "Roselia", "湊友希那", "樂團服", "Minato Yukina", 0x6655EE, 1.0f),
            new PlushieInfo("roselia_sayo", "Roselia", "冰川紗夜", "樂團服", "Hikawa Sayo", 0x6655EE, 1.0f),
            new PlushieInfo("roselia_lisa", "Roselia", "今井莉莎", "樂團服", "Imai Lisa", 0x6655EE, 1.0f),
            new PlushieInfo("roselia_ako", "Roselia", "宇田川亞子", "樂團服", "Udagawa Ako", 0x6655EE, 1.0f),
            new PlushieInfo("roselia_rinko", "Roselia", "白金燐子", "樂團服", "Shirokane Rinko", 0x6655EE, 1.0f),

            // Hello, Happy World! (5)
            new PlushieInfo("hhw_kokoro", "Hello, Happy World!", "弦卷心", "樂團服", "Tsurumaki Kokoro", 0xFFBB22, 1.0f),
            new PlushieInfo("hhw_kaoru", "Hello, Happy World!", "瀨田薰", "樂團服", "Seta Kaoru", 0xFFBB22, 1.0f),
            new PlushieInfo("hhw_hagumi", "Hello, Happy World!", "北澤育美", "樂團服", "Kitazawa Hagumi", 0xFFBB22, 1.0f),
            new PlushieInfo("hhw_kanon", "Hello, Happy World!", "松原花音", "樂團服", "Matsubara Kanon", 0xFFBB22, 1.0f),
            new PlushieInfo("hhw_michelle", "Hello, Happy World!", "米歇爾", "樂團服", "Michelle", 0xFFBB22, 1.0f),

            // Morfonica (5)
            new PlushieInfo("morfonica_mashiro", "Morfonica", "倉田真白", "樂團服", "Kurata Mashiro", 0x55AAFF, 1.0f),
            new PlushieInfo("morfonica_touko", "Morfonica", "桐谷透子", "樂團服", "Kirigaya Touko", 0x55AAFF, 1.0f),
            new PlushieInfo("morfonica_nanami", "Morfonica", "廣町七深", "樂團服", "Hiromachi Nanami", 0x55AAFF, 1.0f),
            new PlushieInfo("morfonica_tsukushi", "Morfonica", "二葉筑紫", "樂團服", "Futaba Tsukushi", 0x55AAFF, 1.0f),
            new PlushieInfo("morfonica_rui", "Morfonica", "八潮瑠唯", "樂團服", "Yashio Rui", 0x55AAFF, 1.0f),

            // RAISE A SUILEN (5)
            new PlushieInfo("ras_layer", "RAISE A SUILEN", "LAYER", "樂團服", "LAYER", 0x33CCCC, 1.0f),
            new PlushieInfo("ras_lock", "RAISE A SUILEN", "LOCK", "樂團服", "LOCK", 0x33CCCC, 1.0f),
            new PlushieInfo("ras_masking", "RAISE A SUILEN", "MASKING", "樂團服", "MASKING", 0x33CCCC, 1.0f),
            new PlushieInfo("ras_pareo", "RAISE A SUILEN", "PAREO", "樂團服", "PAREO", 0x33CCCC, 1.0f),
            new PlushieInfo("ras_chu2", "RAISE A SUILEN", "CHU²", "樂團服", "CHU²", 0x33CCCC, 1.0f),

            // MyGO!!!!! 樂團服 (5)
            new PlushieInfo("mygo_tomori", "MyGO!!!!!", "高松燈", "樂團服", "Takamatsu Tomori", 0x3388BB, 1.0f),
            new PlushieInfo("mygo_anon", "MyGO!!!!!", "千早愛音", "樂團服", "Chihaya Anon", 0x3388BB, 1.0f),
            new PlushieInfo("mygo_rana", "MyGO!!!!!", "要樂奈", "樂團服", "Kaname Rana", 0x3388BB, 1.0f),
            new PlushieInfo("mygo_soyo", "MyGO!!!!!", "長崎爽世", "樂團服", "Nagasaki Soyo", 0x3388BB, 1.0f),
            new PlushieInfo("mygo_taki", "MyGO!!!!!", "椎名立希", "樂團服", "Shiina Taki", 0x3388BB, 1.0f),

            // MyGO!!!!! 制服Ver. (5)
            new PlushieInfo("mygo_tomori_uniform", "MyGO!!!!!", "高松燈", "制服Ver.", "Takamatsu Tomori (Uniform)", 0x3388BB, 1.0f),
            new PlushieInfo("mygo_anon_uniform", "MyGO!!!!!", "千早愛音", "制服Ver.", "Chihaya Anon (Uniform)", 0x3388BB, 1.0f),
            new PlushieInfo("mygo_rana_uniform", "MyGO!!!!!", "要樂奈", "制服Ver.", "Kaname Rana (Uniform)", 0x3388BB, 1.0f),
            new PlushieInfo("mygo_soyo_uniform", "MyGO!!!!!", "長崎爽世", "制服Ver.", "Nagasaki Soyo (Uniform)", 0x3388BB, 1.0f),
            new PlushieInfo("mygo_taki_uniform", "MyGO!!!!!", "椎名立希", "制服Ver.", "Shiina Taki (Uniform)", 0x3388BB, 1.0f),

            // CRYCHIC (5)
            new PlushieInfo("crychic_tomori", "CRYCHIC", "高松燈", "CRYCHIC", "Takamatsu Tomori", 0x7799AA, 1.0f),
            new PlushieInfo("crychic_sakiko", "CRYCHIC", "豐川祥子", "CRYCHIC", "Togawa Sakiko", 0x7799AA, 1.0f),
            new PlushieInfo("crychic_mutsumi", "CRYCHIC", "若葉睦", "CRYCHIC", "Wakaba Mutsumi", 0x7799AA, 1.0f),
            new PlushieInfo("crychic_soyo", "CRYCHIC", "長崎爽世", "CRYCHIC", "Nagasaki Soyo", 0x7799AA, 1.0f),
            new PlushieInfo("crychic_taki", "CRYCHIC", "椎名立希", "CRYCHIC", "Shiina Taki", 0x7799AA, 1.0f),

            // Ave Mujica 演出服 (10: 無面具Ver. + 面具Ver.)
            new PlushieInfo("avemujica_doloris", "Ave Mujica", "Doloris", "無面具Ver.", "Doloris (Unmasked)", 0xAA2244, 1.0f),
            new PlushieInfo("avemujica_doloris_masked", "Ave Mujica", "Doloris", "面具Ver.", "Doloris (Masked)", 0xAA2244, 1.0f),
            new PlushieInfo("avemujica_mortis", "Ave Mujica", "Mortis", "無面具Ver.", "Mortis (Unmasked)", 0xAA2244, 1.0f),
            new PlushieInfo("avemujica_mortis_masked", "Ave Mujica", "Mortis", "面具Ver.", "Mortis (Masked)", 0xAA2244, 1.0f),
            new PlushieInfo("avemujica_timoris", "Ave Mujica", "Timoris", "無面具Ver.", "Timoris (Unmasked)", 0xAA2244, 1.0f),
            new PlushieInfo("avemujica_timoris_masked", "Ave Mujica", "Timoris", "面具Ver.", "Timoris (Masked)", 0xAA2244, 1.0f),
            new PlushieInfo("avemujica_amoris", "Ave Mujica", "Amoris", "無面具Ver.", "Amoris (Unmasked)", 0xAA2244, 1.0f),
            new PlushieInfo("avemujica_amoris_masked", "Ave Mujica", "Amoris", "面具Ver.", "Amoris (Masked)", 0xAA2244, 1.0f),
            new PlushieInfo("avemujica_oblivionis", "Ave Mujica", "Oblivionis", "無面具Ver.", "Oblivionis (Unmasked)", 0xAA2244, 1.0f),
            new PlushieInfo("avemujica_oblivionis_masked", "Ave Mujica", "Oblivionis", "面具Ver.", "Oblivionis (Masked)", 0xAA2244, 1.0f),

            // Ave Mujica 制服 / 便服Ver. (5)
            new PlushieInfo("avemujica_uika_uniform", "Ave Mujica", "三角初華", "制服Ver.", "Misumi Uika (Uniform)", 0xAA2244, 1.0f),
            new PlushieInfo("avemujica_mutsumi_uniform", "Ave Mujica", "若葉睦", "制服Ver.", "Wakaba Mutsumi (Uniform)", 0xAA2244, 1.0f),
            new PlushieInfo("avemujica_umiri_uniform", "Ave Mujica", "八幡海鈴", "制服Ver.", "Yahata Umiri (Uniform)", 0xAA2244, 1.0f),
            new PlushieInfo("avemujica_sakiko_uniform", "Ave Mujica", "豐川祥子", "制服Ver.", "Togawa Sakiko (Uniform)", 0xAA2244, 1.0f),
            new PlushieInfo("avemujica_nyamu_casual", "Ave Mujica", "祐天寺若麥", "便服Ver.", "Yuutenji Nyamu (Casual)", 0xAA2244, 1.0f),

            // Ave Mujica Mortis人偶 (2: 一點大尺寸 & 大尺寸)
            new PlushieInfo("avemujica_mortis_doll", "Ave Mujica", "Mortis人偶", "一點大尺寸", "Mortis Doll (Medium)", 0xAA2244, 1.12f),
            new PlushieInfo("avemujica_mortis_doll_large", "Ave Mujica", "Mortis人偶", "大尺寸", "Mortis Doll (Large)", 0xAA2244, 1.65f),

            // sumimi (2)
            new PlushieInfo("sumimi_mana", "sumimi", "真奈", "樂團服", "Mana", 0xFFAA55, 1.0f),
            new PlushieInfo("sumimi_uika", "sumimi", "初華", "樂團服", "Uika", 0xFFAA55, 1.0f),

            // 夢限大MewType (5)
            new PlushieInfo("mewtype_arale", "夢限大MewType", "仲町阿拉蕾", "樂團服", "Nakamachi Arale", 0xFF66CC, 1.0f),
            new PlushieInfo("mewtype_nonoka", "夢限大MewType", "宮永野乃花", "樂團服", "Miyanaga Nonoka", 0xFF66CC, 1.0f),
            new PlushieInfo("mewtype_ritsu", "夢限大MewType", "峰月律", "樂團服", "Minetsuki Ritsu", 0xFF66CC, 1.0f),
            new PlushieInfo("mewtype_miyako", "夢限大MewType", "藤都子", "樂團服", "Fuji Miyako", 0xFF66CC, 1.0f),
            new PlushieInfo("mewtype_yuno", "夢限大MewType", "千石由乃", "樂團服", "Sengoku Yuno", 0xFF66CC, 1.0f)
    );

    public static final Map<String, PlushieInfo> BY_ID;

    static {
        Map<String, PlushieInfo> map = new LinkedHashMap<>();
        for (PlushieInfo info : ALL) {
            map.put(info.id(), info);
        }
        BY_ID = Collections.unmodifiableMap(map);
    }

    public static PlushieInfo getOrDefault(String id) {
        return BY_ID.getOrDefault(id, ALL.get(0));
    }

    private PlushieCatalog() {}
}
