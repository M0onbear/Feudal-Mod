package com.feudalrealms.client;

import com.feudalrealms.territory.Cell;
import com.feudalrealms.territory.Realm;
import com.feudalrealms.territory.Settlement;
import com.feudalrealms.territory.SettlementPlanner;
import com.feudalrealms.territory.TerritoryMap;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.chunk.WorldChunk;

import java.util.ArrayList;
import java.util.List;

/** North-up minimap with optional territory borders and settlement markers. */
public final class Minimap {
    private static final int SIZE = 96;
    private static final int UNLOADED = 0x101010;

    private static NativeImageBackedTexture tex;
    private static Identifier texId;
    private static long lastUpdate = 0;
    private static final Realm[] realms = new Realm[SIZE * SIZE];
    private static List<Settlement> sites = new ArrayList<>();
    private static int lastX0, lastZ0, lastScale = 1;

    private Minimap() {}

    public static void register() {
        HudRenderCallback.EVENT.register(Minimap::render);
    }

    private static void render(DrawContext ctx, float tickDelta) {
        if (!ClientState.enabled) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null || mc.options.hudHidden) return;

        if (tex == null) {
            tex = new NativeImageBackedTexture(SIZE, SIZE, true);
            texId = mc.getTextureManager().registerDynamicTexture("feudalrealms_minimap", tex);
        }
        long now = System.currentTimeMillis();
        if (now - lastUpdate > 300) {
            update(mc);
            lastUpdate = now;
        }

        double sf = mc.getWindow().getScaleFactor();
        int disp = Math.max(64, (int) (200 / sf));
        int x = mc.getWindow().getScaledWidth() - disp - 8;
        int y = 8;

        ctx.fill(x - 2, y - 2, x + disp + 2, y + disp + 2, 0xFF1B1B1B);
        ctx.drawTexture(texId, x, y, disp, disp, 0f, 0f, SIZE, SIZE, SIZE, SIZE);

        // settlement markers
        for (Settlement s : sites) {
            double px = (double) (s.x() - lastX0) / lastScale / SIZE;
            double pz = (double) (s.z() - lastZ0) / lastScale / SIZE;
            if (px < 0 || px > 1 || pz < 0 || pz > 1) continue;
            int mx = x + (int) (px * disp);
            int mz = y + (int) (pz * disp);
            int r = switch (s.kind()) {
                case VILLAGE -> 1;
                case TOWN -> 2;
                case CASTLE -> 3;
                case CASTLE_TOWN -> 4;
            };
            int color = switch (s.kind()) {
                case VILLAGE -> 0xFFA0724A;
                case TOWN -> 0xFFFFFFFF;
                case CASTLE -> 0xFFFFD34D;
                case CASTLE_TOWN -> 0xFFFF8A1F;
            };
            ctx.fill(mx - r - 1, mz - r - 1, mx + r + 1, mz + r + 1, 0xFF000000);
            ctx.fill(mx - r, mz - r, mx + r, mz + r, color);
        }

        // player marker and facing
        int cx = x + disp / 2, cy = y + disp / 2;
        ctx.fill(cx - 1, cy - 1, cx + 2, cy + 2, 0xFFFF2020);
        double rad = Math.toRadians(mc.player.getYaw());
        int fx = (int) Math.round(-Math.sin(rad) * 6);
        int fz = (int) Math.round(Math.cos(rad) * 6);
        ctx.fill(cx + fx, cy + fz, cx + fx + 2, cy + fz + 2, 0xFFFFFFFF);
        ctx.drawTextWithShadow(mc.textRenderer, "N", x + disp / 2 - 2, y + 2, 0xFFFFFF);

