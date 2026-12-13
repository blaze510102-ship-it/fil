package com.example.nearestcompass;

import com.mojang.datafixers.util.Pair;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LodestoneTrackerComponent;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.entry.RegistryEntryList;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.GlobalPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.Structure;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class NearestStructureCompassItem extends Item {
    private static final String KEY_STRUCTURE = "structure";

    public NearestStructureCompassItem(Settings settings) {
        super(settings);
    }

    /**
     * Right click: shows the current target, or searches if there is none.
     * Sneak + right click: skips the current target and searches the next one.
     */
    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (world.isClient || !(user instanceof ServerPlayerEntity player)) {
            return TypedActionResult.success(stack);
        }
        if (player.getItemCooldownManager().isCoolingDown(this)) {
            return TypedActionResult.fail(stack);
        }
        player.getItemCooldownManager().set(this, 20);

        ServerWorld serverWorld = player.getServerWorld();
        GlobalPos current = getTarget(stack, serverWorld);
        if (current != null && !player.isSneaking()) {
            player.sendMessage(Text.translatable("message.nearestcompass.tracking",
                    getStructureName(stack), Math.round(horizontalDistance(player, current.pos()))), true);
        } else {
            search(serverWorld, player, stack, current != null ? current.pos() : null);
        }
        return TypedActionResult.success(stack);
    }

    /** Detects arrival at the target and (optionally) moves on to the next structure. */
    @Override
    public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        if (world.isClient || world.getTime() % 10 != 0) return;
        if (!(entity instanceof ServerPlayerEntity player) || !(world instanceof ServerWorld serverWorld)) return;
        if (slot >= 9 && slot != 40) return; // only hotbar or offhand

        GlobalPos target = getTarget(stack, world);
        if (target == null) return;

        int radius = NearestCompassConfig.get().arrivalDistance;
        if (horizontalDistance(player, target.pos()) > radius) return;

        BlockPos visited = target.pos();
        String name = getStructureName(stack);
        clearTarget(stack);
        player.sendMessage(Text.translatable("message.nearestcompass.visited", name), false);

        if (NearestCompassConfig.get().autoNext) {
            search(serverWorld, player, stack, visited);
        }
    }

    private static void search(ServerWorld world, ServerPlayerEntity player, ItemStack stack, BlockPos avoid) {
        NearestCompassConfig config = NearestCompassConfig.get();

        // Every registered structure: vanilla, mods and datapacks.
        Registry<Structure> registry = world.getRegistryManager().get(RegistryKeys.STRUCTURE);
        List<RegistryEntry<Structure>> entries = new ArrayList<>();
        registry.streamEntries().forEach(ref -> {
            if (!config.isExcluded(ref.registryKey().getValue())) entries.add(ref);
        });

        // skipReferencedStructures = true: structures already located before are skipped,
        // which is how we move on to the "next" one.
        Pair<BlockPos, RegistryEntry<Structure>> result = null;
        if (!entries.isEmpty()) {
            result = world.getChunkManager().getChunkGenerator().locateStructure(
                    world, RegistryEntryList.of(entries), player.getBlockPos(),
                    config.searchRadiusChunks, true);
        }

        if (result == null || (avoid != null && result.getFirst().equals(avoid))) {
            clearTarget(stack);
            player.sendMessage(Text.translatable("message.nearestcompass.none"), true);
            return;
        }

        BlockPos pos = result.getFirst();
        String id = result.getSecond().getKey().map(k -> k.getValue().toString()).orElse("unknown");

        stack.set(DataComponentTypes.LODESTONE_TRACKER,
                new LodestoneTrackerComponent(Optional.of(GlobalPos.create(world.getRegistryKey(), pos)), false));
        NbtCompound nbt = new NbtCompound();
        nbt.putString(KEY_STRUCTURE, id);
        stack.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(nbt));

        player.sendMessage(Text.translatable("message.nearestcompass.found",
                id, Math.round(horizontalDistance(player, pos))), true);
    }

    private static GlobalPos getTarget(ItemStack stack, World world) {
        LodestoneTrackerComponent c = stack.get(DataComponentTypes.LODESTONE_TRACKER);
        if (c == null) return null;
        Optional<GlobalPos> t = c.target();
        if (t.isEmpty() || !t.get().dimension().equals(world.getRegistryKey())) return null;
        return t.get();
    }

    private static void clearTarget(ItemStack stack) {
        stack.remove(DataComponentTypes.LODESTONE_TRACKER);
        stack.remove(DataComponentTypes.CUSTOM_DATA);
    }

    private static String getStructureName(ItemStack stack) {
        NbtComponent data = stack.get(DataComponentTypes.CUSTOM_DATA);
        if (data == null) return "?";
        String s = data.copyNbt().getString(KEY_STRUCTURE);
        return s.isEmpty() ? "?" : s;
    }

    private static double horizontalDistance(PlayerEntity player, BlockPos pos) {
        double dx = player.getX() - (pos.getX() + 0.5);
        double dz = player.getZ() - (pos.getZ() + 0.5);
        return Math.sqrt(dx * dx + dz * dz);
    }
}
