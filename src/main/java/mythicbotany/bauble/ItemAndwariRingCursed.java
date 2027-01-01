package mythicbotany.bauble;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.violetmoon.botania.api.mana.ManaItemHandler;
import org.violetmoon.botania.common.item.equipment.bauble.BaubleItem;

public class ItemAndwariRingCursed extends BaubleItem {
    
    public ItemAndwariRingCursed(Properties properties) {
        super(properties);
    }

    @Override
    public void onWornTick(ItemStack stack, LivingEntity entity) {
        super.onWornTick(stack, entity);
        if (!entity.level().isClientSide) {
            if (entity instanceof Player player) {
                ManaItemHandler.instance().requestMana(stack, player, 500, true);
            }
            if (entity.tickCount % 20 == 0) {
                entity.addEffect(new MobEffectInstance(MobEffects.POISON, 30, 0));
            }
        }
    }
}
