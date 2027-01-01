package mythicbotany.register;

import mythicbotany.MythicBotany;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

public class ModEnchantments {

    public static final ResourceKey<Enchantment> HAMMER_MOBILITY = ResourceKey.create(Registries.ENCHANTMENT, MythicBotany.getInstance().resource("hammer_mobility"));

    public static int getLevel(ItemStack stack, ResourceKey<Enchantment> key) {
        ItemEnchantments enchantments = stack.getTagEnchantments();
        for (Holder<Enchantment> holder : enchantments.keySet()) {
            if (holder.is(key)) {
                return enchantments.getLevel(holder);
            }
        }
        return 0;
    }
}
