package mythicbotany.alfheim.teleporter;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import org.moddingx.libx.render.RenderHelper;

public final class AlfheimPortalClientHandler {

    private static final ResourceLocation PORTAL_SWIRL = ResourceLocation.fromNamespaceAndPath("botania", "block/alfheim_portal_swirl");

    private AlfheimPortalClientHandler() {
    }

    public static void clientLoggedOut(ClientPlayerNetworkEvent.LoggingOut event) {
        AlfheimPortalHandler.clientInPortalTime = 0;
    }

    public static void renderGameOverlay(RenderGuiEvent.Post event) {
        if (AlfheimPortalHandler.clientInPortalTime > 0 && !(Minecraft.getInstance().screen instanceof PauseScreen)) {
            GuiGraphics graphics = event.getGuiGraphics();
            graphics.pose().pushPose();
            int w = Minecraft.getInstance().getWindow().getGuiScaledWidth();
            int h = Minecraft.getInstance().getWindow().getGuiScaledHeight();
            float scale = Math.max(w, h) / 48f;
            graphics.pose().translate(w < h ? (h - w) / -2f : 0, w > h ? (w - h) / -2f : 0, 0);
            graphics.pose().scale(scale, scale, scale);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
            RenderSystem.setShaderColor(1, 1, 1, Mth.clamp((AlfheimPortalHandler.clientInPortalTime + partialTick) / 120f, 0.05f, 0.8f));
            TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(PORTAL_SWIRL);
            RenderSystem.setShaderTexture(0, sprite.atlasLocation());
            graphics.blit(0, 0, 0, 48, 48, sprite);
            RenderHelper.resetColor();
            RenderSystem.disableBlend();
            graphics.pose().popPose();
        }
    }
}
