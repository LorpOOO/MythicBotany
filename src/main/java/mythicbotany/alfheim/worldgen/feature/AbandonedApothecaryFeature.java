package mythicbotany.alfheim.worldgen.feature;

import mythicbotany.MythicBotany;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import org.violetmoon.botania.api.block.entity.PetalApothecary;
import org.violetmoon.botania.common.block.PetalApothecaryBlock;
import org.violetmoon.botania.common.block.entity.PetalApothecaryBlockEntity;

import javax.annotation.Nonnull;

public class AbandonedApothecaryFeature extends Feature<AbandonedApothecaryConfiguration> {

    public AbandonedApothecaryFeature() {
        super(AbandonedApothecaryConfiguration.CODEC);
    }

    @Override
    public boolean place(@Nonnull FeaturePlaceContext<AbandonedApothecaryConfiguration> context) {
        if (context.config().states().isEmpty()) {
            return false;
        }
        if (context.level().getBlockState(context.origin().below()).canOcclude() && context.level().getBlockState(context.origin().above()).isAir()) {
            BlockState state = context.config().states().get(context.random().nextInt(context.config().states().size()));
            if (context.random().nextInt(30) == 0) {
                return context.level().setBlock(context.origin(), state.setValue(PetalApothecaryBlock.FLUID, PetalApothecary.State.LAVA), 2);
            } else if (context.random().nextInt(4) != 0) {
                if (!context.level().setBlock(context.origin(), state.setValue(PetalApothecaryBlock.FLUID, PetalApothecary.State.WATER), 2)) {
                    return false;
                }
                if (!context.config().petals().isEmpty()) {
                    try {
                        BlockEntity be = context.level().getBlockEntity(context.origin());
                        if (be instanceof PetalApothecaryBlockEntity apothecary) {
                            be.blockState = state.setValue(PetalApothecaryBlock.FLUID, PetalApothecary.State.WATER);
                            int petals = context.random().nextInt(5);
                            for (int i = 0; i < petals; i++) {
                                apothecary.getItemHandler().setItem(i, new ItemStack(context.config().petals().get(context.random().nextInt(context.config().petals().size()))));
                            }
                        }
                    } catch (Exception e) {
                        MythicBotany.logger.error("Failed to populate abandoned apothecary at {}", context.origin(), e);
                    }
                }
                return true;
            } else {
                return context.level().setBlock(context.origin(), state.setValue(PetalApothecaryBlock.FLUID, PetalApothecary.State.EMPTY), 2);
            }
        } else {
            return false;
        }
    }
}
