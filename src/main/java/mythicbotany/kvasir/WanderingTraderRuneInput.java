package mythicbotany.kvasir;

import com.google.common.collect.ImmutableList;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import com.mojang.datafixers.util.Either;
import mythicbotany.MythicBotany;
import mythicbotany.rune.RuneRitualRecipe;
import mythicbotany.rune.SpecialRuneInput;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.crafting.DataComponentIngredient;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class WanderingTraderRuneInput extends SpecialRuneInput {

    public static final WanderingTraderRuneInput INSTANCE = new WanderingTraderRuneInput();

    private final ItemStack traderStack;

    private WanderingTraderRuneInput() {
        super(MythicBotany.getInstance().resource("wandering_trader"));
        this.traderStack = new ItemStack(Items.PLAYER_HEAD);
        PropertyMap propertyMap = new PropertyMap();
        propertyMap.put("textures", new Property("textures", "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvNWYxMzc5YTgyMjkwZDdhYmUxZWZhYWJiYzcwNzEwZmYyZWMwMmRkMzRhZGUzODZiYzAwYzkzMGM0NjFjZjkzMiJ9fX0="));
        this.traderStack.set(DataComponents.PROFILE, new ResolvableProfile(
                Optional.empty(),
                Optional.of(UUID.fromString("3358ddae-3a41-4ba0-bdfa-ee54b6c55cf5")),
                propertyMap
        ));
        this.traderStack.set(DataComponents.LORE, new ItemLore(List.of(
                Component.translatable("tooltip.mythicbotany.sacrifice_entity1").withStyle(ChatFormatting.RESET).withStyle(Style.EMPTY.withItalic(false)).withStyle(ChatFormatting.AQUA),
                Component.translatable("tooltip.mythicbotany.sacrifice_entity2").withStyle(ChatFormatting.RESET).withStyle(Style.EMPTY.withItalic(false)).withStyle(ChatFormatting.AQUA)
        )));
        this.traderStack.set(DataComponents.CUSTOM_NAME, Component.translatable("entity.minecraft.wandering_trader").withStyle(Style.EMPTY.withItalic(false)).withStyle(ChatFormatting.DARK_AQUA));
    }

    @Override
    public Either<MutableComponent, CompoundTag> apply(Level level, BlockPos pos, RuneRitualRecipe recipe) {
        Vec3 center = new Vec3(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        AABB aabb = new AABB(center, center).inflate(3);
        List<WanderingTrader> traders = level.getEntities(EntityType.WANDERING_TRADER, aabb, LivingEntity::isAlive);
        if (traders.isEmpty()) {
            return Either.left(Component.translatable("message.mythicbotany.ritual_no_trader"));
        }
        WanderingTrader trader = traders.get(0);
        if (trader.getVehicle() != null) {
            trader.stopRiding();
        }
        if (trader.isVehicle()) {
            trader.ejectPassengers();
        }
        CompoundTag traderData = trader.saveWithoutId(new CompoundTag());
        // Don't drop anything on death
        trader.lootTable = BuiltInLootTables.EMPTY;
        trader.kill();
        return Either.right(traderData);
    }

    @Override
    public void cancel(Level level, BlockPos pos, RuneRitualRecipe recipe, CompoundTag nbt) {
        WanderingTrader trader = new WanderingTrader(EntityType.WANDERING_TRADER, level);
        UUID uid = trader.getUUID();
        trader.load(nbt);
        trader.setPos(pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5);
        trader.setUUID(uid);
        level.addFreshEntity(trader);
    }

    @Override
    public List<Ingredient> getJeiInputItems() {
        return ImmutableList.of(DataComponentIngredient.of(true, this.traderStack));
    }
}
