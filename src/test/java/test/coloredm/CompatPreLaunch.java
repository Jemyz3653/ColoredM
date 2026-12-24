package test.coloredm;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;
public final class CompatPreLaunch implements PreLaunchEntrypoint {
    @Override public void onPreLaunch() {
        try {
            if (!io.github.jemyz3653.coloredm.client.compat.ResourcePackCompat.Access.class.isAssignableFrom(net.minecraft.server.packs.resources.MultiPackResourceManager.class)) throw new AssertionError("resource-manager mixin missing");
            io.github.jemyz3653.coloredm.client.compat.ResourcePackCompatTest.main(new String[]{System.getProperty("test.vanilla"),System.getProperty("test.mod"),System.getProperty("test.forager")});
            System.out.println("FABRIC_CLIENT_MIXIN_PASS");
            System.exit(0);
        } catch(Throwable e) { e.printStackTrace(); System.exit(1); }
    }
}
