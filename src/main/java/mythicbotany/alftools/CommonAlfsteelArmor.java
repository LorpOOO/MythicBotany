package mythicbotany.alftools;

import mythicbotany.MythicBotany;
import mythicbotany.config.MythicConfig;
import mythicbotany.register.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.neoforged.neoforge.common.NeoForgeMod;
import org.violetmoon.botania.common.item.equipment.armor.TerrasteelArmorItem;

import java.util.List;

public class CommonAlfsteelArmor {

    public static ItemAttributeModifiers applyModifiers(TerrasteelArmorItem item, ItemAttributeModifiers original) {
        ItemAttributeModifiers.Builder builder = ItemAttributeModifiers.builder();
        for (ItemAttributeModifiers.Entry entry : original.modifiers()) {
            if (!entry.attribute().equals(Attributes.ARMOR)
                    && !entry.attribute().equals(Attributes.ARMOR_TOUGHNESS)
                    && !entry.attribute().equals(Attributes.KNOCKBACK_RESISTANCE)) {
                builder.add(entry.attribute(), entry.modifier(), entry.slot());
            }
        }

        EquipmentSlotGroup slotGroup = EquipmentSlotGroup.bySlot(item.getType().getSlot());
        ResourceLocation itemId = BuiltInRegistries.ITEM.getKey(item);
        String prefix = itemId.getPath();

        builder.add(
                Attributes.ARMOR,
                new AttributeModifier(MythicBotany.getInstance().resource(prefix + "_armor"), item.getDefense(), AttributeModifier.Operation.ADD_VALUE),
                slotGroup
        );
        builder.add(
                Attributes.ARMOR_TOUGHNESS,
                new AttributeModifier(MythicBotany.getInstance().resource(prefix + "_toughness"), item.getToughness(), AttributeModifier.Operation.ADD_VALUE),
                slotGroup
        );

        if (item == ModItems.alfsteelHelmet) {
            builder.add(
                    Attributes.BLOCK_INTERACTION_RANGE,
                    new AttributeModifier(MythicBotany.getInstance().resource(prefix + "_block_reach"), MythicConfig.alftools.reach_modifier, AttributeModifier.Operation.ADD_VALUE),
                    slotGroup
            );
            builder.add(
                    Attributes.ENTITY_INTERACTION_RANGE,
                    new AttributeModifier(MythicBotany.getInstance().resource(prefix + "_entity_reach"), MythicConfig.alftools.reach_modifier, AttributeModifier.Operation.ADD_VALUE),
                    slotGroup
            );
        } else if (item == ModItems.alfsteelChestplate) {
            builder.add(
                    Attributes.KNOCKBACK_RESISTANCE,
                    new AttributeModifier(MythicBotany.getInstance().resource(prefix + "_knockback_resistance"), MythicConfig.alftools.knockback_resistance_modifier, AttributeModifier.Operation.ADD_VALUE),
                    slotGroup
            );
        } else if (item == ModItems.alfsteelLeggings) {
            builder.add(
                    Attributes.MOVEMENT_SPEED,
                    new AttributeModifier(MythicBotany.getInstance().resource(prefix + "_speed"), MythicConfig.alftools.speed_modifier, AttributeModifier.Operation.ADD_VALUE),
                    slotGroup
            );
            builder.add(
                    NeoForgeMod.SWIM_SPEED,
                    new AttributeModifier(MythicBotany.getInstance().resource(prefix + "_swim_speed"), MythicConfig.alftools.speed_modifier, AttributeModifier.Operation.ADD_VALUE),
                    slotGroup
            );
        }
        return builder.build();
    }

    public static void addArmorSetDescription(ItemStack stack, List<Component> list) {
        if (stack.getItem() == ModItems.alfsteelHelmet) {
            list.add(Component.translatable("item.mythicbotany.alfsteel_helmet.description").withStyle(ChatFormatting.GOLD));
        } else if (stack.getItem() == ModItems.alfsteelChestplate) {
            list.add(Component.translatable("item.mythicbotany.alfsteel_chestplate.description").withStyle(ChatFormatting.GOLD));
        } else if (stack.getItem() == ModItems.alfsteelLeggings) {
            list.add(Component.translatable("item.mythicbotany.alfsteel_leggings.description").withStyle(ChatFormatting.GOLD));
        } else if (stack.getItem() == ModItems.alfsteelBoots) {
            list.add(Component.translatable("item.mythicbotany.alfsteel_boots.description").withStyle(ChatFormatting.GOLD));
        }
    }

    public static boolean hasArmorSetItem(Player player, EquipmentSlot slot) {
        if (player == null) {
            return false;
        } else {
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.isEmpty()) {
                return false;
            } else {
                return switch (slot) {
                    case HEAD -> stack.getItem() == ModItems.alfsteelHelmet;
                    case CHEST -> stack.getItem() == ModItems.alfsteelChestplate;
                    case LEGS -> stack.getItem() == ModItems.alfsteelLeggings;
                    case FEET -> stack.getItem() == ModItems.alfsteelBoots;
                    default -> false;
                };
            }
        }
    }

    public static int getDefense(ArmorItem.Type type) {
        return switch (type) {
            case HELMET -> MythicConfig.alftools.armor_values.helmet.defense();
            case CHESTPLATE -> MythicConfig.alftools.armor_values.chestplate.defense();
            case LEGGINGS -> MythicConfig.alftools.armor_values.leggings.defense();
            case BOOTS -> MythicConfig.alftools.armor_values.boots.defense();
            default -> 0;
        };
    }

    public static float getToughness(ArmorItem.Type type) {
        return switch (type) {
            case HELMET -> MythicConfig.alftools.armor_values.helmet.toughness();
            case CHESTPLATE -> MythicConfig.alftools.armor_values.chestplate.toughness();
            case LEGGINGS -> MythicConfig.alftools.armor_values.leggings.toughness();
            case BOOTS -> MythicConfig.alftools.armor_values.boots.toughness();
            default -> 0;
        };
    }
}
