package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.entity.king.KingHead;
import com.craisinlord.antarchy.content.item.royal.RoyalStrikes;
import com.craisinlord.antarchy.content.network.RoyalStrikePayload;
import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.anthology.boss.ground.GroundSurface;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class RoyalStrikeRenderer {
    static final float[] RIFT_GLOW = {0.62F, 0.28F, 1.0F};
    private static final double LINK_APART = 2.0D;
    private static final double LINK_LASTS = 8.0D;
    private static final double RING_REACH = 4.0D;
    private static final double RING_GROWS = 8.0D;
    private static final double RING_LASTS = 18.0D;
    private static final double RIFT_LASTS = 12.0D;
    private static final double ECHO_LASTS = 9.0D;
    private static final double NO_FLOOR = -1000.0D;
    private static final double STEEPEST = 3.0D;
    private static final int ECHO_ARMS = 9;
    private static final int MOST_STRIKES = 48;
    private static final List<Strike> STRIKES = new ArrayList<>();
    private static ClientLevel world;

    private record Column(double x, double y, double z, double away, double random) {
    }

    private record Strike(RoyalStrikes.Kind kind, Vec3 origin, List<Vec3> points, List<Column> floor,
                          double began, double lasts, int light, int shape) {
    }

    private RoyalStrikeRenderer() {
    }

    public static void receive(RoyalStrikePayload payload) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || payload.points().isEmpty()) {
            return;
        }
        if (world != level) {
            world = level;
            STRIKES.clear();
        }
        if (STRIKES.size() >= MOST_STRIKES) {
            STRIKES.remove(0);
        }
        RoyalStrikes.Kind kind = RoyalStrikes.Kind.byId(payload.kind());
        Vec3 origin = payload.points().get(0);
        List<Vec3> points = payload.points().stream().map(point -> point.subtract(origin)).toList();
        boolean upsideDown = points.size() > 1 && points.get(1).y < 0.0D;
        boolean ring = kind == RoyalStrikes.Kind.FIRE || kind == RoyalStrikes.Kind.FROST;
        double lasts = switch (kind) {
            case CHAIN -> points.size() * LINK_APART + LINK_LASTS;
            case FIRE, FROST -> RING_LASTS;
            case RIFT -> RIFT_LASTS;
            case ECHO -> ECHO_LASTS;
        };
        Vec3 lit = ring && points.size() > 1 ? payload.points().get(1) : origin.add(0.0D, 0.5D, 0.0D);
        STRIKES.add(new Strike(kind, origin, points, ring ? floor(level, origin, upsideDown) : List.of(), level.getGameTime(), lasts,
                LevelRenderer.getLightColor(level, BlockPos.containing(lit)), level.random.nextInt(500)));
    }

    private static List<Column> floor(ClientLevel level, Vec3 origin, boolean upsideDown) {
        List<Column> columns = new ArrayList<>();
        int reach = Mth.ceil(RING_REACH) + 1;
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                int blockX = Mth.floor(origin.x) + dx;
                int blockZ = Mth.floor(origin.z) + dz;
                double x = blockX + 0.5D - origin.x;
                double z = blockZ + 0.5D - origin.z;
                double away = Math.sqrt(x * x + z * z);
                double y = GroundSurface.height(level, blockX, blockZ, origin.y, upsideDown) - origin.y;
                if (away <= RING_REACH + 0.5D && Math.abs(y) <= STEEPEST) {
                    double random = KingLightning.random(blockX * 3.1D + blockZ * 7.7D);
                    columns.add(new Column(x, upsideDown ? -y : y, upsideDown ? -z : z, away, random));
                }
            }
        }
        return columns;
    }

    public static void render(Camera camera, Matrix4f pose, DeltaTracker delta) {
        if (STRIKES.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.level != world) {
            STRIKES.clear();
            world = null;
            return;
        }
        double now = BossClock.renderTime(delta.getGameTimeDeltaPartialTick(false));
        STRIKES.removeIf(strike -> now - strike.began() > strike.lasts() || now < strike.began() - 20.0D);
        if (STRIKES.isEmpty()) {
            return;
        }
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        PoseStack poseStack = new PoseStack();
        poseStack.mulPose(pose);
        Vec3 eye = camera.getPosition();
        for (Strike strike : STRIKES) {
            Vec3 at = strike.origin().subtract(eye);
            poseStack.pushPose();
            poseStack.translate(at.x, at.y, at.z);
            if (!strike.floor().isEmpty() && strike.points().size() > 1 && strike.points().get(1).y < 0.0D) {
                poseStack.mulPose(Axis.XP.rotationDegrees(180.0F));
            }
            draw(strike, poseStack.last(), buffers, now, Math.max(0.0D, now - strike.began()));
            poseStack.popPose();
        }
        buffers.endBatch();
    }

    private static void draw(Strike strike, PoseStack.Pose pose, MultiBufferSource buffers, double now, double age) {
        switch (strike.kind()) {
            case CHAIN -> chain(strike, pose, buffers, now, age);
            case FIRE -> fire(strike, pose, buffers, age);
            case FROST -> frost(strike, pose, buffers, age);
            case RIFT -> rift(strike, pose, buffers, now, age);
            case ECHO -> echo(strike, pose, buffers, now, age);
        }
    }

    private static double fades(double age, double lasts) {
        return Math.sqrt(Mth.clamp(1.0D - age / lasts, 0.0D, 1.0D));
    }

    private static void chain(Strike strike, PoseStack.Pose pose, MultiBufferSource buffers, double now, double age) {
        KingLightning lightning = new KingLightning(now, NO_FLOOR);
        for (int i = 0; i + 1 < strike.points().size(); i++) {
            double since = age - i * LINK_APART;
            if (since < 0.0D || since > LINK_LASTS) {
                continue;
            }
            double strength = fades(since, LINK_LASTS);
            boolean sky = i == 0;
            double wide = (sky ? 0.3D : 0.15D) * strength;
            lightning.zap(strike.points().get(i), strike.points().get(i + 1), wide, sky ? 1.1D : 0.5D, sky ? 1.4D : 0.7D, strike.shape() + i);
            lightning.draw(pose, buffers, KingLightning.glow(KingHead.CROWN, false), (float) strength);
        }
    }

    private static double grown(double age) {
        double share = Mth.clamp(age / RING_GROWS, 0.0D, 1.0D);
        return RING_REACH * (1.0D - (1.0D - share) * (1.0D - share));
    }

    private static double dies(double age) {
        return Mth.clamp((RING_LASTS - age) / (RING_LASTS - RING_GROWS), 0.0D, 1.0D);
    }

    private static void fire(Strike strike, PoseStack.Pose pose, MultiBufferSource buffers, double age) {
        double radius = grown(age);
        double left = dies(age);
        RoyalSheets sheets = new RoyalSheets(pose, buffers, LightTexture.FULL_BRIGHT);
        for (Column column : strike.floor()) {
            double back = radius - column.away();
            if (back < 0.0D || column.random() > left) {
                continue;
            }
            sheets.top(RoyalSheets.MAGMA, column.x(), column.y() + 0.04D, column.z(), 0.5D);
            double tall = (back < 1.4D ? 0.8D : 0.25D) * (0.6D + column.random() * 0.6D) * left;
            sheets.flame(column.random() < 0.5D ? 0 : 1, column.x(), column.y(), column.z(), 0.5D, tall);
        }
    }

    private static void frost(Strike strike, PoseStack.Pose pose, MultiBufferSource buffers, double age) {
        double radius = grown(age);
        double left = dies(age);
        RoyalSheets sheets = new RoyalSheets(pose, buffers, strike.light());
        for (Column column : strike.floor()) {
            if (radius >= column.away() && column.random() <= left) {
                ResourceLocation ice = column.random() < 0.3D ? RoyalSheets.BLUE_ICE : RoyalSheets.PACKED_ICE;
                sheets.top(ice, column.x(), column.y() + 0.04D, column.z(), 0.5D);
            }
        }
        KingSpikes spikes = new KingSpikes(pose, buffers, strike.light());
        for (Column column : strike.floor()) {
            double back = radius - column.away();
            if (back >= 0.0D && back < 1.8D && column.random() < 0.6D) {
                spikes.put(column.x(), column.y(), column.z(), 0.3D, (0.12D + column.random() * 0.15D) * left);
            }
        }
    }

    private static void rift(Strike strike, PoseStack.Pose pose, MultiBufferSource buffers, double now, double age) {
        double strength = fades(age, RIFT_LASTS);
        KingLightning lightning = new KingLightning(now, NO_FLOOR);
        for (int i = 0; i + 1 < strike.points().size(); i++) {
            lightning.zap(strike.points().get(i), strike.points().get(i + 1), 0.16D * strength, 0.25D, 0.5D, strike.shape() + i);
            lightning.zap(strike.points().get(i), strike.points().get(i + 1), 0.07D * strength, 0.7D, 0.0D, strike.shape() + i + 20);
        }
        lightning.draw(pose, buffers, RIFT_GLOW, (float) strength);
    }

    private static void echo(Strike strike, PoseStack.Pose pose, MultiBufferSource buffers, double now, double age) {
        double strength = fades(age, ECHO_LASTS);
        double reach = 1.0D + 3.0D * Mth.clamp(age / 4.0D, 0.0D, 1.0D);
        KingLightning lightning = new KingLightning(now, NO_FLOOR);
        for (int i = 0; i < ECHO_ARMS; i++) {
            double angle = Mth.TWO_PI * i / ECHO_ARMS + strike.shape();
            double up = KingLightning.random(strike.shape() + i * 5.0D) * 1.4D - 0.5D;
            Vec3 way = new Vec3(Math.sin(angle), up, Math.cos(angle)).normalize();
            lightning.zap(way.scale(reach * 0.35D), way.scale(reach), 0.1D * strength, 0.35D, 0.3D, strike.shape() + i);
        }
        lightning.draw(pose, buffers, RIFT_GLOW, (float) strength);
    }
}
