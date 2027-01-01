package mythicbotany.mixin.client;

import mythicbotany.core.NoHudBackground;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.violetmoon.botania.client.core.helper.RenderHelper;

@Mixin(value = RenderHelper.class, remap = false)
public class RenderHelperMixin {

    @Inject(method = "renderHUDBox", at = @At("HEAD"), cancellable = true)
    private static void mythicbotany$checkHudBackground(GuiGraphics gui, int x, int y, int x2, int y2, CallbackInfo ci) {
        if (!NoHudBackground.shouldRenderHudBackground()) {
            ci.cancel();
        }
    }
}
