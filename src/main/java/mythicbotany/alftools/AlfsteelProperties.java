package mythicbotany.alftools;

import net.minecraft.world.item.Item;
import org.violetmoon.botania.common.component.BotaniaDataComponents;
import org.violetmoon.botania.common.component.ManaRepair;

public class AlfsteelProperties {

    private AlfsteelProperties() {
    }

    /**
     * Botania prevents damage and repairs items in the inventory based on the mana repair component.
     */
    public static Item.Properties of(Item.Properties props, int maxDurability, int manaPerDamage) {
        return props.durability(maxDurability)
                .component(BotaniaDataComponents.MANA_REPAIR, new ManaRepair(manaPerDamage, 2 * manaPerDamage));
    }
}
