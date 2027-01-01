package mythicbotany.alfheim.teleporter;

import mythicbotany.MythicBotany;
import mythicbotany.alfheim.Alfheim;
import mythicbotany.config.MythicConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.*;

public class AlfheimPortalHandler {

    public static int clientInPortalTime;

    private static final Set<UUID> inPortal = new HashSet<>();
    private static final Set<UUID> portalBlocked = new HashSet<>();
    private static final Map<UUID, Integer> timesInPortal = new HashMap<>();

    public static void serverStarted(ServerStartedEvent event) {
        clearAll();
    }

    public static void serverStopped(ServerStoppedEvent event) {
        clearAll();
    }

    public static void playerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        clearPlayer(event.getEntity().getUUID());
    }

    public static void playerClone(PlayerEvent.Clone event) {
        clearPlayer(event.getOriginal().getUUID());
    }

    private static void clearAll() {
        inPortal.clear();
        portalBlocked.clear();
        timesInPortal.clear();
    }

    private static void clearPlayer(UUID id) {
        inPortal.remove(id);
        portalBlocked.remove(id);
        timesInPortal.remove(id);
    }

    public static void endTick(ServerTickEvent.Post event) {
        PlayerList playerList = event.getServer().getPlayerList();

        Iterator<UUID> itr = timesInPortal.keySet().iterator();
        while (itr.hasNext()) {
            UUID id = itr.next();
            if (!inPortal.contains(id)) {
                ServerPlayer player = playerList.getPlayer(id);
                if (player != null && !player.isRemoved() && !player.hasDisconnected()) {
                    MythicBotany.getNetwork().updatePortalTime(player, 0);
                }
                itr.remove();
            }
        }

        itr = portalBlocked.iterator();
        while (itr.hasNext()) {
            UUID id = itr.next();
            ServerPlayer player = playerList.getPlayer(id);
            if (player == null || player.isRemoved() || player.hasDisconnected()) {
                itr.remove();
            } else if (canRemovePortalBlocked(player)) {
                MythicBotany.getNetwork().updatePortalTime(player, 0);
                itr.remove();
            }
        }

        inPortal.clear();
    }

    private static boolean canRemovePortalBlocked(ServerPlayer player) {
        if (player.isOnPortalCooldown()) return false;
        if (inPortal.contains(player.getUUID())) return false;
        BlockPos pos = player.blockPosition();
        return player.level().isOutsideBuildHeight(pos) || player.level().isLoaded(pos);
    }

    public static boolean setInPortal(Level level, Player playerEntity) {
        if (!level.isClientSide && (MythicConfig.enableAlfheim || Objects.equals(level.dimension(), Alfheim.DIMENSION)) && playerEntity instanceof ServerPlayer player) {
            UUID id = player.getUUID();
            inPortal.add(id);
            if (!portalBlocked.contains(id) && !playerEntity.isOnPortalCooldown()) {
                int timeInPortal = timesInPortal.getOrDefault(id, 0) + 1;
                if (timeInPortal >= 120) {
                    timesInPortal.remove(id);
                    portalBlocked.add(id);
                    MythicBotany.getNetwork().updatePortalTime(player, 0);
                    return true;
                } else {
                    timesInPortal.put(id, timeInPortal);
                    MythicBotany.getNetwork().updatePortalTime(player, timeInPortal);
                }
            }
        }
        return false;
    }

    public static boolean shouldCheck(Level level) {
        if (!MythicConfig.enableAlfheim && !Objects.equals(level.dimension(), Alfheim.DIMENSION)) {
            return false;
        } else if (level instanceof ServerLevel serverLevel) {
            return !timesInPortal.isEmpty() || !portalBlocked.isEmpty() || serverLevel.getServer().getTickCount() % 4 == 3;
        } else {
            return false;
        }
    }
}
