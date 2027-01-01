package mythicbotany.infuser;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import mythicbotany.register.ModRecipes;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import org.apache.commons.lang3.tuple.Pair;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

public class InfuserRecipe implements Recipe<RecipeInput> {

    private final ItemStack output;
    private final NonNullList<Ingredient> inputs;
    private final int mana;
    private final int fromColor;
    private final int toColor;

    public InfuserRecipe(ItemStack output, int mana, int fromColor, int toColor, List<Ingredient> inputs) {
        this.output = output;
        this.mana = mana;
        this.fromColor = fromColor;
        this.toColor = toColor;
        this.inputs = NonNullList.copyOf(inputs);
    }

    @Nonnull
    @Override
    public RecipeType<?> getType() {
        return ModRecipes.infuser;
    }

    @Nonnull
    @Override
    public RecipeSerializer<?> getSerializer() {
        return Serializer.INSTANCE;
    }

    public int getManaUsage() {
        return this.mana;
    }

    public int fromColor() {
        return this.fromColor;
    }

    public int toColor() {
        return this.toColor;
    }

    @Override
    public boolean matches(@Nonnull RecipeInput inv, @Nonnull Level level) {
        List<Ingredient> ingredientsMissing = new ArrayList<>(this.inputs);
        IntStream.range(0, inv.size()).boxed().map(inv::getItem).filter(stack -> !stack.isEmpty()).forEach(stack ->
                ingredientsMissing.stream().filter(ingredient -> ingredient.test(stack)).findFirst().ifPresent(ingredientsMissing::remove)
        );
        return ingredientsMissing.isEmpty();
    }

    @Nonnull
    public ItemStack getResultItem() {
        return this.output;
    }

    @Nonnull
    @Override
    public ItemStack getResultItem(@Nonnull HolderLookup.Provider registries) {
        return this.getResultItem();
    }

    @Nonnull
    @Override
    public ItemStack assemble(@Nonnull RecipeInput container, @Nonnull HolderLookup.Provider registries) {
        return this.getResultItem().copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return false;
    }

    public ItemStack result(List<ItemStack> inputs) {
        if (inputs.size() != this.inputs.size()) return ItemStack.EMPTY;
        boolean[] used = new boolean[inputs.size()];
        outer:
        for (Ingredient item : this.inputs) {
            for (int i = 0; i < inputs.size(); i++) {
                if (!used[i] && item.test(inputs.get(i))) {
                    used[i] = true;
                    continue outer;
                }
            }
            return ItemStack.EMPTY;
        }
        return this.output.copy();
    }

    @Nonnull
    @Override
    public NonNullList<Ingredient> getIngredients() {
        return this.inputs;
    }

    @Nullable
    public static Pair<InfuserRecipe, ItemStack> getOutput(Level level, List<ItemStack> inputs) {
        if (!inputs.isEmpty()) {
            if (inputs.stream().anyMatch(stack -> stack.getCount() != 1)) {
                return null;
            }
            for (RecipeHolder<InfuserRecipe> holder : level.getRecipeManager().getAllRecipesFor(ModRecipes.infuser)) {
                InfuserRecipe infuserRecipe = holder.value();
                ItemStack stack = infuserRecipe.result(inputs);
                if (!stack.isEmpty()) return Pair.of(infuserRecipe, stack.copy());
            }
        }
        return null;
    }

    public static class Serializer implements RecipeSerializer<InfuserRecipe> {

        public static final Serializer INSTANCE = new Serializer();

        public static final MapCodec<InfuserRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                ItemStack.STRICT_CODEC.fieldOf("output").forGetter(InfuserRecipe::getResultItem),
                Codec.INT.fieldOf("mana").forGetter(InfuserRecipe::getManaUsage),
                Codec.INT.fieldOf("fromColor").forGetter(InfuserRecipe::fromColor),
                Codec.INT.fieldOf("toColor").forGetter(InfuserRecipe::toColor),
                Ingredient.CODEC_NONEMPTY.listOf().fieldOf("ingredients").forGetter(r -> List.copyOf(r.getIngredients()))
        ).apply(instance, InfuserRecipe::new));

        public static final StreamCodec<RegistryFriendlyByteBuf, InfuserRecipe> STREAM_CODEC = StreamCodec.of(
                (buffer, recipe) -> {
                    buffer.writeVarInt(recipe.getIngredients().size());
                    for (Ingredient input : recipe.getIngredients()) {
                        Ingredient.CONTENTS_STREAM_CODEC.encode(buffer, input);
                    }
                    ItemStack.STREAM_CODEC.encode(buffer, recipe.getResultItem());
                    buffer.writeInt(recipe.getManaUsage());
                    buffer.writeInt(recipe.fromColor());
                    buffer.writeInt(recipe.toColor());
                },
                buffer -> {
                    int size = buffer.readVarInt();
                    List<Ingredient> inputs = new ArrayList<>(size);
                    for (int i = 0; i < size; i++) {
                        inputs.add(Ingredient.CONTENTS_STREAM_CODEC.decode(buffer));
                    }
                    ItemStack output = ItemStack.STREAM_CODEC.decode(buffer);
                    int mana = buffer.readInt();
                    int fromColor = buffer.readInt();
                    int toColor = buffer.readInt();
                    return new InfuserRecipe(output, mana, fromColor, toColor, inputs);
                }
        );

        private Serializer() {
        }

        @Nonnull
        @Override
        public MapCodec<InfuserRecipe> codec() {
            return CODEC;
        }

        @Nonnull
        @Override
        public StreamCodec<RegistryFriendlyByteBuf, InfuserRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
