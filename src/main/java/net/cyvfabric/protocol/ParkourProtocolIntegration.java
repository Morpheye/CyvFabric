package net.cyvfabric.protocol;

import net.cyvfabric.CyvFabric;
import net.cyvfabric.config.CyvClientConfig;
import net.cyvfabric.event.events.ParkourTickListener;
import net.cyvfabric.util.parkour.LandingBlock;
import net.cyvfabric.util.parkour.LandingMode;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.NonNull;
import org.mcpk.protocol.client.common.ClientSession;
import org.mcpk.protocol.client.common.ClientSessionListener;
import org.mcpk.protocol.client.fabric.ParkourProtocolService;
import org.mcpk.protocol.core.model.BoundingBox;
import org.mcpk.protocol.core.model.LandingBlockMode;
import org.mcpk.protocol.core.packet.clientbound.AddLandingBlockPacket;
import org.mcpk.protocol.core.packet.clientbound.RemoveLandingBlockPacket;

import java.util.LinkedHashMap;
import java.util.UUID;

public final class ParkourProtocolIntegration {

    /// Server landing blocks by their protocol id, oldest first. Only accessed on the client thread.
    private static final LinkedHashMap<UUID, LandingBlock> serverLandingBlocks = new LinkedHashMap<>();

    private ParkourProtocolIntegration() {
    }

    public static void register() {
        ParkourProtocolService service = ParkourProtocolService.get();
        // Handlers run on the network thread; landing blocks are used on the client thread.
        service.registerHandler(AddLandingBlockPacket.class,
                packet -> Minecraft.getInstance().execute(() -> addLandingBlock(packet)));
        service.registerHandler(RemoveLandingBlockPacket.class,
                packet -> Minecraft.getInstance().execute(() -> removeLandingBlock(packet.getId())));

        service.registerSessionListener(new ClientSessionListener() {
            @Override
            public void onSessionEnd(@NonNull ClientSession session) {
                Minecraft.getInstance().execute(ParkourProtocolIntegration::clear);
            }
        });
    }

    private static boolean isEnabled() {
        return CyvClientConfig.getBoolean("serverLandingBlocks", true);
    }

    private static void addLandingBlock(AddLandingBlockPacket packet) {
        if (!isEnabled()) return;

        LandingBlock landingBlock = new LandingBlock(
          toAABB(packet.getBoundingBox()), toLandingMode(packet.getMode()));

        // Re-adding an id replaces the old block and moves it to the end, so it counts as the newest.
        serverLandingBlocks.putLast(packet.getId(), landingBlock);
        ParkourTickListener.landingBlock = landingBlock;
        CyvFabric.sendChatMessage("Server set new landing block.");
    }

    private static void removeLandingBlock(UUID id) {
        LandingBlock removed = serverLandingBlocks.remove(id);
        if (removed == null) return;

        CyvFabric.sendChatMessage("Server removed landing block.");
        if (ParkourTickListener.landingBlock != removed) return;

      ParkourTickListener.landingBlock = serverLandingBlocks.lastEntry() != null
        ? serverLandingBlocks.lastEntry().getValue()
        : null;
    }

    public static void clear() {
        if (serverLandingBlocks.containsValue(ParkourTickListener.landingBlock)) {
            ParkourTickListener.landingBlock = null;
        }
        serverLandingBlocks.clear();
    }

    private static AABB toAABB(BoundingBox box) {
        return new AABB(
          box.getMin().getX(), box.getMin().getY(), box.getMin().getZ(),
          box.getMax().getX(), box.getMax().getY(), box.getMax().getZ());
    }

    private static LandingMode toLandingMode(LandingBlockMode mode) {
        return switch (mode) {
            case LAND -> LandingMode.landing;
            case HIT -> LandingMode.hit;
            case Z_NEO -> LandingMode.z_neo;
            case ENTER -> LandingMode.enter;
        };
    }
}
