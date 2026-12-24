package io.github.jemyz3653.coloredm.mixin.client;

import io.github.jemyz3653.coloredm.client.compat.ResourcePackCompat;
import java.util.*;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.*;
import net.minecraft.server.packs.resources.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(MultiPackResourceManager.class)
public abstract class ResourcePackCompatMixin implements ResourcePackCompat.Access {
    @Unique private ResourcePackCompat coloredm$resources;
    @Inject(method="<init>", at=@At("RETURN"))
    private void coloredm$prepare(PackType type, List<PackResources> packs, CallbackInfo ci) {
        if (type == PackType.CLIENT_RESOURCES) coloredm$resources = new ResourcePackCompat((ResourceManager)(Object)this);
    }
    @Override public ResourcePackCompat coloredm$compat() { return coloredm$resources; }
    @Inject(method="getResource", at=@At("RETURN"), cancellable=true)
    private void coloredm$get(Identifier id, CallbackInfoReturnable<Optional<Resource>> cir) {
        if (coloredm$resources != null) {
            Resource resource = coloredm$resources.resources().get(id);
            if (resource != null) cir.setReturnValue(Optional.of(resource));
        }
    }
    @Inject(method="listResources", at=@At("RETURN"), cancellable=true)
    private void coloredm$list(String directory, ResourceManager.Selector selector, CallbackInfoReturnable<Map<Identifier, Resource>> cir) {
        if (coloredm$resources == null) return;
        Map<Identifier, Resource> result = new TreeMap<>(cir.getReturnValue());
        coloredm$resources.resources().forEach((id, resource) -> {
            if (id.getPath().startsWith(directory + "/") && selector.isIncluded(id)) result.put(id, resource);
        });
        cir.setReturnValue(result);
    }
    @Inject(method="getResourceStack", at=@At("RETURN"), cancellable=true)
    private void coloredm$stack(Identifier id, CallbackInfoReturnable<List<Resource>> cir) {
        if (coloredm$resources == null) return;
        Resource resource = coloredm$resources.resources().get(id);
        if (resource != null) {
            List<Resource> result = new ArrayList<>(cir.getReturnValue()); result.add(resource);
            cir.setReturnValue(List.copyOf(result));
        }
    }
    @Inject(method="listResourceStacks", at=@At("RETURN"), cancellable=true)
    private void coloredm$stacks(String directory, ResourceManager.Selector selector, CallbackInfoReturnable<Map<Identifier, List<Resource>>> cir) {
        if (coloredm$resources == null) return;
        Map<Identifier, List<Resource>> result = new TreeMap<>(cir.getReturnValue());
        coloredm$resources.resources().forEach((id, resource) -> {
            if (id.getPath().startsWith(directory + "/") && selector.isIncluded(id)) {
                List<Resource> stack = new ArrayList<>(result.getOrDefault(id, List.of())); stack.add(resource);
                result.put(id, List.copyOf(stack));
            }
        });
        cir.setReturnValue(result);
    }

}
