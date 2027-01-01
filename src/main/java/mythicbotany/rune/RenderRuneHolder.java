package mythicbotany.rune;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import mythicbotany.register.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import org.joml.Quaternionf;
import org.moddingx.libx.render.ClientTickHandler;

import javax.annotation.Nonnull;

public class RenderRuneHolder implements BlockEntityRenderer<TileRuneHolder> {

    @Override
    public final void render(@Nonnull TileRuneHolder blockEntity, float partialTicks, @Nonnull PoseStack matrixStack, @Nonnull MultiBufferSource buffer, int combinedLight, int combinedOverlay) {
        ItemStack stack = blockEntity.getInventory().getStackInSlot(0);
        if (stack.isEmpty()) return;

        BlockPos current = blockEntity.getBlockPos();
        matrixStack.pushPose();
        matrixStack.translate(0.5, 0.25, 0.5);
        BlockPos target = blockEntity.getTarget();
        if (target != null && blockEntity.getFloatProgress() > 0 && !current.equals(target)) {
            double floatProgress = blockEntity.getFloatProgress();
            int dx = target.getX() - current.getX();
            int dz = target.getZ() - current.getZ();
            matrixStack.translate(dx * floatProgress, Math.sin(floatProgress * Math.PI), dz * floatProgress);
            float len = (float) Math.sqrt(dx * dx + dz * dz);
            if (len > 0) {
                matrixStack.mulPose(new Quaternionf().rotationAxis((float) (floatProgress * Math.PI), -dz / len, 0, dx / len));
            }
        }
        double rot = (BuiltInRegistries.ITEM.getId(stack.getItem()) % 2 == 0 ? 0.04 : -0.04) * (ClientTickHandler.ticksInGame() + partialTicks + (7 * current.getX() + 31 * current.getZ() + (current.getZ() == 0 ? 87 : Math.floorMod(current.getX(), current.getZ()))));
        matrixStack.mulPose(Axis.YP.rotationDegrees(31 * current.getX() + 7 * current.getZ()));
        matrixStack.mulPose(Axis.XP.rotationDegrees((float) (10 * Math.sin(rot))));
        matrixStack.mulPose(Axis.ZP.rotationDegrees((float) (10 * Math.cos(rot))));
        matrixStack.mulPose(Axis.XP.rotationDegrees(90));
        float scale = stack.getItem() == ModItems.fimbultyrTablet ? 0.9f : 0.7f;
        matrixStack.scale(scale, scale, scale);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, combinedLight, OverlayTexture.NO_OVERLAY, matrixStack, buffer, blockEntity.getLevel(), 0);
        matrixStack.popPose();
    }

    @Nonnull
    @Override
    public AABB getRenderBoundingBox(@Nonnull TileRuneHolder blockEntity) {
        AABB aabb = new AABB(blockEntity.getBlockPos());
        BlockPos target = blockEntity.getTarget();
        if (target != null) {
            return aabb.expandTowards(target.getX() - blockEntity.getBlockPos().getX(), 0, target.getZ() - blockEntity.getBlockPos().getZ()).inflate(1);
        }
        return aabb;
    }
}
