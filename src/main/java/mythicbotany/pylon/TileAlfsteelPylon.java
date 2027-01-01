package mythicbotany.pylon;

import mythicbotany.base.SleepHandler;
import org.violetmoon.botania.api.internal.WakeHandler;
import mythicbotany.MythicBotany;
import mythicbotany.advancement.ModCriteria;
import mythicbotany.base.BlockEntityMana;
import mythicbotany.network.PylonMessage;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.network.PacketDistributor;
import org.moddingx.libx.base.tile.TickingBlock;

import java.util.List;

public class TileAlfsteelPylon extends BlockEntityMana implements TickingBlock {

    public static final int MAX_MANA = 100000;

    public TileAlfsteelPylon(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, MAX_MANA, true, false);
    }

    @Override
    protected boolean canReceive() {
        return true;
    }

    @Override
    public void tick() {
        if (this.level instanceof ServerLevel serverLevel && !this.sleepHandler.isAsleep()) {
            if (this.mana <= 0) {
                // woken up by receiving mana
                this.sleepHandler.sleep(new WakeHandler.Conditions(), SleepHandler.MAX_SLEEP_TICKS);
                return;
            }
            List<ItemEntity> items = this.getItems();
            if (items.isEmpty()) {
                WakeHandler.Conditions conditions = new WakeHandler.Conditions();
                if (conditions.awaitEntity(serverLevel, new AABB(this.worldPosition.above()), entity -> entity instanceof ItemEntity)) {
                    this.sleepHandler.sleep(conditions, SleepHandler.MAX_SLEEP_TICKS);
                }
                return;
            }
            if (items.size() == 1) {
                ItemEntity item = items.get(0);
                ItemStack stack = item.getItem();
                PylonRepairable repairable = PylonRepairables.getRepairInfo(stack);
                if (repairable != null && stack.getCount() == 1) {
                    int manaCost = repairable.getRepairManaPerTick(stack);
                    if (this.mana >= manaCost) {
                        this.setMana(this.mana - manaCost);
                        stack = repairable.repairOneTick(stack);
                        item.setItem(stack);
                        if (stack.getDamageValue() > 0) {
                            MythicBotany.getNetwork().setItemMagnetImmune(item);
                        } else {
                            if (item.getOwner() instanceof ServerPlayer player) {
                                ModCriteria.alfRepair.trigger(player, stack);
                            }
                            MythicBotany.getNetwork().removeItemMagnetImmune(item);
                        }
                        PacketDistributor.sendToPlayersTrackingChunk(serverLevel, new ChunkPos(this.worldPosition), new PylonMessage(this.worldPosition));
                    }
                }
            }
        }
    }

    private List<ItemEntity> getItems() {
        if (this.level == null) return List.of();
        return this.level.getEntitiesOfClass(ItemEntity.class, new AABB(this.worldPosition.above()));
    }

    @Override
    protected int getManaColor() {
        return 0xEE7C00;
    }
}
