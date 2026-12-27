package com.goodcontent.dtmalum.gametest;

import com.goodcontent.dtmalum.BlightLocusBootstrap;
import com.goodcontent.dtmalum.Dtmalum;
import com.ferreusveritas.dynamictrees.api.worldgen.BiomePropertySelectors;
import com.ferreusveritas.dynamictrees.api.worldgen.FeatureCanceller;
import com.ferreusveritas.dynamictrees.tree.species.Species;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraftforge.event.RegisterGameTestsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder(Dtmalum.MODID)
@PrefixGameTestTemplate(false)
@Mod.EventBusSubscriber(modid = Dtmalum.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class DtmalumGameTests {
    private DtmalumGameTests() {
    }

    @SubscribeEvent
    public static void register(final RegisterGameTestsEvent event) {
        event.register(DtmalumGameTests.class);
    }

    @GameTest(templateNamespace = "minecraft", template = "empty", batch = "dtmalum_resources", timeoutTicks = 80)
    public static void dynamicRunewoodResourcesLoad(final GameTestHelper helper) {
        assertDynamicTree(helper, "runewood", "malum:runewood_sapling");
        assertDynamicTree(helper, "azure_runewood", "malum:azure_runewood_sapling");
        assertBlightSkipsRoof(helper);
        helper.succeed();
    }

    @GameTest(templateNamespace = "minecraft", template = "empty", batch = "dtmalum_replacement", timeoutTicks = 80)
    public static void malumStaticTreeFeaturesAreCancelledForReplacement(final GameTestHelper helper) {
        assertCancels(helper, "malum:runewood_tree");
        assertCancels(helper, "malum:azure_runewood_tree");
        assertDoesNotCancel(helper, "malum:soulwood_tree");
        helper.succeed();
    }

    private static void assertBlightSkipsRoof(GameTestHelper helper) {
        var level = helper.getLevel();
        var chunk = level.getChunkAt(helper.absolutePos(BlockPos.ZERO));
        int x = chunk.getPos().getMinBlockX() + 8, z = chunk.getPos().getMinBlockZ() + 8;
        var surface = new BlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) + 4, z);
        var original = level.getBlockState(surface);
        try {
            level.setBlockAndUpdate(surface, Blocks.STONE_BRICKS.defaultBlockState());
            BlockPos selected = BlightLocusBootstrap.findEligibleBase(level, chunk);
            helper.assertTrue(selected != null && !surface.equals(selected), "opaque masonry roof must not claim a blight locus; use nearby terrain");
            level.setBlockAndUpdate(surface, Blocks.GRASS_BLOCK.defaultBlockState());
            helper.assertTrue(surface.equals(BlightLocusBootstrap.findEligibleBase(level, chunk)),
                    "same solid surface with an eligible substrate remains the first candidate");
        } finally { level.setBlockAndUpdate(surface, original); }
    }

    private static void assertDynamicTree(final GameTestHelper helper, final String tree, final String primitiveSapling) {
        Species species = Species.REGISTRY.get(Dtmalum.location(tree));
        helper.assertTrue(species.isValid(), "species should load: " + tree);
        helper.assertTrue(species.getFamily().isValid(), "family should load for " + tree);
        helper.assertTrue(species.getLeavesProperties().isValid(), "leaves properties should load for " + tree);
        helper.assertTrue(species.getPrimitiveLeaves().isPresent(), "primitive leaves should resolve for " + tree);
        helper.assertTrue(species.hasSeed(), "generated seed should be registered for " + tree);
        helper.assertTrue(species.getSapling().isPresent(), "generated dynamic sapling should be registered for " + tree);
        helper.assertTrue(
                ForgeRegistries.BLOCKS.containsKey(new ResourceLocation(primitiveSapling)),
                "primitive sapling should exist: " + primitiveSapling
        );
    }

    private static void assertCancels(final GameTestHelper helper, final String configuredFeatureId) {
        FeatureCanceller canceller = FeatureCanceller.REGISTRY.get(Dtmalum.location("runewood_tree"));
        helper.assertTrue(canceller != FeatureCanceller.NULL_CANCELLER, "runewood canceller should be registered");
        helper.assertTrue(
                canceller.shouldCancel(configuredFeature(helper, configuredFeatureId), cancellationForMalumNamespace(canceller)),
                "runewood canceller should remove static feature " + configuredFeatureId
        );
    }

    private static void assertDoesNotCancel(final GameTestHelper helper, final String configuredFeatureId) {
        FeatureCanceller canceller = FeatureCanceller.REGISTRY.get(Dtmalum.location("runewood_tree"));
        helper.assertFalse(
                canceller.shouldCancel(configuredFeature(helper, configuredFeatureId), cancellationForMalumNamespace(canceller)),
                "runewood canceller should not remove unrelated feature " + configuredFeatureId
        );
    }

    private static ConfiguredFeature<?, ?> configuredFeature(final GameTestHelper helper, final String id) {
        ResourceLocation location = new ResourceLocation(id);
        return helper.getLevel()
                .registryAccess()
                .registryOrThrow(Registries.CONFIGURED_FEATURE)
                .getHolderOrThrow(ResourceKey.create(Registries.CONFIGURED_FEATURE, location))
                .value();
    }

    private static BiomePropertySelectors.NormalFeatureCancellation cancellationForMalumNamespace(final FeatureCanceller canceller) {
        BiomePropertySelectors.NormalFeatureCancellation cancellation = new BiomePropertySelectors.NormalFeatureCancellation();
        cancellation.cancelUsing(canceller);
        cancellation.cancelWithNamespace("malum");
        return cancellation;
    }
}
