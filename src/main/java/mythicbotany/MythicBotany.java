package mythicbotany;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.client.model.HumanoidModel;
import org.violetmoon.botania.client.model.armor.ArmorModels;
import org.violetmoon.botania.common.handler.EquipmentHandler;
import org.violetmoon.botania.api.item.capability.CustomApothecaryColor;
import org.violetmoon.botania.api.item.capability.ManaDiscountArmor;
import org.violetmoon.botania.api.client.capability.WandHUD;
import org.violetmoon.botania.api.block.entity.Bound;
import org.violetmoon.botania.api.block.capabilities.WandBindable;
import org.violetmoon.botania.api.block.capabilities.Wandable;
import org.violetmoon.botania.api.mana.capability.ManaSparkAttachable;
import org.violetmoon.botania.api.mana.ManaReceiver;
import org.violetmoon.botania.api.neoforge.BotaniaNeoForgeCapabilities;
import mythicbotany.functionalflora.base.FunctionalFlowerBase;
import mythicbotany.alfheim.teleporter.AlfheimPortalClientHandler;
import mythicbotany.alfheim.teleporter.AlfheimPortalHandler;
import mythicbotany.alfheim.worldgen.placement.AlfheimGroundModifier;
import mythicbotany.alftools.GreatestManaRing;
import mythicbotany.config.ClientConfig;
import mythicbotany.config.MythicConfig;
import mythicbotany.functionalflora.base.BlockFunctionalFlower;
import mythicbotany.kvasir.WanderingTraderRuneInput;
import mythicbotany.loot.AlfsteelDisposeModifier;
import mythicbotany.loot.FimbultyrModifier;
import mythicbotany.mjoellnir.MjoellnirRuneOutput;
import mythicbotany.network.MythicNetwork;
import mythicbotany.patchouli.PageRitualInfo;
import mythicbotany.patchouli.PageRitualPattern;
import mythicbotany.pylon.PylonRepairables;
import mythicbotany.pylon.RenderAlfsteelPylon;
import mythicbotany.register.ModBlocks;
import mythicbotany.register.ModEntities;
import mythicbotany.register.ModItems;
import mythicbotany.rune.RuneRitualRecipe;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.moddingx.libx.datapack.DynamicPacks;
import org.moddingx.libx.mod.ModXRegistration;
import org.moddingx.libx.registration.RegistrationBuilder;
import org.moddingx.libx.render.ItemStackRenderer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import vazkii.patchouli.client.book.ClientBookRegistry;
import org.violetmoon.botania.neoforge.integration.curios.CurioIntegration;

import javax.annotation.Nonnull;
import java.util.List;

@Mod("mythicbotany")
public final class MythicBotany extends ModXRegistration {

    public static final Logger logger = LoggerFactory.getLogger("mythicbotany");

    private static MythicBotany instance;
    private static MythicNetwork network;
    private static MythicTab creativeTab;

    public MythicBotany(IEventBus modBus, ModContainer modContainer) {
        instance = this;
        network = new MythicNetwork(this);
        creativeTab = new MythicTab(this);

        modContainer.registerConfig(ModConfig.Type.CLIENT, ClientConfig.CLIENT_CONFIG);

        modBus.addListener(this::registerMisc);
        modBus.addListener(this::registerCapabilities);
        modBus.addListener(ModEntities::createAttributes);
        modBus.addListener(ModEntities::createSpawnPlacement);

        NeoForge.EVENT_BUS.addListener(this::serverStart);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, this::datapacksReloaded);
        NeoForge.EVENT_BUS.register(new EventListener());
        NeoForge.EVENT_BUS.addListener(AlfheimPortalHandler::serverStarted);
        NeoForge.EVENT_BUS.addListener(AlfheimPortalHandler::serverStopped);
        NeoForge.EVENT_BUS.addListener(AlfheimPortalHandler::playerLoggedOut);
        NeoForge.EVENT_BUS.addListener(AlfheimPortalHandler::playerClone);
        NeoForge.EVENT_BUS.addListener(AlfheimPortalHandler::endTick);

        if (FMLEnvironment.dist == Dist.CLIENT) {
            ClientOnly.init(modBus);
        }

