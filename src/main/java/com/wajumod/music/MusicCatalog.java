package com.wajumod.music;

import java.util.List;

public final class MusicCatalog {
    public record TrackInfo(int index, String id, String title, int durationTicks) {}

    public static final List<TrackInfo> TRACKS = List.of(
            new TrackInfo(0,  "kao",                "顔",                                      4843),
            new TrackInfo(1,  "black_shout",        "BLACK SHOUT",                             4913),
            new TrackInfo(2,  "daylight",           "Daylight -デイライト-",                   7003),
            new TrackInfo(3,  "fire_bird",          "FIRE BIRD",                               6451),
            new TrackInfo(4,  "hell_or_hell",       "HELL! or HELL?",                          5647),
            new TrackInfo(5,  "hey_day",            "Hey-day狂騒曲 (カプリチオ)",              4674),
            new TrackInfo(6,  "killkiss",           "KiLLKiSS",                                4175),
            new TrackInfo(7,  "yolo",               "Y.O.L.O！！！！！",                       5417),
            new TrackInfo(8,  "mugen_mousou",       "夢現妄想世界",                             4314),
            new TrackInfo(9,  "silhouette_dance",   "影色舞",                                   4217),
            new TrackInfo(10, "egao_no_orchestra",  "えがおのオーケストラっ！",                4604),
            new TrackInfo(11, "shuwarin_dreamin",   "しゅわりん☆どり～みん",                   4727),
            new TrackInfo(12, "kizuna_music",       "キズナミュージック♪",                     6308),
            new TrackInfo(13, "phantom_thief",      "ゴーカ！ごーかい！？ファントムシーフ！",  4397),
            new TrackInfo(14, "teardrops",          "ティアドロップス",                         4343),
            new TrackInfo(15, "tenka_toitsu",       "天下トーイツA to Z☆",                    4371),
            new TrackInfo(16, "shakunetsu_bonfire", "灼熱 Bonfire!",                           4496),
            new TrackInfo(17, "pengyou_de_jiu_dj",  "朋友的酒 DJ",                              3749)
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
