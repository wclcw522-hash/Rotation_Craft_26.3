package com.mcmodworkspace.rotationcraft;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.world.chunk.RegisterTicketControllersEvent;
import net.neoforged.neoforge.common.world.chunk.TicketController;
import net.neoforged.neoforge.common.world.chunk.TicketHelper;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 空气动力球 / 回归体系的区块票据管理（1.2.3.80 重构）。
 * 使用 NeoForge TicketController（实体票据），与服主 /forceload 完全隔离；
 * 存档重开时清除本控制器遗留的全部实体票据，防断电残留孤儿票据。
 */
@EventBusSubscriber(modid = RotationCraft.MOD_ID)
public final class BallChunkTicketManager {

    private BallChunkTicketManager() {
    }

    public static final TicketController CONTROLLER = new TicketController(
            Identifier.fromNamespaceAndPath(RotationCraft.MOD_ID, "ball_return"),
            BallChunkTicketManager::validateTickets);

    /** 存档重开校验：清掉本控制器遗留的全部实体票据（活跃球 tick 时会重新申请） */
    private static void validateTickets(ServerLevel level, TicketHelper helper) {
        for (UUID uuid : new ArrayList<>(helper.getEntityTickets().keySet())) {
            helper.removeAllTickets(uuid);
        }
        STATES.remove(level.dimension());
    }

    public static void onRegisterTicketControllers(RegisterTicketControllersEvent event) {
        event.register(CONTROLLER);
    }

    // ============================================================
    //  纯逻辑配额状态机（可单测）
    // ============================================================

    public record Ticket(UUID ownerUuid, int chunkX, int chunkZ) {
    }

    public static final class QuotaState {
        private final Map<UUID, Ticket> tickets = new LinkedHashMap<>();

        public Ticket get(UUID ballUuid) {
            return tickets.get(ballUuid);
        }

        public int size() {
            return tickets.size();
        }

        public boolean isEmpty() {
            return tickets.isEmpty();
        }

        public List<UUID> ballIds() {
            return new ArrayList<>(tickets.keySet());
        }

        public Ticket put(UUID ballUuid, Ticket ticket) {
            return tickets.put(ballUuid, ticket);
        }

        public Ticket remove(UUID ballUuid) {
            return tickets.remove(ballUuid);
        }

        public void clear() {
            tickets.clear();
        }

        /** 配额判断：单维度总数 + 单玩家（owner 非空时）同时持有数 */
        public boolean canClaim(UUID ballUuid, UUID ownerUuid, int perPlayer, int perLevel) {
            int levelCount = tickets.size();
            Ticket old = tickets.get(ballUuid);
            if (old != null) {
                levelCount--;   // 自己旧票据不算进占用
            }
            if (levelCount >= perLevel) {
                return false;
            }
            if (ownerUuid != null) {
                int own = 0;
                for (Map.Entry<UUID, Ticket> e : tickets.entrySet()) {
                    if (e.getKey().equals(ballUuid)) {
                        continue;
                    }
                    Ticket t = e.getValue();
                    if (t != null && ownerUuid.equals(t.ownerUuid())) {
                        own++;
                    }
                }
                if (own >= perPlayer) {
                    return false;
                }
            }
            return true;
        }
    }

    private static final Map<ResourceKey<Level>, QuotaState> STATES = new ConcurrentHashMap<>();
    private static int sweepTicker = 0;

    public static void clearAllForTest() {
        STATES.clear();
        sweepTicker = 0;
    }

    public static QuotaState stateFor(ResourceKey<Level> dimension) {
        return STATES.computeIfAbsent(dimension, k -> new QuotaState());
    }

    // ============================================================
    //  运行期票据登记
    // ============================================================

