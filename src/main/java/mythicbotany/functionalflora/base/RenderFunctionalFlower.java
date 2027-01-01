package mythicbotany.functionalflora.base;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.violetmoon.botania.client.render.blockentity.FloatingFlowerBlockEntityRenderer;
import org.violetmoon.botania.client.render.blockentity.SpecialFlowerBlockEntityRenderer;
import org.violetmoon.botania.common.helper.PlayerHelper;
import org.violetmoon.botania.common.item.WandOfTheForestItem;
import org.violetmoon.botania.common.item.equipment.bauble.ManaseerMonocleItem;
import org.violetmoon.botania.common.item.BotaniaItems;
import org.violetmoon.botania.xplat.BotaniaConfig;

import javax.annotation.Nonnull;
import java.util.Optional;

public class RenderFunctionalFlower<T extends FunctionalFlowerBase> implements BlockEntityRenderer<T> {

    @Override
    public void render(@Nonnull T blockEntity, float partialTicks, @Nonnull PoseStack poseStack, @Nonnull MultiBufferSource buffer, int light, int overlay) {
        if (blockEntity.isFloating() && !BotaniaConfig.client().staticFloaters()) {
            FloatingFlowerBlockEntityRenderer.renderFloatingIsland(blockEntity, partialTicks, poseStack, buffer, overlay);
        }
        if (Minecraft.getInstance().cameraEntity instanceof LivingEntity view) {
            if (ManaseerMonocleItem.hasMonocle(view)) {
                HitResult ray = Minecraft.getInstance().hitResult;
                if (ray != null && ray.getType() == HitResult.Type.BLOCK) {
                    BlockPos pos = ((BlockHitResult) ray).getBlockPos();
                    boolean bindingAttempt = SpecialFlowerBlockEntityRenderer.hasBindingAttempt(view, blockEntity.getBlockPos());
                    if (blockEntity.getBlockPos().equals(pos) || bindingAttempt) {
                        poseStack.pushPose();
                        if (bindingAttempt) {
                            poseStack.translate(0, 0.005, 0);
                        }
                        SpecialFlowerBlockEntityRenderer.renderRadius(blockEntity, partialTicks, poseStack, buffer, blockEntity.getRadius());
                        poseStack.translate(0, 0.002, 0);
                        SpecialFlowerBlockEntityRenderer.renderRadius(blockEntity, partialTicks, poseStack, buffer, blockEntity.getSecondaryRadius());
                        poseStack.popPose();
                    }
                }
            }
        }
    }

    @Nonnull
    @Override
    public AABB getRenderBoundingBox(@Nonnull T blockEntity) {
        AABB base = new AABB(blockEntity.getBlockPos());
        if (Minecraft.getInstance().cameraEntity instanceof LivingEntity view && ManaseerMonocleItem.hasMonocle(view)) {
            return base.inflate(6.0);
        }
        return base;
    }
}
