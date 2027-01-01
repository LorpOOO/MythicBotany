package mythicbotany.patchouli;

import mythicbotany.MythicBotany;
import mythicbotany.infuser.InfuserRecipe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import vazkii.patchouli.api.IComponentProcessor;
import vazkii.patchouli.api.IVariable;
import vazkii.patchouli.api.IVariableProvider;

public class InfusionProcessor implements IComponentProcessor {

    protected RecipeHolder<InfuserRecipe> recipeHolder;

    public InfusionProcessor() {
    }

    @Override
    public void setup(Level level, IVariableProvider variables) {
        ResourceLocation id = ResourceLocation.tryParse(variables.get("recipe", level.registryAccess()).asString());
        this.recipeHolder = null;
        if (id != null) {
            level.getRecipeManager().byKey(id).ifPresent(holder -> {
                if (holder.value() instanceof InfuserRecipe) {
                    @SuppressWarnings("unchecked")
                    RecipeHolder<InfuserRecipe> cast = (RecipeHolder<InfuserRecipe>) holder;
                    this.recipeHolder = cast;
                } else {
                    MythicBotany.logger.warn("Recipe is not a mythicbotany infusion recipe: {}", id);
                }
            });
        }
        if (this.recipeHolder == null) {
            MythicBotany.logger.warn("Missing mythicbotany infusion recipe: {}", id);
        }
    }

    @Override
    public IVariable process(Level level, String key) {
        if (this.recipeHolder == null) {
            return null;
        } else {
            InfuserRecipe recipe = this.recipeHolder.value();
            return switch (key) {
                case "output" -> IVariable.from(recipe.getResultItem(level.registryAccess()), level.registryAccess());
                case "recipe" -> IVariable.wrap(this.recipeHolder.id().toString());
                case "heading" -> IVariable.from(recipe.getResultItem(level.registryAccess()).getHoverName(), level.registryAccess());
                case "mana" -> IVariable.wrap(recipe.getManaUsage());
                default -> null;
            };
        }
    }
}
