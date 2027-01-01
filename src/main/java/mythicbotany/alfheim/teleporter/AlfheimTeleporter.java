package mythicbotany.alfheim.teleporter;

import mythicbotany.alfheim.Alfheim;
import mythicbotany.alfheim.worldgen.AlfheimWorldGen;
import mythicbotany.register.ModBlocks;
import mythicbotany.util.HorizontalPos;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.violetmoon.botania.common.block.BotaniaBlocks;

import javax.annotation.Nullable;

public class AlfheimTeleporter {

    public static boolean teleportToAlfheim(ServerPlayer player, BlockPos sourcePos) {
        ServerLevel target = player.server.getLevel(Alfheim.DIMENSION);
        if (target != null) {
            BlockPos pos = findBlock(target, new HorizontalPos(sourcePos), ModBlocks.returnPortal);
            if (pos == null) {
                BlockPos free = AlfheimWorldGen.highestFreeBlock(target, new HorizontalPos(sourcePos));
                int safeY = Math.max(target.getMinBuildHeight() + 1, Math.min(target.getMaxBuildHeight() - 3, free.getY() - 1));
                pos = new BlockPos(sourcePos.getX(), safeY, sourcePos.getZ());
                // Ensure solid floor directly beneath the portal so players don't drop into water or void
                if (!target.getBlockState(pos.below()).isFaceSturdy(target, pos.below(), Direction.UP)) {
                    target.setBlock(pos.below(), BotaniaBlocks.LIVINGROCK.defaultBlockState(), 3);
                }
                target.setBlock(pos.north(), BotaniaBlocks.GLIMMERING_LIVINGWOOD.defaultBlockState(), 3);
                target.setBlock(pos.south(), BotaniaBlocks.GLIMMERING_LIVINGWOOD.defaultBlockState(), 3);
                target.setBlock(pos.east(), BotaniaBlocks.GLIMMERING_LIVINGWOOD.defaultBlockState(), 3);
                target.setBlock(pos.west(), BotaniaBlocks.GLIMMERING_LIVINGWOOD.defaultBlockState(), 3);
                target.setBlock(pos.offset(-1, 0, -1), BotaniaBlocks.LIVINGWOOD.defaultBlockState(), 3);
                target.setBlock(pos.offset(-1, 0, 1), BotaniaBlocks.LIVINGWOOD.defaultBlockState(), 3);
                target.setBlock(pos.offset(1, 0, -1), BotaniaBlocks.LIVINGWOOD.defaultBlockState(), 3);
                target.setBlock(pos.offset(1, 0, 1), BotaniaBlocks.LIVINGWOOD.defaultBlockState(), 3);
                target.setBlock(pos, ModBlocks.returnPortal.defaultBlockState(), 3);
            }
            clearHeadroom(target, pos);
            player.teleportTo(target, pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5, player.getYRot(), player.getXRot());
            if (player.level() == target) {
                player.setPortalCooldown();
                return true;
            }
            return false;
        } else {
            player.portalCooldown = 200;
            return false;
        }
    }

    public static void teleportToOverworld(ServerPlayer player, BlockPos sourcePos) {
        ServerLevel target = player.server.overworld();
        BlockPos pos = findBlock(target, new HorizontalPos(sourcePos), BotaniaBlocks.ELVEN_GATEWAY_CORE);
        if (pos != null) {
            pos = pos.above();
        } else {
            BlockPos free = AlfheimWorldGen.highestFreeBlock(target, new HorizontalPos(sourcePos));
            int safeY = Math.max(target.getMinBuildHeight() + 1, Math.min(target.getMaxBuildHeight() - 2, free.getY()));
            pos = new BlockPos(sourcePos.getX(), safeY, sourcePos.getZ());
            if (!target.getBlockState(pos.below()).isFaceSturdy(target, pos.below(), Direction.UP)) {
                target.setBlock(pos.below(), BotaniaBlocks.LIVINGROCK.defaultBlockState(), 3);
            }
        }
        clearHeadroom(target, pos);
        player.teleportTo(target, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, player.getYRot(), player.getXRot());
        if (player.level() == target) {
            player.setPortalCooldown();
        }
    }

    private static void clearHeadroom(ServerLevel level, BlockPos feetPos) {
        BlockPos headPos = feetPos.above();
        if (!level.getBlockState(headPos).getCollisionShape(level, headPos).isEmpty()) {
            level.setBlock(headPos, Blocks.AIR.defaultBlockState(), 3);
        }
        BlockPos aboveHead = headPos.above();
        if (!level.getBlockState(aboveHead).getCollisionShape(level, aboveHead).isEmpty()) {
            level.setBlock(aboveHead, Blocks.AIR.defaultBlockState(), 3);
        }
    }

    @Nullable
    private static BlockPos findBlock(ServerLevel level, HorizontalPos sourcePos, Block block) {
        BlockPos.MutableBlockPos mpos = new BlockPos.MutableBlockPos(sourcePos.x(), level.getMaxBuildHeight(), sourcePos.z());
        while (mpos.getY() > level.getMinBuildHeight()) {
            mpos.move(Direction.DOWN);
            if (level.getBlockState(mpos).getBlock() == block) {
                return mpos.immutable();
            }
        }
        return null;
    }
}
