package kr.hqservice.ms.airdrop;

import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@Mod(value = MSAirdrop.ID, dist = Dist.CLIENT)
public final class MSAirdrop {
    public static final String ID = "ms_airdrop";
    public static final ModelResourceLocation CRATE_MODEL = ModelResourceLocation.standalone(
            ResourceLocation.fromNamespaceAndPath(ID, "block/weapon_supply_crate"));
    public static final ModelResourceLocation CANOPY_MODEL = ModelResourceLocation.standalone(
            ResourceLocation.fromNamespaceAndPath(ID, "entity/weapon_supply_parachute"));

    public MSAirdrop(IEventBus modBus) {
        modBus.addListener(MSAirdrop::registerPayloads);
        modBus.addListener(MSAirdrop::registerModels);
        modBus.addListener(MSAirdrop::registerReloadListeners);
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> AirdropClient.tick());
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class, event -> AirdropClient.clear());
        NeoForge.EVENT_BUS.addListener(RenderLevelStageEvent.class, AirdropRenderer::render);
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar(ID).optional().playBidirectional(AirdropPayload.TYPE, AirdropPayload.STREAM_CODEC,
                (payload, context) -> AirdropClient.receive(payload.data()));
    }

    private static void registerModels(ModelEvent.RegisterAdditional event) {
        event.register(CRATE_MODEL);
        event.register(CANOPY_MODEL);
    }

    private static void registerReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) AirdropRenderer::reload);
    }
}
