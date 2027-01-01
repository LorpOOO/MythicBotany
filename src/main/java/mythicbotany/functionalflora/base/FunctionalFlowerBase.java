package mythicbotany.functionalflora.base;

import net.minecraft.world.level.Level;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.moddingx.libx.LibX;
import org.moddingx.libx.base.tile.BlockEntityBase;
import org.moddingx.libx.base.tile.TickingBlock;
import org.violetmoon.botania.api.BotaniaAPI;
import org.violetmoon.botania.api.BotaniaAPIClient;
import org.violetmoon.botania.api.block.capabilities.WandBindable;
import org.violetmoon.botania.api.block.entity.Bound;
import org.violetmoon.botania.api.internal.ManaChangeNotifier;
import org.violetmoon.botania.api.internal.WakeHandler;
import org.violetmoon.botania.common.helper.BlockEntityHelper;
import mythicbotany.base.SleepHandler;
import org.violetmoon.botania.api.client.capability.WandHUD;
import org.violetmoon.botania.api.block.capabilities.Wandable;
import org.violetmoon.botania.api.block.entity.RadiusDescriptor;
import org.violetmoon.botania.api.mana.ManaCollector;
import org.violetmoon.botania.api.mana.ManaPool;
import org.violetmoon.botania.client.core.helper.RenderHelper;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

@OnlyIn(value = Dist.CLIENT, _interface = WandHUD.class)
public abstract class FunctionalFlowerBase extends BlockEntityBase implements TickingBlock, WandBindable, Bound, Wandable, WandHUD {

    public static final ResourceLocation POOL_ID = ResourceLocation.fromNamespaceAndPath("botania", "mana_pool");
    public static final ResourceLocation SPREADER_ID = ResourceLocation.fromNamespaceAndPath("botania", "mana_spreader");

    public static final int DEFAULT_MAX_MANA = 300;
    public static final int DEFAULT_MAX_TRANSFER = 30;

    public final int maxMana;
    public final int maxTransfer;
    public final int color;
    public final boolean isGenerating;

    @Nullable
    private BlockPos pool = null;
    @Nullable
    private ManaPool poolTile = null;
    @Nullable
    private ManaCollector spreaderTile = null;
    protected int mana = 0;
    private boolean floating = false;

    // How long to wait before searching for something to bind to again
    private static final int BIND_RETRY_TICKS = 40;
    private static final int BINDING_RANGE = 10;
    private transient int bindCooldown = 0;
    private final SleepHandler sleepHandler = new SleepHandler(this);
    protected transient int redstoneIn = 0;
    protected transient boolean didWork;

    public FunctionalFlowerBase(BlockEntityType<?> type, BlockPos pos, BlockState state, int color, boolean isGenerating) {
        super(type, pos, state);
        this.color = color;
        this.maxMana = DEFAULT_MAX_MANA;
        this.maxTransfer = isGenerating ? DEFAULT_MAX_TRANSFER : Integer.MAX_VALUE;
        this.isGenerating = isGenerating;
    }

    public FunctionalFlowerBase(BlockEntityType<?> type, BlockPos pos, BlockState state, int color, int maxMana, int maxTransfer, boolean isGenerating) {
        super(type, pos, state);
        this.color = color;
        this.maxMana = maxMana;
        this.maxTransfer = maxTransfer;
        this.isGenerating = isGenerating;
    }

