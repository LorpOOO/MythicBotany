package mythicbotany.functionalflora;

import net.minecraft.world.level.Level;
import org.violetmoon.botania.api.internal.WakeHandler;
import mythicbotany.MythicBotany;
import mythicbotany.functionalflora.base.FunctionalFlowerBase;
import mythicbotany.register.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.List;

public class WitherAconite extends FunctionalFlowerBase {

    public static final int DEFAULT_MANA_PER_STAR = 1200000;

    public WitherAconite(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, 0x333333, DEFAULT_MANA_PER_STAR / 500, DEFAULT_MANA_PER_STAR / 2000, true);
    }

    @Override
    protected void tickFlower() {
        if (this.level != null && !this.level.isClientSide && this.mana < this.maxMana) {
            List<ItemEntity> items = this.level.getEntitiesOfClass(ItemEntity.class, new AABB(this.worldPosition));
            if (items.size() == 1) {
                ItemEntity item = items.get(0);
                ItemStack stack = item.getItem();
                if (stack.getCount() == 1) {
                    if (stack.getItem() == Items.NETHER_STAR) {
                        stack = new ItemStack(ModItems.fadedNetherStar);
                    }
                    if (stack.getItem() == ModItems.fadedNetherStar) {
                        int manaTransfer = Math.min(this.maxTransfer * 2, Math.min(this.maxMana - this.mana, stack.getMaxDamage() - stack.getDamageValue()));
                        if (manaTransfer > 0) {
                            stack.setDamageValue(stack.getDamageValue() + manaTransfer);
                            this.mana = Mth.clamp(this.mana + manaTransfer, 0, this.maxMana);
                            this.didWork = true;
                            this.setChanged();
                            if (stack.getDamageValue() >= stack.getMaxDamage()) {
                                item.discard();
                            } else {
                                item.setItem(stack);
                                MythicBotany.getNetwork().setItemMagnetImmune(item);
                            }
                        }
                    }
                }
            }
        }
    }

    @Override
    protected boolean isIdle(Level level, WakeHandler.Conditions conditions) {
        return this.mana >= this.maxMana || conditions.awaitEntity(level, new AABB(this.worldPosition), entity -> entity instanceof ItemEntity);
    }
}
