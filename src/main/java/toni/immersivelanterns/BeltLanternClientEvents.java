package toni.immersivelanterns;

#if FABRIC
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
#endif

#if FORGELIKE
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
#endif

public final class BeltLanternClientEvents {
    private BeltLanternClientEvents() {}

    public static void register() {
        #if FABRIC
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> refreshRenderers());
        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(new SimpleSynchronousResourceReloadListener() {
            @Override
            public ResourceLocation getFabricId() {
                return ResourceLocation.fromNamespaceAndPath(ImmersiveLanterns.ID, "belt_lantern_renderers");
            }

            @Override
            public void onResourceManagerReload(ResourceManager resourceManager) {
                refreshRenderers();
            }
        });
        #endif
    }

    public static void refreshRenderers() {
        BeltLanterns.registerAccessoryRenderers();
        BeltLanterns.registerCurioRenderers();
    }

    #if FORGELIKE
    @EventBusSubscriber(modid = ImmersiveLanterns.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.GAME)
    public static class NeoForgeHandler {
        @SubscribeEvent
        public static void onTagsUpdated(TagsUpdatedEvent event) {
            refreshRenderers();
        }

        @SubscribeEvent
        public static void onPlayerLogin(ClientPlayerNetworkEvent.LoggingIn event) {
            refreshRenderers();
        }
    }
    #endif
}