    @Override
    public final void tick() {
        boolean prevFloating = this.floating;
        this.floating = this.getBlockState().getBlock() instanceof BlockFloatingFunctionalFlower<?>;
        if (prevFloating != this.floating)
            this.setChanged();

        if (this.level == null) return;
        if (!this.level.isClientSide) {
            if (this.sleepHandler.isAsleep()) return;
            this.linkPool();
            if (this.isGenerating) {
                if (this.spreaderTile != null && this.mana > 0) {
                    int manaTransfer = Math.min(this.maxTransfer, Math.min(this.mana, this.spreaderTile.getMaxMana() - this.spreaderTile.getCurrentMana()));
                    if (manaTransfer > 0) {
                        this.spreaderTile.receiveMana(manaTransfer);
                        this.mana = Mth.clamp(this.mana - manaTransfer, 0, this.maxMana);
                        this.setChanged();
                        this.setPoolChanged();
                    }
                }
            } else {
                if (this.poolTile != null && this.mana < this.maxMana) {
                    int manaTransfer = Math.min(this.maxTransfer, Math.min(this.maxMana - this.mana, this.poolTile.getCurrentMana()));
                    if (manaTransfer > 0) {
                        this.poolTile.receiveMana(-manaTransfer);
                        this.mana = Mth.clamp(this.mana + manaTransfer, 0, this.maxMana);
                        this.setChanged();
                        this.setPoolChanged();
                    }
                }
            }
        }

        double particleChance = 1.0D - this.mana / (double) this.maxMana / 3.5;

        this.didWork = false;
        this.tickFlower();

        if (!this.level.isClientSide) {
            this.trySleep(this.level);
        }

        if (this.level.isClientSide) {
            if (this.didWork) particleChance = 1.0D - (3.0D * (1.0D - particleChance));
            float red = (float) (this.color >> 16 & 0xFF) / 255.0f;
            float green = (float) (this.color >> 8 & 0xFF) / 255.0f;
            float blue = (float) (this.color & 255) / 255.0f;
            if (Math.random() > particleChance) {
                BotaniaAPI.instance().sparkleFX(this.getLevel(), (double) this.getBlockPos().getX() + 0.3D + Math.random() * 0.5D, (double) this.getBlockPos().getY() + 0.5D + Math.random() * 0.5D, (double) this.getBlockPos().getZ() + 0.3D + Math.random() * 0.5D, red, green, blue, (float) Math.random(), 5);
            }
        }
    }

    protected abstract void tickFlower();

    private void trySleep(Level level) {
        WakeHandler.Conditions conditions = new WakeHandler.Conditions();
        if (this.isManaSettled(conditions) && this.isIdle(level, conditions)) {
            int maxTicks = this.pool == null ? Math.max(1, this.bindCooldown) : SleepHandler.MAX_SLEEP_TICKS;
            // binding is only counted down while awake
            if (this.pool == null) this.bindCooldown = 0;
            this.sleepHandler.sleep(conditions, Math.min(maxTicks, this.getMaxSleepTicks()));
        }
    }

    /**
     * Whether no mana can be exchanged with the bound block until its mana changes.
     */
    private boolean isManaSettled(WakeHandler.Conditions conditions) {
        if (this.pool == null) return true;
        if (this.isGenerating) {
            if (this.mana <= 0) return true;
            conditions.awaitMana(this.pool);
            return this.spreaderTile == null || (this.spreaderTile instanceof ManaChangeNotifier && this.spreaderTile.getCurrentMana() >= this.spreaderTile.getMaxMana());
        } else {
            if (this.mana >= this.maxMana) return true;
            conditions.awaitMana(this.pool);
            return this.poolTile == null || (this.poolTile instanceof ManaChangeNotifier && this.poolTile.getCurrentMana() <= 0);
        }
    }

    /**
     * Whether the flower has nothing to do until one of the events added to the conditions happens. Mana exchange with
     * the bound block is already accounted for.
     */
    protected boolean isIdle(Level level, WakeHandler.Conditions conditions) {
        return false;
    }

    /**
     * Can be lowered by flowers that also depend on something that doesn't cause any event.
     */
    protected int getMaxSleepTicks() {
        return SleepHandler.MAX_SLEEP_TICKS;
    }

    @Override
    public void setRemoved() {
        this.sleepHandler.wakeUp();
        super.setRemoved();
    }

    @Override
    public boolean canSelect(Player player, ItemStack stack, Direction direction) {
        return true;
    }

