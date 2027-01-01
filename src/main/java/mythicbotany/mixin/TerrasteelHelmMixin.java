package mythicbotany.mixin;

import mythicbotany.core.TerraArmorChecker;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.violetmoon.botania.common.item.equipment.armor.TerrasteelHelmItem;

@Mixin(value = TerrasteelHelmItem.class, remap = false)
public class TerrasteelHelmMixin {

    @Inject(method = "hasTerraArmorSet", at = @At("HEAD"), cancellable = true)
    private static void mythicbotany$checkAlfsteelSet(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (TerraArmorChecker.hasTerraHelmet(player)) {
            cir.setReturnValue(true);
        }
    }
}
