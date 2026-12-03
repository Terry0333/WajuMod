package com.wajumod.client;

import com.wajumod.block.entity.SpeakerBlockEntity;
import com.wajumod.music.MusicCatalog;
import com.wajumod.network.ModNetwork;
import com.wajumod.network.SpeakerActionC2SPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

public class SpeakerScreen extends Screen {
    private static final int PANEL_W = 286;
    private static final int PANEL_H = 228;
    private static final int VISIBLE_ROWS = 7;
    private static final int ROW_H = 20;

    private final BlockPos speakerPos;
    private int trackIndex;
    private boolean playing;
    private int playMode;
    private int scrollOffset = 0;

    private Button modeButton;

    public SpeakerScreen(BlockPos speakerPos, int trackIndex, boolean playing, int playMode) {
        super(Component.literal("娃聚藍牙音響"));
        this.speakerPos = speakerPos;
        this.trackIndex = Math.max(0, Math.min(MusicCatalog.size() - 1, trackIndex));
        this.playing = playing;
        this.playMode = Math.floorMod(playMode, 3);
        this.scrollOffset = Math.max(0, Math.min(maxScroll(), this.trackIndex - 2));
    }

    public BlockPos getSpeakerPos() {
        return speakerPos;
    }

    public int getTrackIndex() {
        return trackIndex;
    }

    public void syncState(int trackIndex, boolean playing, int playMode) {
        this.trackIndex = Math.max(0, Math.min(MusicCatalog.size() - 1, trackIndex));
        this.playing = playing;
        this.playMode = Math.floorMod(playMode, 3);
        if (modeButton != null) {
            modeButton.setMessage(Component.literal(modeButtonLabel(this.playMode)));
        }
    }

    private static String modeButtonLabel(int mode) {
        return switch (mode) {
            case SpeakerBlockEntity.MODE_AUTO_NEXT -> "🔁 列表連播";
            case SpeakerBlockEntity.MODE_LOOP_SINGLE -> "🔂 單曲循環";
            default -> "▶ 單次播放";
        };
    }

    private int maxScroll() {
        return Math.max(0, MusicCatalog.size() - VISIBLE_ROWS);
    }

    private int panelX() {
        return (this.width - PANEL_W) / 2;
    }

    private int panelY() {
        return (this.height - PANEL_H) / 2;
    }

