package mythicbotany.patchouli;

import com.google.gson.annotations.SerializedName;
import mythicbotany.MythicBotany;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import vazkii.patchouli.api.IComponentRenderContext;
import vazkii.patchouli.api.ICustomComponent;
import vazkii.patchouli.api.IVariable;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.UnaryOperator;

public class MultipleInputsComponent implements ICustomComponent {

    @SerializedName("recipe_name")
    public String recipeName;

    protected transient List<Ingredient> ingredients = List.of();
    protected transient int x;
    protected transient int y;

    @Override
    public void build(int componentX, int componentY, int pageNum) {
        this.x = componentX != -1 ? componentX : 17;
        this.y = componentY;
        this.ingredients = this.makeIngredients();
    }

    private List<Ingredient> makeIngredients() {
        ResourceLocation id = this.recipeName != null ? ResourceLocation.tryParse(this.recipeName) : null;
        if (id == null) {
            MythicBotany.logger.warn("Invalid Patchouli recipe_name in MultipleInputsComponent: {}", this.recipeName);
            return List.of();
        }
        AtomicReference<Recipe<?>> recipe = new AtomicReference<>(null);
        if (Minecraft.getInstance().level != null) {
            Minecraft.getInstance().level.getRecipeManager().byKey(id).map(RecipeHolder::value).ifPresent(recipe::set);
        }
        if (recipe.get() == null) {
            MythicBotany.logger.warn("Missing recipe for Patchouli MultipleInputsComponent: {}", id);
            return List.of();
        } else {
            return recipe.get().getIngredients();
        }
    }

    @Override
    public void render(@Nonnull GuiGraphics graphics, @Nonnull IComponentRenderContext context, float pticks, int mouseX, int mouseY) {
        if (this.ingredients.isEmpty()) return;
        int widthHalf = (20 * this.ingredients.size()) / 2;
        for (int i = 0; i < this.ingredients.size(); i++) {
            context.renderIngredient(graphics, this.x - widthHalf + 9 + (20 * i), this.y, mouseX, mouseY, this.ingredients.get(i));
        }
    }

    @Override
    public void onVariablesAvailable(UnaryOperator<IVariable> lookup, HolderLookup.Provider registries) {
        this.recipeName = lookup.apply(IVariable.wrap(this.recipeName)).asString();
    }
}
