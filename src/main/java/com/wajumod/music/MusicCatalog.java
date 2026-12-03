package com.wajumod.music;

import java.util.List;

public final class MusicCatalog {
    public record TrackInfo(int index, String id, String title) {}

    public static final List<TrackInfo> TRACKS = List.of(
            new TrackInfo(0,  "kao",                "顔"),
            new TrackInfo(1,  "black_shout",        "BLACK SHOUT"),
            new TrackInfo(2,  "daylight",           "Daylight -デイライト-"),
            new TrackInfo(3,  "fire_bird",          "FIRE BIRD"),
            new TrackInfo(4,  "hell_or_hell",       "HELL! or HELL?"),
            new TrackInfo(5,  "hey_day",            "Hey-day狂騒曲 (カプリチオ)"),
            new TrackInfo(6,  "killkiss",           "KiLLKiSS"),
            new TrackInfo(7,  "yolo",               "Y.O.L.O！！！！！"),
            new TrackInfo(8,  "mugen_mousou",       "夢現妄想世界"),
            new TrackInfo(9,  "silhouette_dance",   "影色舞"),
            new TrackInfo(10, "egao_no_orchestra",  "えがおのオーケストラっ！"),
            new TrackInfo(11, "shuwarin_dreamin",   "しゅわりん☆どり～みん"),
            new TrackInfo(12, "kizuna_music",       "キズナミュージック♪"),
            new TrackInfo(13, "phantom_thief",      "ゴーカ！ごーかい！？ファントムシーフ！"),
            new TrackInfo(14, "teardrops",          "ティアドロップス"),
            new TrackInfo(15, "tenka_toitsu",       "天下トーイツA to Z☆"),
            new TrackInfo(16, "shakunetsu_bonfire", "灼熱 Bonfire!"),
            new TrackInfo(17, "pengyou_de_jiu_dj",  "朋友的酒 DJ")
    );

    public static TrackInfo get(int index) {
        if (index < 0 || index >= TRACKS.size()) {
            return TRACKS.get(0);
        }
        return TRACKS.get(index);
    }

    public static int size() {
        return TRACKS.size();
    }

    private MusicCatalog() {}
}
