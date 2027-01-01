package mythicbotany.test;

import mythicbotany.functionalflora.Exoblaze;
import mythicbotany.functionalflora.base.FunctionalFlowerBase;
import mythicbotany.infuser.TileManaInfuser;
import mythicbotany.register.ModBlocks;
import mythicbotany.register.ModItems;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.violetmoon.botania.api.block.capabilities.WandBindable;
import org.violetmoon.botania.api.block.capabilities.Wandable;
import org.violetmoon.botania.api.item.capability.ManaDiscountArmor;
import org.violetmoon.botania.api.item.capability.ManaItem;
import org.violetmoon.botania.api.mana.ManaPool;
import org.violetmoon.botania.api.mana.ManaReceiver;
import org.violetmoon.botania.common.block.BotaniaBlocks;

import java.io.BufferedReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

@GameTestHolder("mythicbotany")
@PrefixGameTestTemplate(false)
public class MythicGameTests {

    private static final String FLOOR = "gametest_floor";
    private static final BlockPos CENTER = new BlockPos(4, 2, 4);

    @GameTest(template = FLOOR)
    public static void allRecipesLoad(GameTestHelper helper) throws Exception {
        // One of the two gaia pylon recipes is always removed depending on the config
        Set<String> exceptions = Set.of("gaia_pylon");
        FileToIdConverter converter = FileToIdConverter.json("recipe");
        List<ResourceLocation> missing = new ArrayList<>();
        for (var entry : converter.listMatchingResources(helper.getLevel().getServer().getResourceManager()).entrySet()) {
            ResourceLocation id = converter.fileToId(entry.getKey());
            if (!id.getNamespace().equals("mythicbotany") || exceptions.contains(id.getPath())) continue;
            try (BufferedReader reader = entry.getValue().openAsReader()) {
                if (reader.lines().anyMatch(line -> line.contains("neoforge:conditions"))) continue;
            }
            if (helper.getLevel().getRecipeManager().byKey(id).isEmpty()) missing.add(id);
        }
        helper.assertTrue(missing.isEmpty(), "Recipes failed to load: " + missing);
        helper.succeed();
    }

    /**
     * Also covers Botania and ExtraBotany if they are present, as all three share our Ukrainian translation.
     */
    @GameTest(template = FLOOR)
    public static void everythingHasNames(GameTestHelper helper) throws Exception {
        List<String> missing = new ArrayList<>();
        for (String mod : List.of("botania", "extrabotany", "mythicbotany")) {
            if (!ModList.get().isLoaded(mod)) continue;
            Set<String> keys = new TreeSet<>();
            BuiltInRegistries.ITEM.entrySet().stream().filter(e -> isFrom(e, mod)).forEach(e -> keys.add(e.getValue().getDescriptionId(new ItemStack(e.getValue()))));
            BuiltInRegistries.BLOCK.entrySet().stream().filter(e -> isFrom(e, mod)).forEach(e -> keys.add(e.getValue().getDescriptionId()));
            BuiltInRegistries.MOB_EFFECT.entrySet().stream().filter(e -> isFrom(e, mod)).forEach(e -> keys.add(e.getValue().getDescriptionId()));
            BuiltInRegistries.ENTITY_TYPE.entrySet().stream().filter(e -> isFrom(e, mod)).forEach(e -> keys.add(e.getValue().getDescriptionId()));
            var registries = helper.getLevel().registryAccess();
            registries.registryOrThrow(Registries.ENCHANTMENT).entrySet().stream().filter(e -> isFrom(e, mod)).forEach(e -> addKey(keys, e.getValue().description()));
            registries.registryOrThrow(Registries.JUKEBOX_SONG).entrySet().stream().filter(e -> isFrom(e, mod)).forEach(e -> addKey(keys, e.getValue().description()));
            registries.registryOrThrow(Registries.BIOME).entrySet().stream().filter(e -> isFrom(e, mod)).forEach(e -> keys.add(e.getKey().location().toLanguageKey("biome")));
            for (AdvancementHolder advancement : helper.getLevel().getServer().getAdvancements().getAllAdvancements()) {
                if (advancement.id().getNamespace().equals(mod)) {
                    advancement.value().display().ifPresent(display -> {
                        addKey(keys, display.getTitle());
                        addKey(keys, display.getDescription());
                    });
                }
            }
            for (String language : List.of("en_us", "uk_ua")) {
                Path path = ModList.get().getModFileById(mod).getFile().findResource("assets", mod, "lang", language + ".json");
                JsonObject names = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
                keys.stream().filter(key -> !names.has(key) && !Language.getInstance().has(key)).forEach(key -> missing.add(language + ": " + key));
                if (language.equals("uk_ua")) {
                    keys.stream().filter(key -> !names.has(key) && key.contains(mod)).forEach(key -> missing.add(language + ": " + key));
                }
            }
        }
        helper.assertTrue(missing.isEmpty(), "Missing translations: " + new TreeSet<>(missing));
        helper.succeed();
    }

    private static boolean isFrom(Map.Entry<? extends ResourceKey<?>, ?> entry, String mod) {
        return entry.getKey().location().getNamespace().equals(mod);
    }

    private static void addKey(Set<String> keys, Component component) {
        if (component.getContents() instanceof TranslatableContents contents) keys.add(contents.getKey());
    }

