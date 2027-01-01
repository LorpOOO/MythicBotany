package mythicbotany.alftools;

import net.minecraft.util.Unit;
import org.violetmoon.botania.common.component.BotaniaDataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.moddingx.libx.creativetab.CreativeTabItemProvider;
import org.violetmoon.botania.common.item.equipment.bauble.BandOfManaItem;

import java.util.stream.Stream;

public class GreatestManaRing extends BandOfManaItem implements CreativeTabItemProvider {

    private static final int MAX_MANA = 4000000;

    public GreatestManaRing(Properties props) {
        super(props
                .component(BotaniaDataComponents.MAX_MANA, MAX_MANA)
                .component(BotaniaDataComponents.CAN_PROVIDE_MANA_TO_ITEMS, Unit.INSTANCE)
                .component(BotaniaDataComponents.CAN_DRAIN_MANA_TO_POOL, Unit.INSTANCE)
                .component(BotaniaDataComponents.CAN_ACCEPT_MANA_FROM_ITEMS, Unit.INSTANCE)
                .component(BotaniaDataComponents.CAN_RECEIVE_MANA_FROM_POOL, Unit.INSTANCE));
    }

    @Override
    public int getEntityLifespan(ItemStack itemStack, Level level) {
        return Integer.MAX_VALUE;
    }

    @Override
    public Stream<ItemStack> makeCreativeTabStacks() {
        ItemStack full = new ItemStack(this);
        setMana(full, MAX_MANA);
        return Stream.of(new ItemStack(this), full);
    }
}
