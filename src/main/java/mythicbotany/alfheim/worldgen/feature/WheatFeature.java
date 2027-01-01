package mythicbotany.alfheim.worldgen.feature;

import mythicbotany.alfheim.worldgen.AlfheimWorldGen;
import mythicbotany.util.HorizontalPos;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import javax.annotation.Nonnull;

public class WheatFeature extends Feature<NoneFeatureConfiguration> {

    public WheatFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(@Nonnull FeaturePlaceContext<NoneFeatureConfiguration> context) {
        HorizontalPos hor = new HorizontalPos(context.origin());
        for (int i = 0; i < 5; i++) {
            int length = context.random().nextInt(5);
            for (int j = 0; j < length; j++) {
                this.tryPlace(context.level(), hor);
                hor = hor.offset(Direction.from2DDataValue(context.random().nextInt(4)));
            }
        }
        return true;
    }

    private void tryPlace(@Nonnull WorldGenLevel level, HorizontalPos hor) {
        BlockPos pos = AlfheimWorldGen.highestFreeBlock(level, hor);
        if (pos.getY() <= level.getMinBuildHeight() || !level.ensureCanWrite(pos)) {
            return;
        }
        BlockPos below = pos.below();
        BlockState belowState = level.getBlockState(below);
        if (level.getBlockState(pos).isAir() && belowState.is(BlockTags.DIRT) && belowState.getFluidState().isEmpty()) {
            level.setBlock(below, Blocks.FARMLAND.defaultBlockState(), 2);
            level.setBlock(pos, Blocks.WHEAT.defaultBlockState().setValue(BlockStateProperties.AGE_7, 7), 2);
        }
    }
}