    @Override
    public boolean bindTo(Player player, ItemStack stack, BlockPos pos, Direction direction) {
        int range = 10;
        range = range * range;
        double dist = pos.distSqr(this.getBlockPos());
        if ((double) range >= dist) {
            BlockEntity tile = player.level().getBlockEntity(pos);
            this.sleepHandler.wakeUp();
            if (this.isGenerating && tile instanceof ManaCollector collector) {
                this.pool = tile.getBlockPos();
                this.spreaderTile = collector;
                this.poolTile = null;
                this.setChanged();
                this.setDispatchable();
                return true;
            } else if (!this.isGenerating && tile instanceof ManaPool manaPool) {
                this.pool = tile.getBlockPos();
                this.poolTile = manaPool;
                this.spreaderTile = null;
                this.setChanged();
                this.setDispatchable();
                return true;
            }
        }

        return false;
    }

    @Nullable
    @Override
    public BlockPos getBinding() {
        return this.pool;
    }

    public void linkPool() {
        if (this.level == null) return;
        Object theTileObj = this.isGenerating ? this.spreaderTile : this.poolTile;
        BlockEntity theTile = theTileObj instanceof BlockEntity be ? be : null;

        if (this.pool != null) {
            if (!this.level.isLoaded(this.pool)) {
                this.poolTile = null;
                this.spreaderTile = null;
                return;
            }
            if (theTile == null || theTile.isRemoved() || !this.pool.equals(theTile.getBlockPos()) || this.level.getBlockEntity(this.pool) != theTile) {
                BlockEntity te = this.level.getBlockEntity(this.pool);
                if (this.isGenerating) {
                    this.poolTile = null;
                    if (te instanceof ManaCollector collector) {
                        this.spreaderTile = collector;
                    } else {
                        this.spreaderTile = null;
                        this.pool = null;
                        this.bindCooldown = 0;
                        this.setChanged();
                        this.setDispatchable();
                    }
                } else {
                    this.spreaderTile = null;
                    if (te instanceof ManaPool manaPool) {
                        this.poolTile = manaPool;
                    } else {
                        this.poolTile = null;
                        this.pool = null;
                        this.bindCooldown = 0;
                        this.setChanged();
                        this.setDispatchable();
                    }
                }
            }
        }

        if (this.pool == null && --this.bindCooldown < 0) {
            this.bindCooldown = BIND_RETRY_TICKS;
            Class<?> targetClass = this.isGenerating ? ManaCollector.class : ManaPool.class;
            this.pool = BlockEntityHelper.getClosestMatchingBlockEntity(this.level, this.worldPosition, BINDING_RANGE, targetClass::isInstance);
            if (this.pool != null) {
                BlockEntity be = this.level.getBlockEntity(this.pool);
                this.spreaderTile = be instanceof ManaCollector collector ? collector : null;
                this.poolTile = be instanceof ManaPool manaPool ? manaPool : null;
                this.setChanged();
                this.setDispatchable();
            }
        }
    }

    @Override
    protected void loadAdditional(@Nonnull CompoundTag nbt, @Nonnull HolderLookup.Provider registries) {
        super.loadAdditional(nbt, registries);
        if (nbt.contains("mana", Tag.TAG_INT)) {
            this.mana = Mth.clamp(nbt.getInt("mana"), 0, this.maxMana);
        } else {
            this.mana = 0;
        }
        if (nbt.contains("pool")) {
            CompoundTag poolTag = nbt.getCompound("pool");
            this.pool = new BlockPos(poolTag.getInt("x"), poolTag.getInt("y"), poolTag.getInt("z"));
        } else {
            this.pool = null;
        }
        this.floating = nbt.getBoolean("floating");
    }

