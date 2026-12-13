package com.example.nearestcompass;

import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.item.ModelPredicateProviderRegistry;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LodestoneTrackerComponent;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.GlobalPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public class NearestCompassClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ModelPredicateProviderRegistry.register(
                NearestCompass.COMPASS,
                Identifier.of(NearestCompass.MOD_ID, "angle"),
                (stack, world, entity, seed) -> {
                    LodestoneTrackerComponent c = stack.get(DataComponentTypes.LODESTONE_TRACKER);
                    if (entity == null || world == null || c == null || c.target().isEmpty()) {
                        return spin();
                    }
                    GlobalPos target = c.target().get();
                    if (!target.dimension().equals(world.getRegistryKey())) {
                        return spin();
                    }
                    Vec3d t = Vec3d.ofCenter(target.pos());
                    double yaw = MathHelper.floorMod(entity.getYaw() / 360.0, 1.0);
                    double toTarget = Math.atan2(t.z - entity.getZ(), t.x - entity.getX()) / (Math.PI * 2);
                    return (float) MathHelper.floorMod(0.5 - (yaw - 0.25 - toTarget), 1.0);
                });
    }

    /** Needle spins when there is no target. */
    private static float spin() {
        return (float) ((System.currentTimeMillis() % 3000L) / 3000.0);
    }
}