        // realm labels
        TerritoryMap map = ClientState.map();
        int ty = y + disp + 5;
        if (map != null) {
            Realm re = map.realmAt(mc.player.getBlockX(), mc.player.getBlockZ());
            ctx.drawTextWithShadow(mc.textRenderer, Text.literal("Barony of " + map.nameOf(re.barony())), x, ty, 0xFFFFFF);
            ctx.drawTextWithShadow(mc.textRenderer, Text.literal("County of " + map.nameOf(re.county())), x, ty + 10, 0xFFD34D);
            ctx.drawTextWithShadow(mc.textRenderer, Text.literal("Duchy of " + map.nameOf(re.duchy())), x, ty + 20, 0xFF8A1F);
            ctx.drawTextWithShadow(mc.textRenderer, Text.literal("Kingdom of " + map.nameOf(re.kingdom())), x, ty + 30, 0xE03030);
        }
    }

    private static void update(MinecraftClient mc) {
        NativeImage img = tex.getImage();
        if (img == null) return;
        ClientWorld w = mc.world;
        int scale = ClientState.ZOOMS[ClientState.zoom];
        int px = mc.player.getBlockX(), pz = mc.player.getBlockZ();
        int x0 = px - SIZE * scale / 2;
        int z0 = pz - SIZE * scale / 2;
        lastX0 = x0;
        lastZ0 = z0;
        lastScale = scale;

        TerritoryMap tm = ClientState.map();
        boolean borders = ClientState.borders && tm != null;
        if (borders) {
            for (int iz = 0; iz < SIZE; iz++)
                for (int ix = 0; ix < SIZE; ix++)
                    realms[iz * SIZE + ix] = tm.realmAt(x0 + ix * scale, z0 + iz * scale);
        }

        for (int iz = 0; iz < SIZE; iz++) {
            for (int ix = 0; ix < SIZE; ix++) {
                int color = sample(w, x0 + ix * scale, z0 + iz * scale);
                if (borders) {
                    int idx = iz * SIZE + ix;
                    Realm a = realms[idx];
                    Realm right = ix + 1 < SIZE ? realms[idx + 1] : a;
                    Realm down = iz + 1 < SIZE ? realms[idx + SIZE] : a;
                    color = applyBorder(color, a, right, down);
                }
                img.setColor(ix, iz, toAbgr(color));
            }
        }
        tex.upload();

        SettlementPlanner planner = ClientState.planner;
        if (planner != null) {
            int reach = SIZE * scale;
            List<Settlement> visible = new ArrayList<>();
            for (Settlement s : planner.near(px, pz, 2)) {
                if (Math.abs(s.x() - px) <= reach && Math.abs(s.z() - pz) <= reach) visible.add(s);
            }
            sites = visible;
        } else {
            sites = new ArrayList<>();
        }
    }

    private static int applyBorder(int color, Realm a, Realm right, Realm down) {
        if (!a.kingdom().equals(right.kingdom()) || !a.kingdom().equals(down.kingdom())) return mix(color, 0xE03030, 0.9);
        if (!a.duchy().equals(right.duchy()) || !a.duchy().equals(down.duchy())) return mix(color, 0xFF8A1F, 0.85);
        if (!a.county().equals(right.county()) || !a.county().equals(down.county())) return mix(color, 0xFFD34D, 0.8);
        Cell b = a.barony();
        if (!b.equals(right.barony()) || !b.equals(down.barony())) return mix(color, 0xFFFFFF, 0.35);
        return color;
    }

    private static int mix(int base, int over, double alpha) {
        int r = (int) (((base >> 16) & 0xFF) * (1 - alpha) + ((over >> 16) & 0xFF) * alpha);
        int g = (int) (((base >> 8) & 0xFF) * (1 - alpha) + ((over >> 8) & 0xFF) * alpha);
        int b = (int) ((base & 0xFF) * (1 - alpha) + (over & 0xFF) * alpha);
        return (r << 16) | (g << 8) | b;
    }

    private static int toAbgr(int rgb) {
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
        return 0xFF000000 | (b << 16) | (g << 8) | r;
    }

    private static int sample(ClientWorld w, int x, int z) {
        WorldChunk chunk = w.getChunkManager().getWorldChunk(x >> 4, z >> 4);
        if (chunk == null) return UNLOADED;
        int y = chunk.getHeightmap(Heightmap.Type.WORLD_SURFACE).get(x & 15, z & 15);
        if (y <= w.getBottomY()) return UNLOADED;

        BlockPos pos = new BlockPos(x, y - 1, z);
        BlockState state = chunk.getBlockState(pos);

        if (!state.getFluidState().isEmpty()) {
            int depth = 0;
            BlockPos.Mutable m = pos.mutableCopy();
            while (depth < 14 && !chunk.getBlockState(m).getFluidState().isEmpty()) {
                m.move(0, -1, 0);
                depth++;
            }
            double k = Math.max(0.35, 1.0 - depth * 0.05);
            return scale(0x3F76E4, k);
        }

        int color = state.getMapColor(w, pos).color;
        if (color == 0) color = 0x707070;

        int northY = w.getTopY(Heightmap.Type.WORLD_SURFACE, x, z - 1);
        int dy = Math.max(-3, Math.min(3, y - northY));
        return scale(color, 1.0 + dy * 0.08);
    }

    private static int scale(int rgb, double k) {
        int r = Math.min(255, (int) (((rgb >> 16) & 0xFF) * k));
        int g = Math.min(255, (int) (((rgb >> 8) & 0xFF) * k));
        int b = Math.min(255, (int) ((rgb & 0xFF) * k));
        return (r << 16) | (g << 8) | b;
    }
}