    @Override
    protected void saveAdditional(@Nonnull CompoundTag compound, @Nonnull HolderLookup.Provider registries) {
        super.saveAdditional(compound, registries);
        compound.putInt("mana", Mth.clamp(this.mana, 0, this.maxMana));
        if (this.pool != null) {
            CompoundTag poolTag = new CompoundTag();
            poolTag.putInt("x", this.pool.getX());
            poolTag.putInt("y", this.pool.getY());
            poolTag.putInt("z", this.pool.getZ());
            compound.put("pool", poolTag);
        }
        compound.putBoolean("floating", this.floating);
    }

    @Nonnull
    @Override
    public CompoundTag getUpdateTag(@Nonnull HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        if (this.level != null && !this.level.isClientSide) {
            tag.putInt("mana", Mth.clamp(this.mana, 0, this.maxMana));
            if (this.pool != null) {
                CompoundTag poolTag = new CompoundTag();
                poolTag.putInt("x", this.pool.getX());
                poolTag.putInt("y", this.pool.getY());
                poolTag.putInt("z", this.pool.getZ());
                tag.put("pool", poolTag);
            }
            tag.putBoolean("floating", this.floating);
        }
        return tag;
    }

    @Override
    public void handleUpdateTag(@Nonnull CompoundTag nbt, @Nonnull HolderLookup.Provider registries) {
        if (this.level != null && this.level.isClientSide) {
            this.mana = Mth.clamp(nbt.getInt("mana"), 0, this.maxMana);
            if (nbt.contains("pool")) {
                CompoundTag poolTag = nbt.getCompound("pool");
                this.pool = new BlockPos(poolTag.getInt("x"), poolTag.getInt("y"), poolTag.getInt("z"));
            } else {
                this.pool = null;
            }
            this.floating = nbt.getBoolean("floating");
        }
    }

    public boolean isValidBinding() {
        Object theTileObj = this.isGenerating ? this.spreaderTile : this.poolTile;
        if (!(theTileObj instanceof BlockEntity theTile) || this.level == null)
            return false;
        return this.pool != null && theTile.hasLevel() && !theTile.isRemoved() && this.level.hasChunkAt(theTile.getBlockPos()) && this.level.getBlockEntity(this.pool) == theTile;
    }

    public int getCurrentMana() {
        return this.mana;
    }

    public boolean isFloating() {
        return this.floating;
    }

    public void setFloating(boolean floating) {
        this.floating = floating;
        this.setChanged();
    }

    @OnlyIn(Dist.CLIENT)
    public RadiusDescriptor getRadius() {
        return null;
    }

    @OnlyIn(Dist.CLIENT)
    public RadiusDescriptor getSecondaryRadius() {
        return null;
    }

    @Override
    public boolean onUsedByWand(@Nullable Player player, ItemStack stack, Direction side) {
        if (this.level != null && this.level.isClientSide) {
            LibX.getNetwork().requestBE(this.level, this.worldPosition);
        }
        return true;
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void renderHUD(GuiGraphics graphics, Window window, Font font, float partialTick) {
        if (this.level == null) return;
        String name = I18n.get(this.blockState.getBlock().getDescriptionId());

        int centerX = window.getGuiScaledWidth() / 2;
        int centerY = window.getGuiScaledHeight() / 2;
        int left = (Math.max(102, font.width(name)) + 4) / 2;
        int right = left + 20;

        RenderHelper.renderHUDBox(graphics, centerX - left, centerY + 8, centerX + right, centerY + 30);
        BotaniaAPIClient.instance().drawComplexManaHUD(graphics, window, font, this.color, this.getCurrentMana(), this.maxMana, name, new ItemStack(BuiltInRegistries.ITEM.get(this.isGenerating ? SPREADER_ID : POOL_ID)), this.isValidBinding());
    }

    private void setPoolChanged() {
        if (this.poolTile instanceof BlockEntity be) {
            be.setChanged();
        }
        if (this.spreaderTile instanceof BlockEntity be) {
            be.setChanged();
        }
    }
}
