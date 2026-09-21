/*
 * Copyright (c) 2026 macuguita
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND,
 * EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF
 * MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT.
 * IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM,
 * DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR
 * OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE
 * OR OTHER DEALINGS IN THE SOFTWARE.
 */

package com.macuguita.spanishdelight.datagen.provider;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

import com.macuguita.spanishdelight.reg.SDBlocks;
import com.macuguita.spanishdelight.reg.SDItems;

import net.minecraft.advancements.predicates.StatePropertiesPredicate;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.ApplyBonusCount;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.MatchBlock;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;

public class SDLootTableProvider extends FabricBlockLootSubProvider {

	private final CompletableFuture<HolderLookup.Provider> lookup;
	private HolderLookup.Provider registries;

	public SDLootTableProvider(FabricPackOutput dataOutput, CompletableFuture<HolderLookup.Provider> registryLookup) {
		super(dataOutput, registryLookup);
		this.lookup = registryLookup;
	}

	@Override
	public void generate() {
		try {
			this.registries = lookup.get();
		} catch (InterruptedException | ExecutionException e) {
			throw new RuntimeException(e);
		}
		HolderLookup.RegistryLookup<Enchantment> enchantmentLookup = this.registries.lookupOrThrow(Registries.ENCHANTMENT);
		add(SDBlocks.WILD_GARLIC, block -> wildCropDrops(block, SDItems.GARLIC, enchantmentLookup));
		add(SDBlocks.WILD_RED_PEPPER, block -> wildCropDrops(block, SDItems.RED_PEPPER, enchantmentLookup));
		add(SDBlocks.WILD_GREEN_PEPPER, block -> wildCropDrops(block, SDItems.GREEN_PEPPER, enchantmentLookup));

		add(SDBlocks.GREEN_BEAN_CROP, block -> createSeedlessCropDrops(block, SDItems.GREEN_BEAN, enchantmentLookup));
	}

	public LootTable.Builder wildCropDrops(Block drop, Item item, HolderLookup.RegistryLookup<Enchantment> impl) {
		return this.createSilkTouchDispatchTable(
				drop,
				this.applyExplosionDecay(
						drop,
						LootItem.lootTableItem(item)
								.apply(SetItemCountFunction.setCount(ContextIntProviders.between(1, 5)))
								.apply(ApplyBonusCount.addOreBonusCount(impl.getOrThrow(Enchantments.FORTUNE)))
				)
		);
	}

	protected LootTable.Builder createSeedlessCropDrops(Block block, Item cropItem, HolderLookup.RegistryLookup<Enchantment> registryLookup) {
		LootItemCondition.Builder maxAgeCondition = hasBlockStateProperties(block, StatePropertiesPredicate.Builder.properties().hasProperty(CropBlock.AGE, CropBlock.MAX_AGE));
		return this.applyExplosionDecay(block, LootTable.lootTable()
				.withPool(LootPool.lootPool()
						.add(LootItem.lootTableItem(cropItem)))
				.withPool(LootPool.lootPool()
						.when(maxAgeCondition)
						.add(LootItem.lootTableItem(cropItem)
								.apply(ApplyBonusCount.addBonusBinomialDistributionCount(registryLookup.getOrThrow(Enchantments.FORTUNE), 0.5714286F, 3)))));
	}

	private LootItemCondition.Builder hasBlockStateProperties(Block block, StatePropertiesPredicate.Builder builder) {
		return MatchBlock.blockMatches(registries.lookupOrThrow(Registries.BLOCK), block, builder);
	}
}
