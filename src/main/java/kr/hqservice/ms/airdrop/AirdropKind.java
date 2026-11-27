package kr.hqservice.ms.airdrop;

import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;

public enum AirdropKind {
    WEAPON("block/weapon_supply_crate", "entity/weapon_supply_parachute", "parachute/weapon_supply_rig.json"),
    SUPPLY("block/airdrop_crate", "entity/parachute_canopy", "parachute/rigging.json"),
    FOOD("block/airdrop_crate_food", "entity/parachute_canopy", "parachute/rigging.json");

    private final ModelResourceLocation crate;
    private final ModelResourceLocation canopy;
    private final ResourceLocation rig;

    AirdropKind(String crate, String canopy, String rig) {
        this.crate = ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(MSAirdrop.ID, crate));
        this.canopy = ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(MSAirdrop.ID, canopy));
        this.rig = ResourceLocation.fromNamespaceAndPath(MSAirdrop.ID, rig);
    }

    public ModelResourceLocation crate() { return crate; }
    public ModelResourceLocation canopy() { return canopy; }
    public ResourceLocation rig() { return rig; }

    public static AirdropKind byId(int id) {
        var kinds = values();
        return id >= 0 && id < kinds.length ? kinds[id] : WEAPON;
    }
}