    @GameTest(template = FLOOR)
    public static void itemCapabilities(GameTestHelper helper) {
        ManaItem ring = ManaItem.LOOKUP.find(new ItemStack(ModItems.manaRingGreatest));
        helper.assertTrue(ring != null && ring.getMaxMana() == 4000000, "Mana ring has wrong capacity");
        helper.assertTrue(ManaItem.LOOKUP.find(new ItemStack(ModItems.alfsteelPick)) != null, "Pickaxe can't hold mana");
        helper.assertTrue(ManaDiscountArmor.LOOKUP.find(new ItemStack(ModItems.alfsteelHelmet)) != null, "Helmet gives no mana discount");
        for (Item item : List.of(ModItems.alfsteelSword, ModItems.alfsteelAxe, ModItems.alfsteelPick, ModItems.alfsteelBoots)) {
            helper.assertTrue(!new ItemStack(item).getAttributeModifiers().modifiers().isEmpty(), item + " has no attributes");
        }
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void flowerCanBeBound(GameTestHelper helper) {
        helper.setBlock(CENTER, ModBlocks.exoblaze);
        BlockPos poolPos = CENTER.east(2);
        helper.setBlock(poolPos, BotaniaBlocks.MANA_POOL);
        WandBindable bindable = WandBindable.LOOKUP.find(helper.getLevel(), helper.absolutePos(CENTER), Direction.UP);
        helper.assertTrue(bindable != null, "Flower is not bindable");
        helper.assertTrue(Wandable.LOOKUP.find(helper.getLevel(), helper.absolutePos(CENTER), Direction.UP) != null, "Flower is not wandable");
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertTrue(bindable.bindTo(player, ItemStack.EMPTY, helper.absolutePos(poolPos), Direction.UP), "Flower did not bind");
        FunctionalFlowerBase flower = helper.getBlockEntity(CENTER);
        helper.assertTrue(helper.absolutePos(poolPos).equals(flower.getBinding()), "Flower has wrong binding");
        helper.succeed();
    }

    /**
     * The flower sleeps while the pool is empty, and again while there's no brewing stand.
     */
    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void functionalFlowerWakesUp(GameTestHelper helper) {
        helper.setBlock(CENTER, ModBlocks.exoblaze);
        BlockPos poolPos = CENTER.east(2);
        BlockPos standPos = CENTER.west(2);
        helper.setBlock(poolPos, BotaniaBlocks.MANA_POOL);
        helper.runAfterDelay(50, () -> ((ManaPool) helper.getBlockEntity(poolPos)).receiveMana(1000));
        helper.runAfterDelay(60, () -> {
            Exoblaze flower = helper.getBlockEntity(CENTER);
            helper.assertTrue(flower.getCurrentMana() > 0, "Flower did not wake up when the pool got mana");
        });
        helper.runAfterDelay(80, () -> helper.setBlock(standPos, Blocks.BREWING_STAND));
        helper.runAfterDelay(110, () -> {
            BrewingStandBlockEntity stand = helper.getBlockEntity(standPos);
            helper.assertTrue(stand.fuel > 0, "Flower did not wake up when a brewing stand was placed");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void generatingFlowerWakesUp(GameTestHelper helper) {
        helper.setBlock(CENTER, ModBlocks.witherAconite);
        BlockPos collectorPos = CENTER.east(2);
        helper.setBlock(collectorPos, ModBlocks.manaCollector);
        helper.runAfterDelay(50, () -> spawn(helper, new ItemStack(Items.NETHER_STAR), CENTER));
        helper.runAfterDelay(80, () -> {
            ManaReceiver collector = ManaReceiver.LOOKUP.find(helper.getLevel(), helper.absolutePos(collectorPos), null);
            helper.assertTrue(collector != null && collector.getCurrentMana() > 0, "No mana was generated");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void infuserCreatesAlfsteel(GameTestHelper helper) {
        BlockPos infuserPos = CENTER.above();
        helper.setBlock(infuserPos, ModBlocks.manaInfuser);
        // the infuser is asleep without a platform by now
        helper.runAfterDelay(30, () -> {
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    helper.setBlock(CENTER.offset(x, 0, z), (x + z) % 2 == 0 ? BotaniaBlocks.SHIMMERROCK : Blocks.GOLD_BLOCK);
                }
            }
        });
        helper.runAfterDelay(50, () -> {
            for (ResourceLocation id : List.of(
                    ResourceLocation.fromNamespaceAndPath("botania", "elementium_ingot"),
                    ResourceLocation.fromNamespaceAndPath("botania", "dragonstone"),
                    ResourceLocation.fromNamespaceAndPath("botania", "pixie_dust"))) {
                spawn(helper, new ItemStack(BuiltInRegistries.ITEM.get(id)), infuserPos);
            }
        });
        helper.runAfterDelay(60, () -> {
            TileManaInfuser infuser = helper.getBlockEntity(infuserPos);
            helper.assertTrue(infuser.getAvailableSpaceForMana() > 0, "Infuser did not start");
            infuser.receiveMana(infuser.getAvailableSpaceForMana());
        });
        helper.runAfterDelay(70, () -> {
            helper.assertItemEntityPresent(ModItems.alfsteelIngot, infuserPos, 2);
            helper.succeed();
        });
    }

    private static void spawn(GameTestHelper helper, ItemStack stack, BlockPos pos) {
        BlockPos abs = helper.absolutePos(pos);
        ItemEntity entity = new ItemEntity(helper.getLevel(), abs.getX() + 0.5, abs.getY() + 0.3, abs.getZ() + 0.5, stack, 0, 0, 0);
        helper.getLevel().addFreshEntity(entity);
    }
}
