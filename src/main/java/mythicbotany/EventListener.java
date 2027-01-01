package mythicbotany;

import mythicbotany.alfheim.Alfheim;
import mythicbotany.alfheim.teleporter.AlfheimPortalHandler;
import mythicbotany.alfheim.teleporter.AlfheimTeleporter;
import mythicbotany.alfheim.teleporter.TileReturnPortal;
import mythicbotany.config.MythicConfig;
import mythicbotany.misc.Andwari;
import mythicbotany.mjoellnir.BlockMjoellnir;
import mythicbotany.register.ModBlocks;
import mythicbotany.register.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.item.ItemExpireEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.SleepFinishedTimeEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import org.violetmoon.botania.api.mana.ManaItemHandler;
import org.violetmoon.botania.api.neoforge.recipe.ElvenPortalUpdateEvent;
import org.violetmoon.botania.common.block.entity.AlfheimPortalBlockEntity;
import org.violetmoon.botania.common.item.BotaniaItems;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

public class EventListener {

    @Nullable
    public static LivingEntity lightningImmuneEntity = null;

    @SubscribeEvent
    public void onDamage(LivingDamageEvent.Pre event) {
        if (!event.getEntity().level().isClientSide && event.getSource().getEntity() instanceof Player attacker) {
            ICuriosItemHandler curios = CuriosApi.getCuriosInventory(attacker).orElse(null);
            if (curios != null && curios.findFirstCurio(ModItems.fireRing).isPresent()) {
                if (event.getEntity().getRemainingFireTicks() <= 1) {
                    event.getEntity().igniteForSeconds(1);
                }
            }
            if (curios != null && curios.findFirstCurio(ModItems.iceRing).isPresent()) {
                if (!event.getEntity().hasEffect(MobEffects.MOVEMENT_SLOWDOWN)) {
                    event.getEntity().addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 99));
                }
            }
        }
    }

    @SubscribeEvent
    public void attackEntity(LivingIncomingDamageEvent event) {
        if (event.getSource().is(DamageTypeTags.IS_LIGHTNING) && event.getEntity() == lightningImmuneEntity) {
            event.setCanceled(true);
            return;
        }
        if (event.getSource().is(DamageTypeTags.IS_FIRE)) {
            ICuriosItemHandler curios = CuriosApi.getCuriosInventory(event.getEntity()).orElse(null);
            if (curios != null && curios.findFirstCurio(ModItems.fireRing).isPresent()) {
                event.setCanceled(true);
                return;
            }
        }
        if (event.getSource().is(DamageTypes.CRAMMING) || event.getSource().is(DamageTypes.IN_WALL) || event.getSource().is(DamageTypes.DRY_OUT)) {
            ICuriosItemHandler curios = CuriosApi.getCuriosInventory(event.getEntity()).orElse(null);
            if (curios != null && curios.findFirstCurio(ModItems.iceRing).isPresent()) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public void serverStopped(ServerStoppedEvent event) {
        lightningImmuneEntity = null;
    }

    @SubscribeEvent
    public void playerClone(PlayerEvent.Clone event) {
        MythicPlayerData.copy(event.getOriginal(), event.getEntity());
    }

    @SubscribeEvent
    public void placeBlock(BlockEvent.EntityPlaceEvent event) {
        if (!event.getLevel().isClientSide() && event.getPlacedBlock().getBlock() == Blocks.GOLD_BLOCK && event.getEntity() instanceof LivingEntity living && event.getLevel() instanceof ServerLevel serverLevel) {
            CuriosApi.getCuriosInventory(living).ifPresent(curios -> curios.findFirstCurio(ModItems.andwariRing).ifPresent(result -> {
                boolean hasMana = true;
                if (living instanceof Player player) {
                    hasMana = ManaItemHandler.instance().requestManaExact(result.stack(), player, 2000, true);
                }
                if (hasMana) {
                    if (!(living instanceof Player player && player.isCreative())) {
                        String id = result.slotContext().identifier();
                        int slot = result.slotContext().index();
                        ItemStack stack = result.stack();
                        stack.hurtAndBreak(1, serverLevel, living, brokenItem -> {
                            ICurioStacksHandler curio = curios.getCurios().get(id);
                            if (curio != null) {
                                curio.getStacks().setStackInSlot(slot, new ItemStack(ModItems.cursedAndwariRing));
                            }
                        });
                    }
                    ItemStack drop = Andwari.randomAndwariItem(event.getLevel().getRandom(), serverLevel.registryAccess());
                    living.spawnAtLocation(drop);
                }
            }));
        }
    }

    @SubscribeEvent
    public void pickupItem(ItemEntityPickupEvent.Pre event) {
        if (!event.getItemEntity().level().isClientSide) {
            if (event.getItemEntity().getItem().getItem() == ModBlocks.mjoellnir.asItem()) {
                if (!BlockMjoellnir.canHold(event.getPlayer())) {
                    event.setCanPickup(TriState.FALSE);
                }
            }
        }
    }

    @SubscribeEvent
    public void alfPortalUpdate(ElvenPortalUpdateEvent event) {
        BlockEntity portal = event.getPortalTile();
        if (event.isOpen() && portal.getLevel() != null && !portal.getLevel().isClientSide) {
            if (Alfheim.DIMENSION.equals(portal.getLevel().dimension())) {
                if (portal instanceof AlfheimPortalBlockEntity alfPortal) {
                    alfPortal.consumeMana(new ArrayList<>(), 0, true);
                }
            }
            if (Level.OVERWORLD.equals(portal.getLevel().dimension()) && AlfheimPortalHandler.shouldCheck(portal.getLevel())) {
                List<Player> playersInPortal = portal.getLevel().getEntitiesOfClass(Player.class, event.getAabb());
                for (Player player : playersInPortal) {
                    if (player instanceof ServerPlayer serverPlayer && MythicPlayerData.getData(player).getBoolean("KvasirKnowledge")) {
                        if (AlfheimPortalHandler.setInPortal(portal.getLevel(), player)) {
                            if (!AlfheimTeleporter.teleportToAlfheim(serverPlayer, portal.getBlockPos())) {
                                player.sendSystemMessage(Component.translatable("message.mythicbotany.alfheim_not_loaded"));
                            }
                        }
                    }
                }
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void itemDespawn(ItemExpireEvent event) {
        if (!event.getEntity().level().isClientSide && Alfheim.DIMENSION.equals(event.getEntity().level().dimension())) {
            if (event.getEntity().getItem().getItem() == BotaniaItems.PIXIE_DUST) {
                BlockPos pos = event.getEntity().blockPosition();
                if (TileReturnPortal.validPortal(event.getEntity().level(), pos)) {
                    event.getEntity().level().setBlock(pos, ModBlocks.returnPortal.defaultBlockState(), 3);
                    event.getEntity().remove(Entity.RemovalReason.DISCARDED);
                }
            }
        }
    }

    @SubscribeEvent
    public void playerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.tickCount % 4 == 1 && !player.level().isClientSide && Alfheim.DIMENSION.equals(player.level().dimension())) {
            if (MythicConfig.lockAlfheim && !MythicPlayerData.getData(player).getBoolean("KvasirKnowledge")) {
                player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0, true, false, true));
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void sleepFinished(SleepFinishedTimeEvent event) {
        if (event.getLevel() instanceof ServerLevel level && !level.isClientSide) {
            if (Alfheim.DIMENSION.equals(level.dimension())) {
                level.getServer().overworld().setDayTime(event.getNewTime());
            }
        }
    }
}
