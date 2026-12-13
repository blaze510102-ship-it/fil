package com.example.nearestcompass;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public class NearestCompass implements ModInitializer {
    public static final String MOD_ID = "nearestcompass";

    public static final Item COMPASS = Registry.register(
            Registries.ITEM,
            Identifier.of(MOD_ID, "nearest_structure_compass"),
            new NearestStructureCompassItem(new Item.Settings().maxCount(1)));

    @Override
    public void onInitialize() {
        NearestCompassConfig.load();
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(entries -> entries.add(COMPASS));
    }
}
