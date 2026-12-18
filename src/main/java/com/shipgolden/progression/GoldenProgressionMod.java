package com.shipgolden.progression;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class GoldenProgressionMod implements ModInitializer {
    public static final String MOD_ID = "golden_progression";

    private record TierSpec(String label, ItemStack stack, int speedAmp, int jumpAmp) {}

    private static final Map<UUID, Integer> PLAYER_TIERS = new ConcurrentHashMap<>();

    private static final List<TierSpec> TIERS = List.of(
        new TierSpec("Dirt", new ItemStack(Items.DIRT), 0, 0),
        new TierSpec("Wooden Spear (Starter)", new ItemStack(Items.WOODEN_SWORD), 0, 0),
        new TierSpec("Stone Spear", new ItemStack(Items.STONE_SWORD), 0, 0),
        new TierSpec("Bronze Mace", new ItemStack(Items.MACE), 0, 1),
        new TierSpec("Iron Spear", new ItemStack(Items.IRON_SWORD), 1, 1),
        new TierSpec("Diamond Mace", new ItemStack(Items.MACE), 1, 2),
        new TierSpec("Netherite Spear", new ItemStack(Items.NETHERITE_SWORD), 2, 2),
        new TierSpec("Rainbow Champion", rainbowStack(), 3, 3)
    );

    private static ItemStack rainbowStack() {
        ItemStack stack = new ItemStack(Items.MACE);
        stack.set(DataComponentTypes.CUSTOM_NAME, Text.literal("§dR§6a§ei§an§bb§9o§5w §6Mace"));
        return stack;
    }

    @Override
    public void onInitialize() {
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
            if (!(damageSource.getAttacker() instanceof ServerPlayerEntity player)) {
                return;
            }
            if (!(entity.getEntityWorld() instanceof ServerWorld world)) {
                return;
            }

            UUID id = player.getUuid();
            int current = PLAYER_TIERS.getOrDefault(id, 0);
            int next = Math.min(current + 1, TIERS.size() - 1);
            PLAYER_TIERS.put(id, next);

            TierSpec spec = TIERS.get(next);
            ItemStack reward = spec.stack().copy();
            reward.setCount(1);

            int slot = player.getInventory().getSelectedSlot();
            player.getInventory().setStack(slot, reward);
            player.getInventory().markDirty();

            if (spec.speedAmp() > 0) {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 20 * 30, spec.speedAmp() - 1, false, false));
            }
            if (spec.jumpAmp() > 0) {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.JUMP_BOOST, 20 * 30, spec.jumpAmp() - 1, false, false));
            }

            world.spawnParticles(
                next == TIERS.size() - 1 ? ParticleTypes.END_ROD : ParticleTypes.CRIT,
                player.getX(), player.getY() + 1.2, player.getZ(),
                next == TIERS.size() - 1 ? 60 : 25,
                0.5, 0.7, 0.5, 0.08
            );
            world.playSound(
                null, player.getBlockPos(),
                next == TIERS.size() - 1 ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.ENTITY_PLAYER_LEVELUP,
                SoundCategory.PLAYERS, 1.0f, 1.15f
            );

            player.sendMessage(Text.literal("§6[Golden] §eTier " + (next + 1) + "/" + TIERS.size() + ": §f" + spec.label()), true);
        });
    }
}
