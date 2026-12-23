package com.wajumod.client;

import com.wajumod.WajuMod;
import com.wajumod.entity.PlushieEntity;
import com.wajumod.plushie.PlushieBandRoster;
import com.wajumod.plushie.PlushieCatalog;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * High-performance client-side interaction engine for:
 *  1. 樂團齊聚特效 (Full Band Reunion within 7.5 blocks, connected-cluster aware & outfit-agnostic!)
 *  2. CP／組合貼貼彩蛋 (118+ Iconic & Rare Pairings within 1.5 blocks, hearts/sway/floating speech bubbles!)
 *
 * Performance optimization:
 *  - World plushie scan executes ONLY once every 30 ticks (1.5 seconds).
 *  - Multi-band simultaneous reunions are announced cleanly in Chat + Actionbar so ZERO
 *    band announcements ever get overwritten when placing multiple bands or shared-member bands!
 */
@Mod.EventBusSubscriber(modid = WajuMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class PlushieSocialManager {

    private static final int SCAN_INTERVAL_TICKS = 30; // Scan once every 1.5 seconds!
    private static final double BAND_REUNION_RADIUS = 7.5;
    private static final double BAND_REUNION_RADIUS_SQ = BAND_REUNION_RADIUS * BAND_REUNION_RADIUS;
    private static final double NOTIFY_RANGE_SQ = 48.0 * 48.0; // Notify within 48 blocks!
    private static final long REUNION_CHIME_COOLDOWN_TICKS = 100L; // 5s anti-spam per cluster

    public static final class EntityVisualState {
        public boolean reunitedNow = false;
        public int bandColor = 0xFFFFFF;
        public float auraAlpha = 0.0f;
        public int reunionHopTicks = 0;
        public String reunitedBandId = null;

        public boolean cpPairedNow = false;
        public float cpSwayWeight = 0.0f;
        public float cpPhaseOffset = 0.0f;
        public int cpAccentColor = 0xFF88BB;

        @Nullable
        public String bubbleText = null;
        public int bubbleAccentColor = 0xFF88BB;
        public int bubbleTicksRemaining = 0;
        public int bubbleTotalTicks = 64;
    }

    /** Tracks an active reunited spatial cluster of a specific band so multiple stages of the same band also celebrate! */
    private static final class ActiveBandCluster {
        final String bandId;
        final Set<Integer> memberIds;
        boolean notifiedPlayer = false;
        long lastChimeTick = -9999L;

        ActiveBandCluster(String bandId, Set<Integer> memberIds) {
            this.bandId = bandId;
            this.memberIds = new HashSet<>(memberIds);
        }

        boolean overlapsWith(Set<Integer> otherIds) {
            for (Integer id : otherIds) {
                if (memberIds.contains(id)) return true;
            }
            return false;
        }
    }

    private static final class ActivePairGroup {
        final String key;
        final PlushiePairingRegistry.PairingRule rule;
        final List<Integer> entityIds;
        long nextBubbleTick;
        long nextHeartTick;
        int lastQuoteIdx = -1;
        long lastSeenScanTick;

        ActivePairGroup(String key, PlushiePairingRegistry.PairingRule rule, List<Integer> entityIds,
                        long firstBubbleTick, long firstHeartTick, long scanTick) {
            this.key = key;
            this.rule = rule;
            this.entityIds = entityIds;
            this.nextBubbleTick = firstBubbleTick;
            this.nextHeartTick = firstHeartTick;
            this.lastSeenScanTick = scanTick;
        }
    }

    private static final Map<Integer, EntityVisualState> ENTITY_STATES = new ConcurrentHashMap<>();
    private static final Map<String, ActivePairGroup> ACTIVE_PAIRS = new HashMap<>();
    private static final List<ActiveBandCluster> ACTIVE_BAND_CLUSTERS = new ArrayList<>();

    private static int tickCounter = 0;

    @Nullable
    public static EntityVisualState getVisualState(int entityId) {
        return ENTITY_STATES.get(entityId);
    }

    public static void reset() {
        ENTITY_STATES.clear();
        ACTIVE_PAIRS.clear();
        ACTIVE_BAND_CLUSTERS.clear();
        tickCounter = 0;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.isPaused()) return;

        PlushiePairingRegistry.ensureLoaded();
        long gameTick = level.getGameTime();
        RandomSource rand = level.getRandom();

        // 1. Periodic lightweight scan (once every 1.5 seconds = 30 ticks!)
        if ((tickCounter++ % SCAN_INTERVAL_TICKS) == 0) {
            runPeriodicScan(level, gameTick, rand);
        }

        if (ENTITY_STATES.isEmpty() && ACTIVE_PAIRS.isEmpty()) return;

        // 2. Smooth per-tick fade, hop countdown, bubble countdown & sparse ambient particles
        Iterator<Map.Entry<Integer, EntityVisualState>> it = ENTITY_STATES.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, EntityVisualState> entry = it.next();
            int eid = entry.getKey();
            EntityVisualState st = entry.getValue();
            Entity raw = level.getEntity(eid);
            if (!(raw instanceof PlushieEntity plushie) || raw.isRemoved()) {
                it.remove();
                continue;
            }

            if (st.reunitedNow) {
                st.auraAlpha = Math.min(1.0f, st.auraAlpha + 0.05f);
            } else {
                st.auraAlpha = Math.max(0.0f, st.auraAlpha - 0.04f);
            }

            if (st.reunionHopTicks > 0) {
                st.reunionHopTicks--;
            }

            if (st.cpPairedNow) {
                st.cpSwayWeight = Math.min(1.0f, st.cpSwayWeight + 0.06f);
            } else {
                st.cpSwayWeight = Math.max(0.0f, st.cpSwayWeight - 0.05f);
            }

            if (st.bubbleTicksRemaining > 0) {
                st.bubbleTicksRemaining--;
                if (st.bubbleTicksRemaining == 0) {
                    st.bubbleText = null;
                }
            }

            if (st.reunitedNow && st.auraAlpha > 0.5f && rand.nextInt(28) == 0) {
                float s = plushie.getPlushieScale();
                double px = plushie.getX() + (rand.nextDouble() - 0.5) * 0.55 * s;
                double py = plushie.getY() + (0.20 + rand.nextDouble() * 0.55) * s;
                double pz = plushie.getZ() + (rand.nextDouble() - 0.5) * 0.55 * s;

                if (rand.nextInt(3) == 0) {
                    double noteHue = rgbToNoteColor(st.bandColor);
                    level.addParticle(ParticleTypes.NOTE, px, py + 0.15 * s, pz, noteHue, 0.0, 0.0);
                } else {
                    float r = ((st.bandColor >> 16) & 0xFF) / 255.0f;
                    float g = ((st.bandColor >> 8) & 0xFF) / 255.0f;
                    float b = (st.bandColor & 0xFF) / 255.0f;
                    level.addParticle(new DustParticleOptions(new Vector3f(r, g, b), 0.75f),
                            px, py, pz, 0.0, 0.025, 0.0);
                }
            }

            if (!st.reunitedNow && !st.cpPairedNow && st.auraAlpha <= 0.001f
                    && st.cpSwayWeight <= 0.001f && st.reunionHopTicks == 0 && st.bubbleTicksRemaining == 0) {
                it.remove();
            }
        }

        // 3. Process active CP pair hearts & 10-20s randomized floating speech bubbles!
        for (ActivePairGroup pair : ACTIVE_PAIRS.values()) {
            if (gameTick >= pair.nextHeartTick) {
                pair.nextHeartTick = gameTick + 28 + rand.nextInt(32);
                spawnPairMidpointParticle(level, pair, rand);
            }
            if (gameTick >= pair.nextBubbleTick) {
                int minT = PlushiePairingRegistry.getBubbleMinIntervalTicks();
                int maxT = PlushiePairingRegistry.getBubbleMaxIntervalTicks();
                pair.nextBubbleTick = gameTick + minT + rand.nextInt(Math.max(1, maxT - minT + 1));
                triggerPairSpeechBubble(level, pair, rand);
            }
        }
    }

    private static void runPeriodicScan(ClientLevel level, long gameTick, RandomSource rand) {
        List<PlushieEntity> plushies = new ArrayList<>();
        for (Entity e : level.entitiesForRendering()) {
            if (e instanceof PlushieEntity p && !p.isRemoved()) {
                plushies.add(p);
            }
        }

        for (EntityVisualState st : ENTITY_STATES.values()) {
            st.reunitedNow = false;
            st.cpPairedNow = false;
        }

        if (plushies.size() < 2) {
            ACTIVE_BAND_CLUSTERS.clear();
            ACTIVE_PAIRS.clear();
            return;
        }

        Map<String, List<PlushieEntity>> byCharacter = new HashMap<>();
        for (PlushieEntity p : plushies) {
            String key = PlushieBandRoster.getCanonicalCharacter(p.getPlushieId());
            byCharacter.computeIfAbsent(key, k -> new ArrayList<>()).add(p);
        }

        // =====================================================================
        // A. BAND REUNION DETECTION (Connected Spatial Clusters within 7.5 blocks!)
        //    Handles wide stages, scaled dolls, duplicate band groups, AND simultaneous
        //    multi-band reunions (e.g. MyGO + CRYCHIC or Ave Mujica + sumimi) without EVER
        //    dropping or overwriting any band's notification!
        // =====================================================================
        List<ActiveBandCluster> nextClusters = new ArrayList<>();
        List<PlushieBandRoster.BandDefinition> newlyNotifiedBandsThisScan = new ArrayList<>();

        for (PlushieBandRoster.BandDefinition band : PlushieBandRoster.BANDS) {
            boolean allExistAnywhere = true;
            for (String reqChar : band.requiredMembers()) {
                if (!byCharacter.containsKey(reqChar)) {
                    allExistAnywhere = false;
                    break;
                }
            }
            if (!allExistAnywhere) continue;

            List<PlushieEntity> bandPlushies = new ArrayList<>();
            for (String reqChar : band.requiredMembers()) {
                bandPlushies.addAll(byCharacter.get(reqChar));
            }

            // Split into connected spatial clusters (BFS with edge threshold BAND_REUNION_RADIUS = 7.5m)
            List<List<PlushieEntity>> spatialClusters = buildSpatialClusters(bandPlushies, BAND_REUNION_RADIUS_SQ);

            for (List<PlushieEntity> cluster : spatialClusters) {
                Set<String> foundChars = new HashSet<>();
                Set<Integer> clusterIds = new HashSet<>();
                for (PlushieEntity p : cluster) {
                    foundChars.add(PlushieBandRoster.getCanonicalCharacter(p.getPlushieId()));
                    clusterIds.add(p.getId());
                }
                if (foundChars.size() < band.requiredMembers().size()) continue;

                // Match against previously active cluster of the same band (preserves notified state cleanly)
                ActiveBandCluster existing = findMatchingCluster(band.id(), clusterIds);
                boolean newlyFormed = (existing == null);
                ActiveBandCluster tracker = (existing != null) ? existing : new ActiveBandCluster(band.id(), clusterIds);
                tracker.memberIds.clear();
                tracker.memberIds.addAll(clusterIds);
                nextClusters.add(tracker);

                for (PlushieEntity member : cluster) {
                    EntityVisualState st = ENTITY_STATES.computeIfAbsent(member.getId(), k -> new EntityVisualState());
                    boolean shouldSetColor = !st.reunitedNow || PlushieBandRoster.isNativeBand(member.getPlushieId(), band);
                    st.reunitedNow = true;
                    if (shouldSetColor) {
                        st.bandColor = band.officialColor();
                        st.reunitedBandId = band.id();
                    }
                    if (newlyFormed || !tracker.notifiedPlayer) {
                        st.reunionHopTicks = 14;
                    }
                }

                // Trigger celebration if newly formed OR player just walked into range of an unannounced cluster!
                if (!tracker.notifiedPlayer) {
                    boolean notified = celebrateBandCluster(level, band, cluster, tracker, gameTick, rand, newlyNotifiedBandsThisScan.size());
                    if (notified) {
                        tracker.notifiedPlayer = true;
                        newlyNotifiedBandsThisScan.add(band);
                    }
                }
            }
        }

        ACTIVE_BAND_CLUSTERS.clear();
        ACTIVE_BAND_CLUSTERS.addAll(nextClusters);

        // If 1 or more bands reunited on this scan, also display a combined summary on the Actionbar
        // (while every single band ALREADY got its own permanent Chat line so none are ever lost!)
        if (!newlyNotifiedBandsThisScan.isEmpty()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
                if (newlyNotifiedBandsThisScan.size() == 1) {
                    PlushieBandRoster.BandDefinition b = newlyNotifiedBandsThisScan.get(0);
                    mc.player.displayClientMessage(buildBandToast(b), true);
                } else {
                    StringBuilder names = new StringBuilder();
                    for (int i = 0; i < newlyNotifiedBandsThisScan.size(); i++) {
                        if (i > 0) names.append("、");
                        names.append(newlyNotifiedBandsThisScan.get(i).displayName());
                    }
                    mc.player.displayClientMessage(
                            Component.literal("✨ 樂團齊聚：" + names + " ✨").withStyle(ChatFormatting.YELLOW),
                            true);
                }
            }
        }

        // =====================================================================
        // B. CP / ICONIC PAIRINGS DETECTION (per-rule radius, default 1.5 blocks!)
        // =====================================================================
        double defaultPairR = PlushiePairingRegistry.getPairRadius();
        List<PlushiePairingRegistry.PairingRule> rules = PlushiePairingRegistry.getRules();

        for (PlushiePairingRegistry.PairingRule rule : rules) {
            boolean allPresent = true;
            String firstChar = null;
            for (String m : rule.members()) {
                if (!byCharacter.containsKey(m)) {
                    allPresent = false;
                    break;
                }
                if (firstChar == null) firstChar = m;
            }
            if (!allPresent || firstChar == null) continue;

            double ruleR = rule.effectiveRadius(defaultPairR);
            double ruleRSq = ruleR * ruleR;

            for (PlushieEntity anchor : byCharacter.get(firstChar)) {
                List<PlushieEntity> matched = new ArrayList<>(rule.members().size());
                matched.add(anchor);
                boolean complete = true;

                for (String m : rule.members()) {
                    if (m.equals(firstChar)) continue;
                    PlushieEntity bestPartner = null;
                    double bestDistSq = ruleRSq;
                    for (PlushieEntity candidate : byCharacter.get(m)) {
                        double dSq = anchor.distanceToSqr(candidate);
                        if (dSq <= bestDistSq) {
                            boolean closeToAll = true;
                            for (PlushieEntity prev : matched) {
                                if (prev.distanceToSqr(candidate) > ruleRSq * 2.25) {
                                    closeToAll = false;
                                    break;
                                }
                            }
                            if (closeToAll) {
                                bestDistSq = dSq;
                                bestPartner = candidate;
                            }
                        }
                    }
                    if (bestPartner == null) {
                        complete = false;
                        break;
                    }
                    matched.add(bestPartner);
                }

                if (complete) {
                    int[] sortedIds = new int[matched.size()];
                    for (int i = 0; i < matched.size(); i++) {
                        sortedIds[i] = matched.get(i).getId();
                    }
                    Arrays.sort(sortedIds);
                    String pairKey = rule.id() + ":" + Arrays.toString(sortedIds);

                    List<Integer> idList = new ArrayList<>(sortedIds.length);
                    for (int id : sortedIds) idList.add(id);

                    ActivePairGroup existing = ACTIVE_PAIRS.get(pairKey);
                    if (existing == null) {
                        long firstBubble = gameTick + 40 + rand.nextInt(50);
                        long firstHeart = gameTick + 10 + rand.nextInt(15);
                        ACTIVE_PAIRS.put(pairKey, new ActivePairGroup(pairKey, rule, idList, firstBubble, firstHeart, gameTick));
                    } else {
                        existing.lastSeenScanTick = gameTick;
                    }

                    float sharedPhase = (Math.abs(pairKey.hashCode()) % 360) * 0.05f;
                    for (PlushieEntity member : matched) {
                        EntityVisualState st = ENTITY_STATES.computeIfAbsent(member.getId(), k -> new EntityVisualState());
                        st.cpPairedNow = true;
                        st.cpPhaseOffset = sharedPhase;
                        st.cpAccentColor = rule.accentColor();
                    }
                }
            }
        }

        ACTIVE_PAIRS.values().removeIf(pair -> pair.lastSeenScanTick != gameTick);
    }

    private static List<List<PlushieEntity>> buildSpatialClusters(List<PlushieEntity> entities, double maxEdgeDistSq) {
        List<List<PlushieEntity>> clusters = new ArrayList<>();
        boolean[] visited = new boolean[entities.size()];
        Deque<Integer> queue = new ArrayDeque<>();

        for (int i = 0; i < entities.size(); i++) {
            if (visited[i]) continue;
            visited[i] = true;
            queue.add(i);
            List<PlushieEntity> cluster = new ArrayList<>();

            while (!queue.isEmpty()) {
                int idx = queue.poll();
                PlushieEntity cur = entities.get(idx);
                cluster.add(cur);
                for (int j = 0; j < entities.size(); j++) {
                    if (!visited[j] && cur.distanceToSqr(entities.get(j)) <= maxEdgeDistSq) {
                        visited[j] = true;
                        queue.add(j);
                    }
                }
            }
            clusters.add(cluster);
        }
        return clusters;
    }

    @Nullable
    private static ActiveBandCluster findMatchingCluster(String bandId, Set<Integer> clusterIds) {
        for (ActiveBandCluster c : ACTIVE_BAND_CLUSTERS) {
            if (c.bandId.equals(bandId) && c.overlapsWith(clusterIds)) {
                return c;
            }
        }
        return null;
    }

    private static Component buildBandToast(PlushieBandRoster.BandDefinition band) {
        return Component.literal("✨ ")
                .withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(band.displayName())
                        .withStyle(Style.EMPTY.withColor(band.officialColor()).withBold(true)))
                .append(Component.literal(" 全員齊聚！（" + band.requiredMembers().size() + "/" + band.requiredMembers().size() + "） ✨")
                        .withStyle(ChatFormatting.WHITE));
    }

    private static boolean celebrateBandCluster(ClientLevel level, PlushieBandRoster.BandDefinition band,
                                                List<PlushieEntity> members, ActiveBandCluster tracker,
                                                long gameTick, RandomSource rand, int chordIndex) {
        double cx = 0, cy = 0, cz = 0;
        for (PlushieEntity m : members) {
            cx += m.getX();
            cy += m.getY();
            cz += m.getZ();
        }
        int n = Math.max(1, members.size());
        cx /= n; cy /= n; cz /= n;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.player.distanceToSqr(cx, cy, cz) > NOTIFY_RANGE_SQ) {
            return false; // Wait until player is within 48 blocks so they don't miss the celebration!
        }

        // Celebratory sparkle + musical note burst on each reunited member!
        Vector3f col = new Vector3f(band.r(), band.g(), band.b());
        for (PlushieEntity m : members) {
            float s = m.getPlushieScale();
            for (int i = 0; i < 6; i++) {
                level.addParticle(new DustParticleOptions(col, 1.05f),
                        m.getX() + (rand.nextDouble() - 0.5) * 0.65 * s,
                        m.getY() + (0.25 + rand.nextDouble() * 0.65) * s,
                        m.getZ() + (rand.nextDouble() - 0.5) * 0.65 * s,
                        0.0, 0.04, 0.0);
            }
            level.addParticle(ParticleTypes.NOTE,
                    m.getX(), m.getY() + 0.72 * s, m.getZ(),
                    rgbToNoteColor(band.officialColor()), 0.0, 0.0);
            level.addParticle(ParticleTypes.END_ROD,
                    m.getX() + (rand.nextDouble() - 0.5) * 0.35 * s,
                    m.getY() + 0.55 * s,
                    m.getZ() + (rand.nextDouble() - 0.5) * 0.35 * s,
                    0.0, 0.05, 0.0);
        }

        if (gameTick - tracker.lastChimeTick >= REUNION_CHIME_COOLDOWN_TICKS) {
            tracker.lastChimeTick = gameTick;
            float pitchShift = Math.min(0.45f, chordIndex * 0.08f);
            level.playLocalSound(cx, cy + 0.5, cz, SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.AMBIENT, 0.85f, 1.20f + pitchShift, false);
            if (chordIndex == 0) {
                level.playLocalSound(cx, cy + 0.5, cz, SoundEvents.PLAYER_LEVELUP,
                        SoundSource.AMBIENT, 0.42f, 1.55f, false);
            }
            // Send permanent Chat announcement (never overwritten when 2+ bands reunite together!)
            mc.player.displayClientMessage(buildBandToast(band), false);
        }
        return true;
    }

    private static void spawnPairMidpointParticle(ClientLevel level, ActivePairGroup pair, RandomSource rand) {
        double mx = 0, my = 0, mz = 0;
        int valid = 0;
        for (int eid : pair.entityIds) {
            Entity e = level.getEntity(eid);
            if (e instanceof PlushieEntity p && !p.isRemoved()) {
                mx += p.getX();
                my += p.getY() + 0.52 * p.getPlushieScale();
                mz += p.getZ();
                valid++;
            }
        }
        if (valid < 2) return;
        mx /= valid; my /= valid; mz /= valid;

        if (rand.nextInt(3) != 0) {
            level.addParticle(ParticleTypes.HEART,
                    mx + (rand.nextDouble() - 0.5) * 0.28,
                    my + rand.nextDouble() * 0.14,
                    mz + (rand.nextDouble() - 0.5) * 0.28,
                    0.0, 0.03, 0.0);
        } else {
            level.addParticle(ParticleTypes.END_ROD,
                    mx + (rand.nextDouble() - 0.5) * 0.32,
                    my + rand.nextDouble() * 0.16,
                    mz + (rand.nextDouble() - 0.5) * 0.32,
                    0.0, 0.035, 0.0);
        }
    }

    private static void triggerPairSpeechBubble(ClientLevel level, ActivePairGroup pair, RandomSource rand) {
        List<String> quotes = pair.rule.quotes();
        if (quotes.isEmpty()) return;

        int qIdx = rand.nextInt(quotes.size());
        if (quotes.size() > 1 && qIdx == pair.lastQuoteIdx) {
            qIdx = (qIdx + 1) % quotes.size();
        }
        pair.lastQuoteIdx = qIdx;
        String quote = quotes.get(qIdx);

        List<PlushieEntity> liveMembers = new ArrayList<>();
        for (int eid : pair.entityIds) {
            Entity e = level.getEntity(eid);
            if (e instanceof PlushieEntity p && !p.isRemoved()) {
                EntityVisualState st = ENTITY_STATES.get(eid);
                if (st != null && st.bubbleTicksRemaining > 0) {
                    return;
                }
                liveMembers.add(p);
            }
        }
        if (liveMembers.size() < 2) return;

        PlushieEntity speaker = pickSpeakerForQuote(liveMembers, quote, rand);
        EntityVisualState st = ENTITY_STATES.computeIfAbsent(speaker.getId(), k -> new EntityVisualState());
        int dur = PlushiePairingRegistry.getBubbleDurationTicks();
        st.bubbleText = quote;
        st.bubbleAccentColor = pair.rule.accentColor();
        st.bubbleTotalTicks = dur;
        st.bubbleTicksRemaining = dur;
    }

    private static PlushieEntity pickSpeakerForQuote(List<PlushieEntity> members, String quote, RandomSource rand) {
        int colonIdx = quote.indexOf('：');
        if (colonIdx > 0 && colonIdx <= 8) {
            String prefix = quote.substring(0, colonIdx).trim();
            for (PlushieEntity p : members) {
                PlushieCatalog.PlushieInfo info = PlushieCatalog.BY_ID.get(p.getPlushieId());
                if (info != null) {
                    String nameZh = info.nameZh();
                    if (nameZh.contains(prefix) || prefix.contains(nameZh)) {
                        return p;
                    }
                    String canon = PlushieBandRoster.getCanonicalCharacter(p.getPlushieId());
                    if (matchesShortAlias(canon, prefix)) {
                        return p;
                    }
                }
            }
        }
        return members.get(rand.nextInt(members.size()));
    }

    private static boolean matchesShortAlias(String canon, String prefix) {
        return switch (canon) {
            case "uika" -> prefix.contains("初華") || prefix.contains("Doloris");
            case "sakiko" -> prefix.contains("祥") || prefix.contains("Oblivionis");
            case "mutsumi" -> prefix.contains("睦") || prefix.contains("Mortis");
            case "umiri" -> prefix.contains("海鈴") || prefix.contains("Timoris");
            case "nyamu" -> prefix.contains("若麥") || prefix.contains("Amoris");
            case "tomori" -> prefix.contains("燈");
            case "anon" -> prefix.contains("愛音");
            case "soyo" -> prefix.contains("爽世");
            case "taki" -> prefix.contains("立希");
            case "rana" -> prefix.contains("樂奈");
            case "arale" -> prefix.contains("阿拉蕾");
            case "nonoka" -> prefix.contains("野乃花");
            case "ritsu" -> prefix.contains("律");
            case "miyako" -> prefix.contains("都子");
            case "yuno" -> prefix.contains("由乃");
            default -> false;
        };
    }

    private static double rgbToNoteColor(int rgb) {
        float r = ((rgb >> 16) & 0xFF) / 255.0f;
        float g = ((rgb >> 8) & 0xFF) / 255.0f;
        float b = (rgb & 0xFF) / 255.0f;
        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float delta = max - min;
        if (delta < 1e-4f) return 0.5;
        float h;
        if (max == r) {
            h = ((g - b) / delta) % 6.0f;
        } else if (max == g) {
            h = (b - r) / delta + 2.0f;
        } else {
            h = (r - g) / delta + 4.0f;
        }
        h /= 6.0f;
        if (h < 0.0f) h += 1.0f;
        return h;
    }

    private PlushieSocialManager() {}
}
