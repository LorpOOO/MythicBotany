package mythicbotany.infuser;

import mythicbotany.MythicBotany;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.apache.commons.lang3.tuple.Pair;
import org.moddingx.libx.base.tile.BlockEntityBase;
import org.moddingx.libx.base.tile.TickingBlock;
import org.violetmoon.botania.api.mana.ManaReceiver;
import org.violetmoon.botania.api.mana.capability.ManaSparkAttachable;
import org.violetmoon.botania.api.internal.WakeHandler;
import mythicbotany.base.SleepHandler;
import org.violetmoon.botania.api.mana.spark.ManaSparkHelper;
import org.violetmoon.botania.common.block.BotaniaBlocks;
import org.violetmoon.botania.common.handler.BotaniaSounds;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;
import java.util.stream.Collectors;

public class TileManaInfuser extends BlockEntityBase implements ManaSparkAttachable, ManaReceiver, TickingBlock {

    private int mana;
    private final SleepHandler sleepHandler = new SleepHandler(this);
    @Nullable private transient InfuserRecipe recipe;
    @Nullable private ItemStack output;

    // The following are just there for the client
    private transient int maxMana;
    private transient int fromColor = -1;
    private transient int toColor = -1;

    public TileManaInfuser(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void tick() {
        if (this.level == null || this.level.isClientSide || this.sleepHandler.isAsleep()) {
            return;
        }
        if (!this.hasValidPlatform()) {
            if (this.recipe != null || this.mana != 0 || this.maxMana != 0 || this.output != null || this.fromColor != -1 || this.toColor != -1) {
                this.recipe = null;
                this.fromColor = -1;
                this.toColor = -1;
                this.mana = 0;
                this.maxMana = 0;
                this.output = null;
                this.level.updateNeighbourForOutputSignal(this.worldPosition, this.getBlockState().getBlock());
                this.setChanged();
                this.setDispatchable();
            }
            WakeHandler.Conditions conditions = new WakeHandler.Conditions();
            conditions.awaitBlockChange(this.platformArea());
            this.sleepHandler.sleep(conditions, SleepHandler.MAX_SLEEP_TICKS);
            return;
        }

        List<ItemEntity> items = this.getItems();
        if (items.isEmpty() && this.recipe == null && this.output == null) {
            WakeHandler.Conditions conditions = new WakeHandler.Conditions();
            conditions.awaitBlockChange(this.platformArea());
            if (conditions.awaitEntity(this.level, new AABB(this.worldPosition), entity -> entity instanceof ItemEntity)) {
                this.sleepHandler.sleep(conditions, SleepHandler.MAX_SLEEP_TICKS);
            }
            return;
        }
        List<ItemStack> stacks = items.stream().map(ItemEntity::getItem).collect(Collectors.toList());
        if (this.recipe != null && this.output != null) {
            if (this.recipe.result(stacks).isEmpty()) {
                this.recipe = null;
                this.fromColor = -1;
                this.toColor = -1;
                this.maxMana = 0;
                this.output = null;
                this.level.updateNeighbourForOutputSignal(this.worldPosition, this.getBlockState().getBlock());
                this.setChanged();
                this.setDispatchable();
            } else if (this.mana >= this.recipe.getManaUsage()) {
                this.recipe = null;
                this.fromColor = -1;
                this.toColor = -1;
                this.mana = 0;
                this.maxMana = 0;
                this.level.updateNeighbourForOutputSignal(this.worldPosition, this.getBlockState().getBlock());
                items.forEach(ie -> ie.remove(Entity.RemovalReason.DISCARDED));
                ItemEntity outItem = new ItemEntity(this.level, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.5, this.worldPosition.getZ() + 0.5, this.output);
                this.level.addFreshEntity(outItem);
                this.level.playSound(null, outItem.getX(), outItem.getY(), outItem.getZ(), BotaniaSounds.TERRA_PLATE_CRAFT, SoundSource.BLOCKS, 1F, 1F);
                this.output = null;
                this.setChanged();
                this.setDispatchable();
            } else {
                items.forEach(MythicBotany.getNetwork()::setItemMagnetImmune);
            }
        } else {
            Pair<InfuserRecipe, ItemStack> match = InfuserRecipe.getOutput(this.level, stacks);
            if (match != null) {
                items.forEach(MythicBotany.getNetwork()::setItemMagnetImmune);
                this.recipe = match.getLeft();
                this.mana = Mth.clamp(this.mana, 0, this.recipe.getManaUsage());
                this.maxMana = this.recipe.getManaUsage();
                this.fromColor = this.recipe.fromColor();
                this.toColor = this.recipe.toColor();
                this.output = match.getRight();
                this.level.updateNeighbourForOutputSignal(this.worldPosition, this.getBlockState().getBlock());
                this.setChanged();
                this.setDispatchable();
            } else if (this.recipe != null || this.output != null) {
                this.recipe = null;
                this.fromColor = -1;
                this.toColor = -1;
                this.maxMana = 0;
                this.output = null;
                this.level.updateNeighbourForOutputSignal(this.worldPosition, this.getBlockState().getBlock());
                this.setChanged();
                this.setDispatchable();
            }
        }

        if (this.recipe != null) {
            this.receiveManaFromSparks();
            if (this.mana > 0) {
                MythicBotany.getNetwork().spawnInfusionParticles(this.level, this.worldPosition, this.mana / (float) this.recipe.getManaUsage(), this.recipe.fromColor(), this.recipe.toColor());
            }
        }
    }

    private List<ItemEntity> getItems() {
        if (this.level == null) return List.of();
        return this.level.getEntitiesOfClass(ItemEntity.class, new AABB(this.worldPosition));
    }

    private boolean hasValidPlatform() {
        if (this.level == null) return false;
        int cx = this.worldPosition.getX();
        int cy = this.worldPosition.getY() - 1;
        int cz = this.worldPosition.getZ();
        BlockPos.MutableBlockPos mpos = new BlockPos.MutableBlockPos();
        return this.level.getBlockState(mpos.set(cx, cy, cz)).getBlock() == BotaniaBlocks.SHIMMERROCK
                && this.level.getBlockState(mpos.set(cx - 1, cy, cz - 1)).getBlock() == BotaniaBlocks.SHIMMERROCK
                && this.level.getBlockState(mpos.set(cx + 1, cy, cz - 1)).getBlock() == BotaniaBlocks.SHIMMERROCK
                && this.level.getBlockState(mpos.set(cx - 1, cy, cz + 1)).getBlock() == BotaniaBlocks.SHIMMERROCK
                && this.level.getBlockState(mpos.set(cx + 1, cy, cz + 1)).getBlock() == BotaniaBlocks.SHIMMERROCK
                && this.level.getBlockState(mpos.set(cx, cy, cz - 1)).getBlock() == Blocks.GOLD_BLOCK
                && this.level.getBlockState(mpos.set(cx + 1, cy, cz)).getBlock() == Blocks.GOLD_BLOCK
                && this.level.getBlockState(mpos.set(cx, cy, cz + 1)).getBlock() == Blocks.GOLD_BLOCK
                && this.level.getBlockState(mpos.set(cx - 1, cy, cz)).getBlock() == Blocks.GOLD_BLOCK;
    }

    private AABB platformArea() {
        return new AABB(this.worldPosition.below()).inflate(1, 0, 1).deflate(0.1);
    }

    private void receiveManaFromSparks() {
        if (this.level != null) {
            ManaSparkHelper.registerTransferFromSparksAround(ManaSparkHelper.getAttachedSpark(this.level, this.worldPosition), this.level, this.worldPosition);
        }
    }

    @Override
    public void setRemoved() {
        this.sleepHandler.wakeUp();
        super.setRemoved();
    }

    @Override
    public boolean canAttachSpark(ItemStack itemStack) {
        return true;
    }

    @Override
    public int getAvailableSpaceForMana() {
        if (this.recipe != null) {
            return Math.max(0, this.recipe.getManaUsage() - this.mana);
        } else {
            return 0;
        }
    }

    @Override
    public boolean areIncomingTransfersDone() {
        return this.recipe == null;
    }

    @Override
    public boolean isFull() {
        if (this.recipe == null) {
            return true;
        } else {
            return this.mana >= this.recipe.getManaUsage();
        }
    }

    @Override
    public void receiveMana(int mana) {
        if (this.recipe != null && mana != 0) {
            int newMana = Mth.clamp(this.mana + mana, 0, this.recipe.getManaUsage());
            if (newMana != this.mana) {
                this.mana = newMana;
                if (this.level != null) {
                    this.level.updateNeighbourForOutputSignal(this.worldPosition, this.getBlockState().getBlock());
                }
                this.setChanged();
                this.setDispatchable();
            }
        }
    }

    @Override
    public Level getManaReceiverLevel() {
        return this.getLevel();
    }

    @Override
    public BlockPos getManaReceiverPos() {
        return this.getBlockPos();
    }

    @Override
    public boolean canReceiveManaFromBursts() {
        return this.recipe != null;
    }

    @Override
    public int getCurrentMana() {
        return this.recipe != null ? this.mana : 0;
    }

    @Override
    protected void loadAdditional(@Nonnull CompoundTag nbt, @Nonnull HolderLookup.Provider registries) {
        super.loadAdditional(nbt, registries);
        this.mana = nbt.getInt("mana");
        if (nbt.contains("output")) {
            ItemStack parsed = ItemStack.parseOptional(registries, nbt.getCompound("output"));
            this.output = parsed.isEmpty() ? null : parsed;
        } else {
            this.output = null;
        }
    }

    @Override
    protected void saveAdditional(@Nonnull CompoundTag nbt, @Nonnull HolderLookup.Provider registries) {
        super.saveAdditional(nbt, registries);
        nbt.putInt("mana", this.mana);
        if (this.output != null && !this.output.isEmpty()) {
            nbt.put("output", this.output.save(registries));
        }
    }

    @Nonnull
    @Override
    public CompoundTag getUpdateTag(@Nonnull HolderLookup.Provider registries) {
        if (this.level == null || this.level.isClientSide)
            return super.getUpdateTag(registries);
        CompoundTag compound = super.getUpdateTag(registries);
        compound.putInt("mana", this.mana);
        if (this.recipe != null) {
            compound.putInt("maxMana", this.maxMana);
            compound.putInt("fromColor", this.fromColor);
            compound.putInt("toColor", this.toColor);
        } else {
            compound.putInt("maxMana", 0);
            compound.putInt("fromColor", -1);
            compound.putInt("toColor", -1);
        }
        return compound;
    }

    @Override
    public void handleUpdateTag(@Nonnull CompoundTag tag, @Nonnull HolderLookup.Provider registries) {
        if (this.level == null || !this.level.isClientSide)
            return;
        this.mana = tag.getInt("mana");
        this.maxMana = tag.getInt("maxMana");
        this.fromColor = tag.getInt("fromColor");
        this.toColor = tag.getInt("toColor");
    }

    public int getSourceColor() {
        return this.fromColor;
    }

    public int getTargetColor() {
        return this.toColor;
    }

    public double getProgress() {
        if (this.maxMana <= 0) {
            return -1;
        } else {
            return this.mana / (double) this.maxMana;
        }
    }
}