    public static void updateTicket(ServerLevel level, UUID ballUuid, UUID ownerUuid, ChunkPos newChunk) {
        if (level == null || ballUuid == null || newChunk == null) {
            return;
        }
        QuotaState state = STATES.computeIfAbsent(level.dimension(), k -> new QuotaState());
        synchronized (state) {
            if (!Config.allowBallChunkLoading()) {
                Ticket old = state.remove(ballUuid);
                if (old != null) {
                    CONTROLLER.forceChunk(level, ballUuid, old.chunkX(), old.chunkZ(), false, true);
                }
                return;
            }
            Ticket old = state.get(ballUuid);
            if (old != null && old.chunkX() == newChunk.x() && old.chunkZ() == newChunk.z()) {
                if (old.ownerUuid() == null ? ownerUuid == null : old.ownerUuid().equals(ownerUuid)) {
                    return;
                }
            }
            if (old != null) {
                CONTROLLER.forceChunk(level, ballUuid, old.chunkX(), old.chunkZ(), false, true);
                state.remove(ballUuid);
            }
            if (!state.canClaim(ballUuid, ownerUuid,
                    Config.maxForcedChunksPerPlayer(), Config.maxForcedChunksPerLevel())) {
                return;
            }
            if (CONTROLLER.forceChunk(level, ballUuid, newChunk.x(), newChunk.z(), true, true)) {
                state.put(ballUuid, new Ticket(ownerUuid, newChunk.x(), newChunk.z()));
            }
        }
    }

    public static void releaseTicket(ServerLevel level, UUID ballUuid) {
        if (level == null || ballUuid == null) {
            return;
        }
        QuotaState state = STATES.get(level.dimension());
        if (state == null) {
            return;
        }
        synchronized (state) {
            Ticket old = state.remove(ballUuid);
            if (old != null) {
                CONTROLLER.forceChunk(level, ballUuid, old.chunkX(), old.chunkZ(), false, true);
            }
        }
    }

    /** 停服 / 测试用：释放单维度全部票据 */
    public static void releaseAll(ServerLevel level) {
        if (level == null) {
            return;
        }
        QuotaState state = STATES.get(level.dimension());
        if (state == null) {
            return;
        }
        releaseAllTickets(level, state);
    }

    private static void releaseAllTickets(ServerLevel level, QuotaState state) {
        List<UUID> ids = new ArrayList<>();
        List<Ticket> tickets = new ArrayList<>();
        synchronized (state) {
            for (UUID id : state.ballIds()) {
                ids.add(id);
            }
            for (UUID id : ids) {
                Ticket t = state.get(id);
                if (t != null) {
                    tickets.add(t);
                }
            }
        }
        for (int i = 0; i < ids.size(); i++) {
            Ticket t = tickets.get(i);
            if (level != null && t != null) {
                CONTROLLER.forceChunk(level, ids.get(i), t.chunkX(), t.chunkZ(), false, true);
            }
        }
        synchronized (state) {
            state.clear();
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (++sweepTicker < 100) {
            return;
        }
        sweepTicker = 0;
        MinecraftServer server = event.getServer();
        for (Map.Entry<ResourceKey<Level>, QuotaState> dim : STATES.entrySet()) {
            QuotaState state = dim.getValue();
            ServerLevel level = server.getLevel(dim.getKey());
            if (level == null) {
                continue;
            }
            List<UUID> stale = new ArrayList<>();
            synchronized (state) {
                for (UUID id : state.ballIds()) {
                    Entity e = level.getEntity(id);
                    if (e == null || e.isRemoved()) {
                        stale.add(id);
                    }
                }
            }
            for (UUID id : stale) {
                releaseTicket(level, id);
            }
        }
        STATES.entrySet().removeIf(en -> en.getValue().isEmpty());
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        MinecraftServer server = event.getServer();
        for (Map.Entry<ResourceKey<Level>, QuotaState> dim : STATES.entrySet()) {
            ServerLevel level = server.getLevel(dim.getKey());
            releaseAllTickets(level, dim.getValue());
        }
        STATES.clear();
        sweepTicker = 0;
    }
}
