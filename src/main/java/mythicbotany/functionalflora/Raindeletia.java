package mythicbotany.functionalflora;

import mythicbotany.register.tags.ModBlockTags;
import net.minecraft.world.level.Level;
import org.violetmoon.botania.api.internal.WakeHandler;
import mythicbotany.config.MythicConfig;
import mythicbotany.functionalflora.base.FunctionalFlowerBase;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.violetmoon.botania.common.block.BotaniaBlocks;

public class Raindeletia extends FunctionalFlowerBase {

    public Raindeletia(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, 0x1E1CD8, true);
    }

    @Override
    protected void tickFlower() {
        if (this.level != null && !this.level.isClientSide && this.mana < this.maxMana && this.level.isRainingAt(this.worldPosition)) {
            float multiplier = this.level.isThundering() ? MythicConfig.flowers.raindeletia.thunder : MythicConfig.flowers.raindeletia.rain;
            BlockState belowState = this.level.getBlockState(this.worldPosition.below());
            Block below = belowState.getBlock();
            if (belowState.is(ModBlockTags.ENCHANTED_SOIL)) {
                multiplier *= MythicConfig.flowers.raindeletia.enchanted_soil;
            } else if (below == BotaniaBlocks.VIVID_GRASS_BLOCK) {
                multiplier *= MythicConfig.flowers.raindeletia.vivid_grass;
            } else if (below == BotaniaBlocks.DRY_GRASS_BLOCK) {
                multiplier *= MythicConfig.flowers.raindeletia.dry_grass;
            }

            int manaTransfer = Math.round(multiplier * MythicConfig.flowers.raindeletia.base);
            if (manaTransfer > 0) {
                this.mana = Mth.clamp(this.mana + manaTransfer, 0, this.maxMana);
                this.didWork = true;
                this.setChanged();
            }
        }
    }

    @Override
    protected boolean isIdle(Level level, WakeHandler.Conditions conditions) {
        return this.mana >= this.maxMana || !level.isRaining();
    }

    @Override
    protected int getMaxSleepTicks() {
        // there is no event for changing weather
        return 20;
    }
}
