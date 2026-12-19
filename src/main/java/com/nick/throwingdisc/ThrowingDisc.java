package com.nick.throwingdisc;

import java.util.List;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

public class ThrowingDisc implements ModInitializer {
	public static final String MOD_ID = "throwing-disc";

	public static final Item COPPER_THROWING_DISC = registerDisc("copper_throwing_disc", 4.0F, 1.4F,
			new Item.Properties().stacksTo(1));
	public static final Item IRON_THROWING_DISC = registerDisc("iron_throwing_disc", 6.0F, 1.5F,
			new Item.Properties().stacksTo(1));
	public static final Item GOLDEN_THROWING_DISC = registerDisc("golden_throwing_disc", 5.0F, 1.9F,
			new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
	public static final Item DIAMOND_THROWING_DISC = registerDisc("diamond_throwing_disc", 8.0F, 1.6F,
			new Item.Properties().stacksTo(1).rarity(Rarity.RARE));
	public static final Item NETHERITE_THROWING_DISC = registerDisc("netherite_throwing_disc", 10.0F, 1.8F,
			new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());

	private static final ResourceKey<EntityType<?>> THROWN_DISC_KEY =
			ResourceKey.create(Registries.ENTITY_TYPE, id("thrown_disc"));

	public static final EntityType<ThrownDiscEntity> THROWN_DISC_ENTITY = Registry.register(
			BuiltInRegistries.ENTITY_TYPE,
			THROWN_DISC_KEY,
			EntityType.Builder.<ThrownDiscEntity>of(ThrownDiscEntity::new, MobCategory.MISC)
					.sized(0.5F, 0.2F)
					.clientTrackingRange(4)
					.updateInterval(2)
					.build(THROWN_DISC_KEY));

	private static final List<String> DISC_NAMES = List.of(
			"copper_throwing_disc",
			"iron_throwing_disc",
			"golden_throwing_disc",
			"diamond_throwing_disc",
			"netherite_throwing_disc");

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	private static Item registerDisc(String name, float damage, float speed, Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(name));
		return Registry.register(BuiltInRegistries.ITEM, key,
				new ThrowingDiscItem(properties.setId(key), damage, speed));
	}

	@Override
	public void onInitialize() {
		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT).register(entries -> {
			entries.accept(COPPER_THROWING_DISC);
			entries.accept(IRON_THROWING_DISC);
			entries.accept(GOLDEN_THROWING_DISC);
			entries.accept(DIAMOND_THROWING_DISC);
			entries.accept(NETHERITE_THROWING_DISC);
		});

		// Unlock all disc recipes when a player joins.
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			var keys = DISC_NAMES.stream()
					.map(name -> ResourceKey.create(Registries.RECIPE, id(name)))
					.toList();
			handler.getPlayer().awardRecipesByKey(keys);
		});
	}
}
