package mythicbotany.functionalflora;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.Level;
import org.violetmoon.botania.api.internal.WakeHandler;
import mythicbotany.functionalflora.base.FunctionalFlowerBase;
import mythicbotany.register.ModBlocks;
import mythicbotany.rune.TileCentralRuneHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

public class Petrunia extends FunctionalFlowerBase {

    @Nullable
    private BlockPos currentPos = null;
    private int storedMana = 0;
    private transient int tickCooldown = 0;

    public Petrunia(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, 0xB71A1A, false);
    }

    @Override
    protected void tickFlower() {
        if (this.level != null && !this.level.isClientSide) {
            if (this.tickCooldown > 0) {
                this.tickCooldown -= 1;
                return;
            }
            this.tickCooldown = 10;

            if (this.currentPos == null) {
                find:
                for (int x = -3; x <= 3; x++) {
                    for (int y = -1; y <= 1; y++) {
                        for (int z = -3; z <= 3; z++) {
                            BlockPos pos = this.worldPosition.offset(x, y, z);
                            if (this.level.getBlockState(pos).getBlock() == ModBlocks.centralRuneHolder) {
                                this.currentPos = pos.immutable();
                                this.setChanged();
                                break find;
                            }
                        }
                    }
                }
            }
            if (this.currentPos != null) {
                BlockState state = this.level.getBlockState(this.currentPos);
                BlockEntity te = this.level.getBlockEntity(this.currentPos);
                if (state.getBlock() != ModBlocks.centralRuneHolder || !(te instanceof TileCentralRuneHolder tile)) {
                    this.currentPos = null;
                    this.setChanged();
                } else if (!tile.isRunning() && !tile.getInventory().getStackInSlot(0).isEmpty()) {
                    tile.tryStartRitual(
                            msg -> {},
                            m -> {
                                if (this.storedMana >= m) {
                                    return true;
                                } else {
                                    int transfer = Math.min(Math.max(0, m - this.storedMana), this.mana);
                                    if (transfer > 0) {
                                        this.storedMana += transfer;
                                        this.mana -= transfer;
                                        this.setChanged();
                                    }
                                    return this.storedMana >= m;
                                }
                            },
                            m -> {
                                this.storedMana = Math.max(0, this.storedMana - m);
                                this.setChanged();
                            }
                    );
                }
            }
        }
    }

    @Override
    protected void loadAdditional(@Nonnull CompoundTag nbt, @Nonnull HolderLookup.Provider registries) {
        super.loadAdditional(nbt, registries);
        this.storedMana = nbt.getInt("StoredMana");
        this.currentPos = NbtUtils.readBlockPos(nbt, "CurrentRuneTargetPos").orElse(null);
    }

    @Override
    protected void saveAdditional(@Nonnull CompoundTag nbt, @Nonnull HolderLookup.Provider registries) {
        super.saveAdditional(nbt, registries);
        nbt.putInt("StoredMana", this.storedMana);
        if (this.currentPos != null) nbt.put("CurrentRuneTargetPos", NbtUtils.writeBlockPos(this.currentPos));
    }

    @Override
    protected boolean isIdle(Level level, WakeHandler.Conditions conditions) {
        if (this.currentPos != null) return false;
        AABB area = AABB.encapsulatingFullBlocks(this.worldPosition.offset(-3, -1, -3), this.worldPosition.offset(3, 1, 3)).deflate(0.1);
        conditions.awaitBlockChange(area);
        return BlockPos.betweenClosedStream(area).noneMatch(pos -> level.getBlockState(pos).getBlock() == ModBlocks.centralRuneHolder);
    }
}
