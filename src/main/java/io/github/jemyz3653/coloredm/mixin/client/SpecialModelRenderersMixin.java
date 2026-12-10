package io.github.jemyz3653.coloredm.mixin.client;
import io.github.jemyz3653.coloredm.CmIds;
import io.github.jemyz3653.coloredm.client.ColoredDecoratedPotSpecialRenderer;
import net.minecraft.client.renderer.special.SpecialModelRenderers;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.core.Registry;
import net.minecraft.core.WritableRegistry;
import com.mojang.serialization.MapCodec;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(SpecialModelRenderers.class)
public abstract class SpecialModelRenderersMixin {
 @Inject(method="bootstrap",at=@At("TAIL"))
 private static void coloredm$register(WritableRegistry<MapCodec<? extends SpecialModelRenderer.Unbaked<?>>> registry,CallbackInfo ci){
  Registry.register(registry,CmIds.id("decorated_pot"),ColoredDecoratedPotSpecialRenderer.Unbaked.MAP_CODEC);
 }
}
