package io.github.jemyz3653.coloredm.client.compat;

import com.google.gson.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.*;
import net.minecraft.server.packs.metadata.MetadataSectionType;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.*;
import net.minecraft.world.item.DyeColor;

/** Run against the game JAR, the built mod JAR and an unmodified, locally downloaded Forager ZIP. */
public final class ResourcePackCompatTest {
    static int checks;
    static void check(boolean condition, String message) { checks++; if (!condition) throw new AssertionError(message); }
    static Identifier id(String value) { return Identifier.parse(value); }
    static JsonObject json(Resource r) throws Exception { return JsonParser.parseReader(r.openAsReader()).getAsJsonObject(); }
    public static final class ZipPack implements PackResources {
        final ZipFile zip; final String name;
        public ZipPack(String name, Path path) throws Exception { this.name=name;zip=new ZipFile(path.toFile()); }
        public PackLocationInfo location(){return new PackLocationInfo(name,Component.literal(name),PackSource.DEFAULT,Optional.empty());}
        public IoSupplier<InputStream> getRootResource(String... parts){return open(String.join("/",parts));}
        IoSupplier<InputStream> open(String path){ZipEntry e=zip.getEntry(path);return e==null?null:()->zip.getInputStream(e);}
        public IoSupplier<InputStream> getResource(PackType type,Identifier loc){return open(type.getDirectory()+"/"+loc.getNamespace()+"/"+loc.getPath());}
        public void listResources(PackType type,String namespace,String prefix,ResourceOutput output){
            String root=type.getDirectory()+"/"+namespace+"/";
            zip.stream().filter(e->!e.isDirectory()&&e.getName().startsWith(root+prefix+"/"))
              .forEach(e->output.accept(id(namespace+":"+e.getName().substring(root.length())),()->zip.getInputStream(e)));
        }
        public Set<String> getNamespaces(PackType type){Set<String> result=new HashSet<>();String root=type.getDirectory()+"/";zip.stream().filter(e->e.getName().startsWith(root)).forEach(e->{String p=e.getName().substring(root.length());int s=p.indexOf('/');if(s>0)result.add(p.substring(0,s));});return result;}
        public <T>T getMetadataSection(MetadataSectionType<T> type){return null;}
        public void close(){try{zip.close();}catch(IOException e){throw new UncheckedIOException(e);}}
    }
    static Resource resolve(ResourceManager manager,ResourcePackCompat compat,Identifier file){return compat.resources().getOrDefault(file,manager.getResource(file).orElse(null));}
    static String resolveTexture(ResourceManager m,ResourcePackCompat c,Identifier model,String slot,Set<Identifier> chain)throws Exception{
        if(!chain.add(model))return null;
        Resource r=resolve(m,c,model.withPrefix("models/").withSuffix(".json"));if(r==null)return null;
        JsonObject j=json(r);JsonObject t=j.has("textures")?j.getAsJsonObject("textures"):new JsonObject();
        if(t.has(slot)){String s=t.get(slot).getAsString();return s.startsWith("#")?resolveTexture(m,c,model,s.substring(1),new HashSet<>()):s;}
        return j.has("parent")?resolveTexture(m,c,id(j.get("parent").getAsString()),slot,chain):null;
    }
    public static void main(String[] args)throws Exception{
        long start=System.nanoTime();
        try(var vanilla=new ZipPack("vanilla",Path.of(args[0]));var mod=new ZipPack("coloredm",Path.of(args[1]));var forager=new ZipPack("Forager",Path.of(args[2]));
            var resources=new MultiPackResourceManager(PackType.CLIENT_RESOURCES,List.of(vanilla,mod,forager))){
            ResourcePackCompat compat=resources instanceof ResourcePackCompat.Access access?access.coloredm$compat():new ResourcePackCompat(resources);
            check(compat!=null,"client bridge installed");
            for(DyeColor color:DyeColor.values()){
                String prefix=color.getName();
                for(String base:List.of("ladder","crafting_table","barrel","barrel_open","lantern","lantern_hanging","potted_brown_mushroom")){
                    Identifier source=id("minecraft:block/"+base);
                    Identifier target=id("coloredm:compat/"+prefix+"/minecraft/block/"+base);
                    Resource rr=resolve(resources,compat,target.withPrefix("models/").withSuffix(".json"));
                    check(rr!=null,"generated "+target);
                    JsonObject before=json(resources.getResource(source.withPrefix("models/").withSuffix(".json")).orElseThrow()),after=json(rr);
                    check(Objects.equals(before.get("elements"),after.get("elements")),"pack geometry retained "+base);
                    if(base.equals("ladder")){
                        check(after.getAsJsonObject("textures").get("1").getAsString().equals(ResourcePackCompat.dyed(id("minecraft:block/ladder_1"),color).toString()),"numbered auxiliary slot dyed");
                        check(after.getAsJsonObject("textures").get("2").getAsString().equals(ResourcePackCompat.dyed(id("minecraft:block/ladder"),color).toString()),"numbered base slot dyed");
                    }
                    if(base.equals("potted_brown_mushroom")){
                        check(after.getAsJsonObject("textures").get("1").equals(before.getAsJsonObject("textures").get("1")),"mushroom left unchanged");
                        check(after.getAsJsonObject("textures").get("dirt").equals(before.getAsJsonObject("textures").get("dirt")),"pot soil left unchanged");
                    }
                }
                check(ResourcePackCompat.dyed(id("minecraft:block/sand"),color).toString().equals(resolveTexture(resources,compat,id("coloredm:block/"+prefix+"_sand"),"all",new HashSet<>())),"sand inventory material remains bound");
                check(ResourcePackCompat.dyed(id("minecraft:block/oak_trapdoor"),color).toString().equals(resolveTexture(resources,compat,id("coloredm:block/"+prefix+"_trapdoor_bottom"),"texture",new HashSet<>())),"trapdoor inventory material remains bound");
                String item=resolveTexture(resources,compat,id("coloredm:item/"+prefix+"_ladder"),"layer0",new HashSet<>());
                check(ResourcePackCompat.dyed(id("minecraft:block/ladder_1"),color).toString().equals(item),"Forager ladder inventory model "+prefix);
                JsonObject state=json(resolve(resources,compat,id("coloredm:blockstates/"+prefix+"_ladder.json")));
                check(state.toString().contains("compat/"+prefix+"/minecraft/block/ladder"),"blockstate targets compatible model");
            }
            if(resources instanceof ResourcePackCompat.Access){
                check(resources.getResource(id("coloredm:models/compat/red/minecraft/block/ladder.json")).isPresent(),"single-resource lookup sees generated model");
                check(resources.listResources("models", loc -> loc.getNamespace().equals("coloredm")).containsKey(id("coloredm:models/compat/red/minecraft/block/ladder.json")),"model discovery sees generated model");
            }
            check(compat.extraTextures().containsKey(id("minecraft:block/ladder_1")),"auxiliary ladder sprite discovered");
            check(compat.extraTextures().containsKey(id("minecraft:block/crafting_table_side_1")),"auxiliary table sprite discovered");
            for(var entry:compat.extraTextures().entrySet()) check(resources.getResource(entry.getKey().withPrefix("textures/").withSuffix(".png")).isPresent(),"source texture exists "+entry.getKey());
            for(var entry:compat.resources().entrySet()){
                JsonObject j=json(entry.getValue());
                if(entry.getKey().getPath().startsWith("models/")&&j.has("parent")){
                    Identifier parent=id(j.get("parent").getAsString());
                    check(parent.getPath().startsWith("builtin/")||resolve(resources,compat,parent.withPrefix("models/").withSuffix(".json"))!=null,"model parent resolves "+parent);
                }
            }
            if (resources instanceof ResourcePackCompat.Access) {
                Map<Identifier,net.minecraft.client.renderer.texture.atlas.SpriteSource.DiscardableLoader> sprites=new HashMap<>();
                var output=new net.minecraft.client.renderer.texture.atlas.SpriteSource.Output(){
                    public void add(Identifier id,net.minecraft.client.renderer.texture.atlas.SpriteSource.DiscardableLoader loader){sprites.put(id,loader);}
                    public void removeAll(java.util.function.Predicate<Identifier> filter){sprites.keySet().removeIf(filter);}
                };
                new io.github.jemyz3653.coloredm.client.dye.DyedSpriteSource(Map.of(id("minecraft:block/ladder"),io.github.jemyz3653.coloredm.client.dye.Mask.WOOD),List.of()).run(resources,output);
                var loader=net.minecraft.client.renderer.texture.atlas.SpriteResourceLoader.create(Set.of());
                for(DyeColor color:DyeColor.values()) for(String texture:List.of("ladder_1","crafting_table_side_1","lantern")){
                    Identifier source=id("minecraft:block/"+texture),target=ResourcePackCompat.dyed(source,color);
                    check(sprites.containsKey(target),"dynamic sprite registered "+target);
                    try(var original=com.mojang.blaze3d.platform.NativeImage.read(resources.getResource(source.withPrefix("textures/").withSuffix(".png")).orElseThrow().open());var contents=sprites.get(target).get(loader)){
                        check(contents!=null,"sprite loaded "+target);
                        var image=((io.github.jemyz3653.coloredm.mixin.client.SpriteContentsAccessor)(Object)contents).coloredm$getOriginalImage();
                        check(original.getWidth()==image.getWidth()&&original.getHeight()==image.getHeight(),"full image dimensions preserved");
                        int changed=0;
                        for(int y=0;y<image.getHeight();y++)for(int x=0;x<image.getWidth();x++){
                            int a=original.getPixel(x,y),b=image.getPixel(x,y);
                            check((a>>>24)==(b>>>24),"alpha preserved");if(a!=b)changed++;
                        }
                        check(changed>0,"pack artwork actually recolored "+target);
                    }
                }
                System.out.println("SPRITE_PIXELS_PASS colors=16 textures=3");
            }
            System.out.println("FORAGER_PASS checks="+checks+" resources="+compat.resources().size()+" recoloredTextures="+compat.extraTextures().size()+" ms="+(System.nanoTime()-start)/1_000_000);
        }
        Path addon=Files.createTempFile("coloredm-override-", ".zip");
        try {
            try(var out=new ZipOutputStream(Files.newOutputStream(addon))){
                out.putNextEntry(new ZipEntry("assets/coloredm/models/block/red_ladder.json"));
                out.write("{\"parent\":\"minecraft:block/cube_all\",\"textures\":{\"all\":\"minecraft:block/gold_block\"}}".getBytes(java.nio.charset.StandardCharsets.UTF_8));out.closeEntry();
            }
            try(var vanilla=new ZipPack("vanilla",Path.of(args[0]));var mod=new ZipPack("coloredm",Path.of(args[1]));var pack=new ZipPack("Forager",Path.of(args[2]));var override=new ZipPack("UserAddon",addon);var resources=new MultiPackResourceManager(PackType.CLIENT_RESOURCES,List.of(vanilla,mod,pack,override))){
                var compat=resources instanceof ResourcePackCompat.Access access?access.coloredm$compat():new ResourcePackCompat(resources);
                check(!compat.resources().containsKey(id("coloredm:models/block/red_ladder.json")),"explicit model override wins");
                check(!compat.resources().containsKey(id("coloredm:blockstates/red_ladder.json")),"blockstate retains addon model reference");
                check(compat.resources().containsKey(id("coloredm:blockstates/blue_ladder.json")),"other colors retain compatibility");
                System.out.println("ADDON_PRIORITY_PASS");
            }
        } finally {Files.deleteIfExists(addon);}
        try(var vanilla=new ZipPack("vanilla",Path.of(args[0]));var mod=new ZipPack("coloredm",Path.of(args[1]));var resources=new MultiPackResourceManager(PackType.CLIENT_RESOURCES,List.of(vanilla,mod))){
            var compat=resources instanceof ResourcePackCompat.Access access?access.coloredm$compat():new ResourcePackCompat(resources);
            check(!compat.extraTextures().containsKey(id("minecraft:block/ladder_1")),"reload removes inactive pack textures");
            System.out.println("VANILLA_RELOAD_PASS resources="+compat.resources().size());
        }
    }
}
