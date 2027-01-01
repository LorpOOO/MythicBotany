package mythicbotany.mixin.client;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import mythicbotany.core.FancySkyChecker;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.violetmoon.botania.client.render.world.SkyblockSkyRenderer;

import javax.annotation.Nullable;

@Mixin(LevelRenderer.class)
public class AlfheimSkyMixin {

    @Shadow
    @Nullable
    private VertexBuffer starBuffer;

    @Inject(
            method = "renderSky",
            slice = @Slice(
                    from = @At(
                            ordinal = 0,
                            value = "INVOKE",
                            target = "Lnet/minecraft/client/multiplayer/ClientLevel;getRainLevel(F)F"
                    )
            ),
            at = @At(
                    shift = At.Shift.AFTER,
                    ordinal = 0,
                    value = "INVOKE",
                    target = "Lcom/mojang/blaze3d/vertex/PoseStack;mulPose(Lorg/joml/Quaternionf;)V"
            ),
            require = 0
    )
    private void mythicbotany$renderAlfheimExtras(Matrix4f frustumMatrix, Matrix4f projectionMatrix, float partialTick, Camera camera, boolean isFoggy, Runnable skyFogSetup, CallbackInfo ci, @Local PoseStack poseStack) {
        if (FancySkyChecker.isFancySky() && Minecraft.getInstance().level != null) {
            SkyblockSkyRenderer.renderExtra(poseStack, Minecraft.getInstance().level, partialTick, 0);
        }
    }

    @Inject(
            method = "renderSky",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/multiplayer/ClientLevel;getStarBrightness(F)F"
            ),
            require = 0
    )
    private void mythicbotany$renderAlfheimStars(Matrix4f frustumMatrix, Matrix4f projectionMatrix, float partialTick, Camera camera, boolean isFoggy, Runnable skyFogSetup, CallbackInfo ci, @Local PoseStack poseStack) {
        if (FancySkyChecker.isFancySky() && this.starBuffer != null) {
            SkyblockSkyRenderer.renderStars(this.starBuffer, poseStack, projectionMatrix, partialTick, skyFogSetup);
        }
    }
}
