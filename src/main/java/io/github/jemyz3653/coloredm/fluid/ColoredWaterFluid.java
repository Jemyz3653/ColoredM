package io.github.jemyz3653.coloredm.fluid;

import io.github.jemyz3653.coloredm.Colored;
import io.github.jemyz3653.coloredm.CmIds;
import io.github.jemyz3653.coloredm.registry.CmFluids;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.WaterFluid;
import net.minecraft.world.level.material.FogType;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.core.particles.ParticleTypes;

/** 26.4 stores source and flow in the state of a single fluid type. */
public final class ColoredWaterFluid extends WaterFluid implements Colored {
    private final DyeColor color;
    public ColoredWaterFluid(DyeColor color) {
        super(Fluid.Properties.of()
            .bucketItem(ResourceKey.create(Registries.ITEM,CmIds.id(CmIds.colored(color,"water_bucket"))))
            .soundEvent(SoundEvents.BUCKET_FILL).dripParticle(ParticleTypes.DRIPPING_WATER)
            .explosionResistance(100.0F).drag(0.8F).fogType(FogType.WATER)
            .useCameraPositionForFogDetection().fallDistanceMultiplier(0.0F)
            .dripstoneTransferProbability(0.17578125).pathfindable());
        this.color=color;
    }
    @Override public DyeColor color() { return color; }
    @Override public BlockState createLegacyBlock(FluidState state) {
        return CmFluids.block(color).defaultBlockState().setValue(LiquidBlock.LEVEL,getLegacyLevel(state));
    }
}
