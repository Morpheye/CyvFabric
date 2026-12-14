package net.cyvfabric.event.events;

import net.cyvfabric.config.CyvClientConfig;
import net.cyvfabric.util.parkour.LandingBlock;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.AABB;
import org.mcpk.protocol.client.common.ClientSession;
import org.mcpk.protocol.client.fabric.ParkourProtocolService;
import org.mcpk.protocol.core.model.CommonPermissions;

/// Highlights the landing block / momentum block (and their offset conditions) in the world
public class LandingBlockRenderer {

    private static final double EPSILON = 0.001; //avoid z-fighting with block faces
    private static final float STROKE_WIDTH = 2f;

    private static final GizmoStyle LB_STYLE = GizmoStyle.strokeAndFill(0xC800C0FF, STROKE_WIDTH, 0x6400C0FF);
    private static final GizmoStyle MM_STYLE = GizmoStyle.strokeAndFill(0xC8FF0000, STROKE_WIDTH, 0x64FF0000);
    private static final GizmoStyle LB_COND_STYLE = GizmoStyle.strokeAndFill(0x4B00C0FF, STROKE_WIDTH, 0x1900C0FF);
    private static final GizmoStyle MM_COND_STYLE = GizmoStyle.strokeAndFill(0x4BFF0000, STROKE_WIDTH, 0x19FF0000);

    public static void register() {
        LevelRenderEvents.BEFORE_GIZMOS.register(LandingBlockRenderer::render);
    }

    private static void render(LevelRenderContext context) {
        if (!canHighlightLandingBlocks()) return;

        LandingBlock landingBlock = ParkourTickListener.landingBlock;
        LandingBlock momentumBlock = ParkourTickListener.momentumBlock;

        if (CyvClientConfig.getBoolean("highlightLandingCond", false)) {
            if (landingBlock != null) drawCond(landingBlock, LB_COND_STYLE);
            if (momentumBlock != null) drawCond(momentumBlock, MM_COND_STYLE);
        }

        if (CyvClientConfig.getBoolean("highlightLanding", false)) {
            if (landingBlock != null) drawBounds(landingBlock, LB_STYLE);
            if (momentumBlock != null) drawBounds(momentumBlock, MM_STYLE);
        }
    }

    private static boolean canHighlightLandingBlocks() {
        if (Minecraft.getInstance().isLocalServer()) return true;

        ClientSession session = ParkourProtocolService.get().getSession();
        return session == null || session.hasPermission(CommonPermissions.HIGHLIGHT_LANDING_BLOCKS);
    }

    private static void drawBounds(LandingBlock block, GizmoStyle style) {
        if (block.bb == null) return;
        for (AABB box : block.bb) {
            Gizmos.cuboid(box.inflate(EPSILON), style).setAlwaysOnTop();
        }
    }

    private static void drawCond(LandingBlock block, GizmoStyle style) {
        if (block.bb == null || block.bb.length == 0) return;
        AABB cond = new AABB(
          block.xMinCond, block.smallestY(), block.zMinCond, block.xMaxCond, block.largestY(), block.zMaxCond);
        Gizmos.cuboid(cond.inflate(EPSILON), style).setAlwaysOnTop();
    }
}