    @Override
    protected void init() {
        int px = panelX();
        int py = panelY();
        int btnY = py + PANEL_H - 28;

        addRenderableWidget(Button.builder(Component.literal("⏮ 上一首"), b ->
                ModNetwork.sendToServer(new SpeakerActionC2SPacket(speakerPos, SpeakerActionC2SPacket.ACTION_PREV, 0)))
                .bounds(px + 10, btnY, 62, 20).build());

        addRenderableWidget(Button.builder(Component.literal("⏹ 停止"), b ->
                ModNetwork.sendToServer(new SpeakerActionC2SPacket(speakerPos, SpeakerActionC2SPacket.ACTION_STOP, 0)))
                .bounds(px + 76, btnY, 54, 20).build());

        addRenderableWidget(Button.builder(Component.literal("⏭ 下一首"), b ->
                ModNetwork.sendToServer(new SpeakerActionC2SPacket(speakerPos, SpeakerActionC2SPacket.ACTION_NEXT, 0)))
                .bounds(px + 134, btnY, 62, 20).build());

        modeButton = addRenderableWidget(Button.builder(
                Component.literal(modeButtonLabel(playMode)), b ->
                ModNetwork.sendToServer(new SpeakerActionC2SPacket(speakerPos, SpeakerActionC2SPacket.ACTION_TOGGLE_MODE, 0)))
                .bounds(px + 200, btnY, 76, 20).build());
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (delta > 0 && scrollOffset > 0) {
            scrollOffset--;
            return true;
        } else if (delta < 0 && scrollOffset < maxScroll()) {
            scrollOffset++;
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int px = panelX();
            int py = panelY();
            int listX = px + 10;
            int listY = py + 48;
            int listW = PANEL_W - 28;
            if (mouseX >= listX && mouseX <= listX + listW && mouseY >= listY && mouseY < listY + VISIBLE_ROWS * ROW_H) {
                int row = (int) ((mouseY - listY) / ROW_H);
                int idx = scrollOffset + row;
                if (idx >= 0 && idx < MusicCatalog.size()) {
                    ModNetwork.sendToServer(new SpeakerActionC2SPacket(speakerPos, SpeakerActionC2SPacket.ACTION_PLAY, idx));
                    return true;
                }
            }
            int sbX = px + PANEL_W - 14;
            if (mouseX >= sbX - 2 && mouseX <= sbX + 8 && mouseY >= listY && mouseY < listY + VISIBLE_ROWS * ROW_H) {
                double frac = (mouseY - listY) / (double) (VISIBLE_ROWS * ROW_H);
                scrollOffset = Math.max(0, Math.min(maxScroll(), (int) Math.round(frac * maxScroll())));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);

        int px = panelX();
        int py = panelY();

        g.fill(px - 2, py - 2, px + PANEL_W + 2, py + PANEL_H + 2, 0xFF33DDFF);
        g.fill(px, py, px + PANEL_W, py + PANEL_H, 0xF0181A22);

        g.fill(px, py, px + PANEL_W, py + 42, 0xFF222634);
        g.drawCenteredString(this.font, "♪ 娃聚藍牙音響 — 歌單點播（共 " + MusicCatalog.size() + " 首）", px + PANEL_W / 2, py + 8, 0xFF66EEFF);

        String status = playing
                ? "▶ 正在播放：" + MusicCatalog.get(trackIndex).title()
                : "⏹ 目前待機（點擊下方歌名即可播放）";
        g.drawCenteredString(this.font, status, px + PANEL_W / 2, py + 24, playing ? 0xFFFF88CC : 0xFFAAAAAA);

        int listX = px + 10;
        int listY = py + 48;
        int listW = PANEL_W - 28;
        int listH = VISIBLE_ROWS * ROW_H;
        g.fill(listX - 1, listY - 1, listX + listW + 1, listY + listH + 1, 0xFF3A4054);
        g.fill(listX, listY, listX + listW, listY + listH, 0xFF101219);

        for (int row = 0; row < VISIBLE_ROWS; row++) {
            int idx = scrollOffset + row;
            if (idx >= MusicCatalog.size()) break;
            MusicCatalog.TrackInfo track = MusicCatalog.get(idx);
            int ry = listY + row * ROW_H;
            boolean hovered = mouseX >= listX && mouseX <= listX + listW && mouseY >= ry && mouseY < ry + ROW_H;
            boolean isCurrent = playing && idx == trackIndex;

            int bg = isCurrent ? 0xFF2C4D6B : (hovered ? 0xFF292E40 : (row % 2 == 0 ? 0xFF151822 : 0xFF12151E));
            g.fill(listX, ry, listX + listW, ry + ROW_H - 1, bg);

            String prefix = isCurrent ? "♪ " : String.format("%02d. ", idx + 1);
            int textColor = isCurrent ? 0xFF66FFEE : (hovered ? 0xFFFFFFFF : 0xFFD6DCE8);
            g.drawString(this.font, prefix + track.title(), listX + 6, ry + 6, textColor, false);
        }

        int sbX = px + PANEL_W - 14;
        g.fill(sbX, listY, sbX + 6, listY + listH, 0xFF262B3A);
        if (maxScroll() > 0) {
            int thumbH = Math.max(20, (listH * VISIBLE_ROWS) / MusicCatalog.size());
            int thumbY = listY + (int) (((listH - thumbH) * (double) scrollOffset) / maxScroll());
            g.fill(sbX, thumbY, sbX + 6, thumbY + thumbH, 0xFF55CCEE);
        }

        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
