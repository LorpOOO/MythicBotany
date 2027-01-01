package mythicbotany.alftools;

import net.minecraft.resources.ResourceLocation;
import org.violetmoon.botania.common.item.BotaniaArmorMaterials;
import mythicbotany.MythicBotany;
import mythicbotany.config.MythicConfig;
import mythicbotany.pylon.PylonRepairable;
import mythicbotany.register.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import org.moddingx.libx.util.lazy.LazyValue;
import org.violetmoon.botania.api.mana.ManaItemHandler;
import org.violetmoon.botania.common.item.equipment.armor.TerrasteelArmorItem;
import org.violetmoon.botania.common.item.equipment.tool.ToolCommons;
import org.violetmoon.botania.common.lib.ConventionalBotaniaTags;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.function.Consumer;

public class AlfsteelArmor extends TerrasteelArmorItem implements PylonRepairable {

    private static final LazyValue<ItemStack[]> armorSet = new LazyValue<>(() -> new ItemStack[]{new ItemStack(ModItems.alfsteelHelmet), new ItemStack(ModItems.alfsteelChestplate), new ItemStack(ModItems.alfsteelLeggings), new ItemStack(ModItems.alfsteelBoots)});

    public AlfsteelArmor(ArmorItem.Type type, Properties props) {
        super(type, BotaniaArmorMaterials.TERRASTEEL, AlfsteelProperties.of(props, MythicConfig.alftools.durability.armor.max_durability(), MythicConfig.alftools.durability.armor.mana_per_durability()));
        if (type == ArmorItem.Type.BOOTS) {
            NeoForge.EVENT_BUS.addListener(this::onJump);
        }
    }

    @Override
    public ResourceLocation getArmorTextureAfterInk(ItemStack stack, EquipmentSlot slot) {
        return MythicBotany.getInstance().resource("textures/model/armor_alfsteel.png");
    }

    private void onJump(LivingEvent.LivingJumpEvent event) {
        if (event.getEntity().getItemBySlot(EquipmentSlot.FEET).getItem() == ModItems.alfsteelBoots) {
            LivingEntity entity = event.getEntity();

            float rot = entity.getYRot() * ((float) Math.PI / 180F);
            float xzFactor = entity.isSprinting() ? MythicConfig.alftools.jump_modifier : 0;
            entity.setDeltaMovement(entity.getDeltaMovement().add(-Mth.sin(rot) * xzFactor, MythicConfig.alftools.jump_modifier, Mth.cos(rot) * xzFactor));
        }
    }

    @Nonnull
    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers(@Nonnull ItemStack stack) {
        return CommonAlfsteelArmor.applyModifiers(this, super.getDefaultAttributeModifiers(stack));
    }

    @Override
    public int getMaxDamage(@Nonnull ItemStack stack) {
        return MythicConfig.alftools.durability.armor.max_durability();
    }

    public int getManaPerDamage() {
        return MythicConfig.alftools.durability.armor.mana_per_durability();
    }

    @Override
    public ItemStack[] getArmorSetStacks() {
        return armorSet.get();
    }

    @Override
    public boolean hasArmorSetItem(Player player, EquipmentSlot slot) {
        return CommonAlfsteelArmor.hasArmorSetItem(player, slot);
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void addArmorSetDescription(ItemStack stack, List<Component> list) {
        super.addArmorSetDescription(stack, list);
        CommonAlfsteelArmor.addArmorSetDescription(stack, list);
    }

    @Override
    public boolean isValidRepairItem(@Nonnull ItemStack toRepair, @Nonnull ItemStack repair) {
        return repair.getItem() == ModItems.alfsteelIngot || (!Ingredient.of(ConventionalBotaniaTags.Items.TERRASTEEL_INGOTS).test(repair) && super.isValidRepairItem(toRepair, repair));
    }

    @Override
    public int getRepairManaPerTick(ItemStack stack) {
        return (int) (2.5 * this.getManaPerDamage());
    }

    @Override
    public ItemStack repairOneTick(ItemStack stack) {
        stack.setDamageValue(Math.max(0, stack.getDamageValue() - 5));
        return stack;
    }

    @Override
    public int getDefense() {
        return CommonAlfsteelArmor.getDefense(this.getType());
    }

    @Override
    public float getToughness() {
        return CommonAlfsteelArmor.getToughness(this.getType());
    }
}