        if (MythicConfig.addExtraRingSlot) {
            DynamicPacks.DATA_PACKS.enablePack(this.modid, "curios");
        }
    }

    @Nonnull
    public static MythicBotany getInstance() {
        return instance;
    }

    @Nonnull
    public static MythicNetwork getNetwork() {
        return network;
    }

    @Nonnull
    public static MythicTab getCreativeTab() {
        return creativeTab;
    }

    @Override
    protected void initRegistration(RegistrationBuilder builder) {
        //
    }

    private void registerMisc(RegisterEvent event) {
        event.register(Registries.PLACEMENT_MODIFIER_TYPE, this.resource("alfheim_ground"), () -> AlfheimGroundModifier.TYPE);
        event.register(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, this.resource("dispose"), () -> AlfsteelDisposeModifier.CODEC);
        event.register(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, this.resource("fimbultyr"), () -> FimbultyrModifier.CODEC);
    }

    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        // Mana Infuser
        event.registerBlockEntity(BotaniaNeoForgeCapabilities.getBlockApiLookupById(ManaReceiver.LOOKUP), ModBlocks.manaInfuser.getBlockEntityType(), (be, dir) -> be);
        event.registerBlockEntity(BotaniaNeoForgeCapabilities.getBlockApiLookupById(ManaSparkAttachable.LOOKUP), ModBlocks.manaInfuser.getBlockEntityType(), (be, dir) -> be);

        // Mana Collector
        event.registerBlockEntity(BotaniaNeoForgeCapabilities.getBlockApiLookupById(ManaReceiver.LOOKUP), ModBlocks.manaCollector.getBlockEntityType(), (be, dir) -> be);
        event.registerBlockEntity(BotaniaNeoForgeCapabilities.getBlockApiLookupById(ManaSparkAttachable.LOOKUP), ModBlocks.manaCollector.getBlockEntityType(), (be, dir) -> be);
        event.registerBlockEntity(BotaniaNeoForgeCapabilities.getBlockApiLookupById(Wandable.LOOKUP), ModBlocks.manaCollector.getBlockEntityType(), (be, ctx) -> be);

        // Alfsteel Pylon
        event.registerBlockEntity(BotaniaNeoForgeCapabilities.getBlockApiLookupById(ManaReceiver.LOOKUP), ModBlocks.alfsteelPylon.getBlockEntityType(), (be, dir) -> be);
        event.registerBlockEntity(BotaniaNeoForgeCapabilities.getBlockApiLookupById(Wandable.LOOKUP), ModBlocks.alfsteelPylon.getBlockEntityType(), (be, ctx) -> be);

        // Yggdrasil Branch
        event.registerBlockEntity(BotaniaNeoForgeCapabilities.getBlockApiLookupById(ManaReceiver.LOOKUP), ModBlocks.yggdrasilBranch.getBlockEntityType(), (be, dir) -> be);
        event.registerBlockEntity(BotaniaNeoForgeCapabilities.getBlockApiLookupById(Wandable.LOOKUP), ModBlocks.yggdrasilBranch.getBlockEntityType(), (be, ctx) -> be);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlocks.yggdrasilBranch.getBlockEntityType(), (be, dir) -> be.getInventory());

        // Rune Holders
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlocks.runeHolder.getBlockEntityType(), (be, dir) -> be.getInventory());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlocks.centralRuneHolder.getBlockEntityType(), (be, dir) -> be.getInventory());

        // Functional & Generating Flowers (normal + floating)
        List<BlockFunctionalFlower<?>> flowers = List.of(
                ModBlocks.exoblaze, ModBlocks.witherAconite, ModBlocks.aquapanthus,
                ModBlocks.hellebore, ModBlocks.raindeletia, ModBlocks.feysythia, ModBlocks.petrunia
        );
        for (BlockFunctionalFlower<?> flower : flowers) {
            event.registerBlockEntity(BotaniaNeoForgeCapabilities.getBlockApiLookupById(Wandable.LOOKUP), flower.getBlockEntityType(), (be, ctx) -> be);
            event.registerBlockEntity(BotaniaNeoForgeCapabilities.getBlockApiLookupById(Wandable.LOOKUP), flower.getFloatingBlock().getBlockEntityType(), (be, ctx) -> be);
            for (BlockEntityType<? extends FunctionalFlowerBase> type : List.of(flower.getBlockEntityType(), flower.getFloatingBlock().getBlockEntityType())) {
                event.registerBlockEntity(BotaniaNeoForgeCapabilities.getBlockApiLookupById(WandBindable.LOOKUP), type, (be, ctx) -> be);
                event.registerBlockEntity(BotaniaNeoForgeCapabilities.getBlockApiLookupById(Bound.LOOKUP), type, (be, ctx) -> be);
            }
        }

        // Client Wand HUD Capabilities
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ClientOnly.registerHudCapabilities(event, flowers);
        }

        // Item Capabilities (mana items are handled by Botania itself based on the max mana component)
        event.registerItem(BotaniaNeoForgeCapabilities.getItemApiLookupById(ManaDiscountArmor.LOOKUP), (stack, ctx) -> (ManaDiscountArmor) stack.getItem(), ModItems.alfsteelHelmet);
        event.registerItem(BotaniaNeoForgeCapabilities.getItemApiLookupById(CustomApothecaryColor.LOOKUP), (stack, ctx) -> (CustomApothecaryColor) stack.getItem(),
                ModItems.asgardRune, ModItems.vanaheimRune, ModItems.alfheimRune, ModItems.midgardRune, ModItems.joetunheimRune,
                ModItems.muspelheimRune, ModItems.niflheimRune, ModItems.nidavellirRune, ModItems.helheimRune);

        // Curios Item Capabilities for MythicBotany Baubles
        if (EquipmentHandler.instance instanceof CurioIntegration curios) {
            curios.initCapability(event,
                    ModItems.manaRingGreatest,
                    ModItems.auraRingGreatest,
                    ModItems.fireRing,
                    ModItems.iceRing,
                    ModItems.andwariRing,
                    ModItems.cursedAndwariRing
            );
        }
    }

    @Override
    protected void setup(final FMLCommonSetupEvent event) {
        logger.info("Loading MythicBotany");

        event.enqueueWork(() -> {
            PylonRepairables.register(new PylonRepairables.ItemPylonRepairable(), PylonRepairables.PRIORITY_ITEM_WITH_INTERFACE);
            PylonRepairables.register(new PylonRepairables.MendingPylonRepairable(), PylonRepairables.PRIORITY_MENDING);

            RuneRitualRecipe.registerSpecialInput(WanderingTraderRuneInput.INSTANCE);
            RuneRitualRecipe.registerSpecialOutput(MjoellnirRuneOutput.INSTANCE);
        });
    }

    @Override
    protected void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ClientOnly.clientSetup(this.modid));
    }

    public void serverStart(ServerStartingEvent event) {
        RecipeRemover.removeRecipes(event.getServer().getRecipeManager());
    }

    public void datapacksReloaded(OnDatapackSyncEvent event) {
        if (event.getPlayer() == null) {
            RecipeRemover.removeRecipes(event.getPlayerList().getServer().getRecipeManager());
        }
    }

    private static final class ClientOnly {
        static void init(IEventBus modBus) {
            NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, AlfheimPortalClientHandler::renderGameOverlay);
            NeoForge.EVENT_BUS.addListener(AlfheimPortalClientHandler::clientLoggedOut);
            modBus.addListener(ClientOnly::registerClientExtensions);
        }

        static void clientSetup(String modid) {
            ModEntities.clientSetup();
            ClientBookRegistry.INSTANCE.pageTypes.put(ResourceLocation.fromNamespaceAndPath(modid, "ritual_pattern"), PageRitualPattern.class);
            ClientBookRegistry.INSTANCE.pageTypes.put(ResourceLocation.fromNamespaceAndPath(modid, "ritual_info"), PageRitualInfo.class);
        }

        static void registerClientExtensions(RegisterClientExtensionsEvent event) {
            event.registerItem(new IClientItemExtensions() {
                private BlockEntityWithoutLevelRenderer renderer;

                @Nonnull
                @Override
                public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                    if (this.renderer == null) {
                        this.renderer = new RenderAlfsteelPylon.ItemRenderer();
                    }
                    return this.renderer;
                }
            }, ModBlocks.alfsteelPylon.asItem());

            event.registerItem(ItemStackRenderer.createProperties(), ModBlocks.yggdrasilBranch.asItem());

            // Botania only registers its armor models for its own items
            event.registerItem(new IClientItemExtensions() {
                @Nonnull
                @Override
                public HumanoidModel<?> getHumanoidArmorModel(@Nonnull LivingEntity living, @Nonnull ItemStack stack, @Nonnull EquipmentSlot slot, @Nonnull HumanoidModel<?> defaultModel) {
                    HumanoidModel<?> model = ArmorModels.get(stack);
                    return model == null ? defaultModel : model;
                }
            }, ModItems.alfsteelHelmet, ModItems.alfsteelChestplate, ModItems.alfsteelLeggings, ModItems.alfsteelBoots);
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        static void registerHudCapabilities(RegisterCapabilitiesEvent event, List<BlockFunctionalFlower<?>> flowers) {
            event.registerBlockEntity(BotaniaNeoForgeCapabilities.getBlockApiLookupById(WandHUD.BLOCK_LOOKUP), ModBlocks.manaCollector.getBlockEntityType(), (be, ctx) -> be);
            event.registerBlockEntity(BotaniaNeoForgeCapabilities.getBlockApiLookupById(WandHUD.BLOCK_LOOKUP), ModBlocks.alfsteelPylon.getBlockEntityType(), (be, ctx) -> be);
            event.registerBlockEntity(BotaniaNeoForgeCapabilities.getBlockApiLookupById(WandHUD.BLOCK_LOOKUP), ModBlocks.yggdrasilBranch.getBlockEntityType(), (be, ctx) -> be);
            for (BlockFunctionalFlower<?> flower : flowers) {
                event.registerBlockEntity(BotaniaNeoForgeCapabilities.getBlockApiLookupById(WandHUD.BLOCK_LOOKUP), (BlockEntityType) flower.getBlockEntityType(), (be, ctx) -> (WandHUD) be);
                event.registerBlockEntity(BotaniaNeoForgeCapabilities.getBlockApiLookupById(WandHUD.BLOCK_LOOKUP), (BlockEntityType) flower.getFloatingBlock().getBlockEntityType(), (be, ctx) -> (WandHUD) be);
            }
        }
    }
}
