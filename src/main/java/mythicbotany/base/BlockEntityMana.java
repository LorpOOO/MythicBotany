package mythicbotany.base;

import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.moddingx.libx.LibX;
import org.moddingx.libx.base.tile.BlockEntityBase;
import org.violetmoon.botania.api.BotaniaAPIClient;
import org.violetmoon.botania.api.client.capability.WandHUD;
import org.violetmoon.botania.api.block.capabilities.Wandable;
import org.violetmoon.botania.api.mana.ManaReceiver;
import org.violetmoon.botania.api.mana.capability.ManaSparkAttachable;
import org.violetmoon.botania.api.internal.ManaChangeNotifier;
import org.violetmoon.botania.api.internal.WakeHandler;
import org.violetmoon.botania.client.core.helper.RenderHelper;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

@OnlyIn(value = Dist.CLIENT, _interface = WandHUD.class)
public abstract class BlockEntityMana extends BlockEntityBase implements ManaSparkAttachable, ManaReceiver, ManaChangeNotifier, WandHUD, Wandable {

    public final int maxMana;
    private final boolean bursts;
    private final boolean sparks;

    protected int mana;
    protected final SleepHandler sleepHandler = new SleepHandler(this);

    public BlockEntityMana(BlockEntityType<?> type, BlockPos pos, BlockState state, int maxMana, boolean bursts, boolean sparks) {
        super(type, pos, state);
        this.maxMana = maxMana;
        this.bursts = bursts;
        this.sparks = sparks;
    }

    protected abstract boolean canReceive();

    @Override
    public boolean canAttachSpark(ItemStack itemStack) {
        return this.sparks;
    }

    @Override
    public int getAvailableSpaceForMana() {
        return Mth.clamp(this.maxMana - this.mana, 0, this.maxMana);
    }

    @Override
    public boolean areIncomingTransfersDone() {
        return !this.canReceive() || this.mana >= this.maxMana;
    }

    @Override
    public boolean isFull() {
        return this.mana >= this.maxMana;
    }

    @Override
    public void receiveMana(int i) {
        this.setMana(this.mana + i);
    }

    protected void setMana(int mana) {
        this.mana = Mth.clamp(mana, 0, this.maxMana);
        this.sleepHandler.wakeUp();
        this.onManaChange();
        this.setChanged();
        WakeHandler.manaChanged(this.level, this.worldPosition);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        WakeHandler.manaChanged(this.level, this.worldPosition);
    }

    @Override
    public void setRemoved() {
        this.sleepHandler.wakeUp();
        super.setRemoved();
    }

    @Override
    public boolean canReceiveManaFromBursts() {
        return this.bursts;
    }

    @Override
    public int getCurrentMana() {
        return Mth.clamp(this.mana, 0, this.maxMana);
    }

    @Override
    protected void loadAdditional(@Nonnull CompoundTag nbt, @Nonnull HolderLookup.Provider registries) {
        super.loadAdditional(nbt, registries);
        if (nbt.contains("mana", Tag.TAG_INT)) {
            this.mana = Mth.clamp(nbt.getInt("mana"), 0, this.maxMana);
        } else {
            this.mana = 0;
        }
    }

    @Override
    protected void saveAdditional(@Nonnull CompoundTag nbt, @Nonnull HolderLookup.Provider registries) {
        super.saveAdditional(nbt, registries);
        nbt.putInt("mana", Mth.clamp(this.mana, 0, this.maxMana));
    }

    @Nonnull
    @Override
    public CompoundTag getUpdateTag(@Nonnull HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        if (this.level != null && !this.level.isClientSide) {
            tag.putInt("mana", this.mana);
        }
        return tag;
    }

    @Override
    public void handleUpdateTag(@Nonnull CompoundTag tag, @Nonnull HolderLookup.Provider registries) {
        if (this.level != null && this.level.isClientSide) {
            this.mana = Mth.clamp(tag.getInt("mana"), 0, this.maxMana);
        }
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void renderHUD(GuiGraphics graphics, Window window, Font font, float partialTick) {
        String name = I18n.get(this.blockState.getBlock().getDescriptionId());

        int centerX = window.getGuiScaledWidth() / 2;
        int centerY = window.getGuiScaledHeight() / 2;

        int width = Math.max(102, font.width(name)) + 4;

        RenderHelper.renderHUDBox(graphics, centerX - width / 2, centerY + 8, centerX + width / 2, centerY + 30);
        BotaniaAPIClient.instance().drawSimpleManaHUD(graphics, window, font, this.getManaColor(), this.getCurrentMana(), this.maxMana, name);
    }

    @Override
    public boolean onUsedByWand(@Nullable Player player, ItemStack itemStack, Direction direction) {
        if (this.level != null && this.level.isClientSide) {
            LibX.getNetwork().requestBE(this.level, this.worldPosition);
        }
        return true;
    }

    protected void onManaChange() {
    }

    protected int getManaColor() {
        return 0x0000FF;
    }

    @Override
    public Level getManaReceiverLevel() {
        return this.getLevel();
    }

    @Override
    public BlockPos getManaReceiverPos() {
        return this.getBlockPos();
    }
}
