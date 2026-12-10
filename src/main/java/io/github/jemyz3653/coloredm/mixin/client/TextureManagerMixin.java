package io.github.jemyz3653.coloredm.mixin.client;

import io.github.jemyz3653.coloredm.client.dye.DyedTexture;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.client.renderer.texture.TextureProvider2d;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.io.IOException;

/** Tint the default 2D provider's prepared image; keep vanilla reload and GPU ownership. */
@Mixin(TextureProvider2d.class)
public abstract class TextureManagerMixin {
    @Inject(method="prepareState(Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/resources/Identifier;)Lnet/minecraft/client/renderer/texture/TextureContents;", at=@At("HEAD"), cancellable=true)
    private void coloredm$dyed(ResourceManager resources, Identifier id, CallbackInfoReturnable<TextureContents> cir) throws IOException {
        DyedTexture dyed=DyedTexture.forLocation(id);
        if(dyed!=null) cir.setReturnValue(dyed.prepareState(resources,id));
    }
}
