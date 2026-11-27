package kr.hqservice.ms.airdrop;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

import java.util.List;

public record ParachuteRig(float openWidth, float closedWidth, float openHeight, float closedHeight,
                           float closedVerticalScale, float cordWidth, ResourceLocation cordTexture, List<Cord> cords) {
    public record Point(float x, float y, float z) {}
    public record Cord(Point crate, Point canopy) {}

    public static final ResourceLocation LOCATION = ResourceLocation.fromNamespaceAndPath(MSAirdrop.ID, "parachute/weapon_supply_rig.json");
    public static final ParachuteRig DEFAULT = new ParachuteRig(4F, 0.35F, 3.5F, 1.15F, 0.23F, 0.025F,
            ResourceLocation.fromNamespaceAndPath(MSAirdrop.ID, "textures/entity/weapon_supply_parachute.png"), List.of());

    public static ParachuteRig load(ResourceManager resources) {
        try (var reader = resources.getResourceOrThrow(LOCATION).openAsReader()) {
            return parse(JsonParser.parseReader(reader).getAsJsonObject());
        } catch (Exception error) {
            LogUtils.getLogger().warn("Invalid parachute rig {}; using the default rig", LOCATION, error);
            return DEFAULT;
        }
    }

    public static ParachuteRig parse(JsonObject json) {
        if (!json.has("format") || number(json, "format", 1, 1) != 1) {
            throw new IllegalArgumentException("Parachute rig format must be 1");
        }
        float width = number(json, "open_width", 0.1F, 16);
        float closedWidth = number(json, "closed_width", 0.05F, width);
        float height = number(json, "open_height", 1, 16);
        float closedHeight = number(json, "closed_height", 1, height);
        float vertical = number(json, "closed_vertical_scale", 0.01F, 1);
        float thickness = number(json, "cord_width", 0.005F, 0.25F);
        ResourceLocation texture = ResourceLocation.parse(json.get("cord_texture").getAsString());
        if (!texture.getPath().startsWith("textures/") || !texture.getPath().endsWith(".png")) {
            throw new IllegalArgumentException("cord_texture must reference a textures/...png resource");
        }
        JsonArray cords = json.getAsJsonArray("cords");
        if (cords == null || cords.size() < 1 || cords.size() > 64) {
            throw new IllegalArgumentException("Expected 1 to 64 suspension cords");
        }
        var parsed = new java.util.ArrayList<Cord>();
        for (var value : cords) {
            JsonObject cord = value.getAsJsonObject();
            parsed.add(new Cord(point(cord.getAsJsonArray("crate"), -1, 2),
                    point(cord.getAsJsonArray("canopy"), -16, 32)));
        }
        return new ParachuteRig(width, closedWidth, height, closedHeight, vertical, thickness, texture, List.copyOf(parsed));
    }

    private static float number(JsonObject json, String key, float min, float max) {
        if (!json.has(key) || !json.get(key).isJsonPrimitive() || !json.getAsJsonPrimitive(key).isNumber()) {
            throw new IllegalArgumentException("Missing numeric field: " + key);
        }
        float value = json.get(key).getAsFloat();
        if (!Float.isFinite(value) || value < min || value > max) {
            throw new IllegalArgumentException("Out of range: " + key);
        }
        return value;
    }

    private static Point point(JsonArray json, float min, float max) {
        if (json == null || json.size() != 3) throw new IllegalArgumentException("Expected a 3D attachment point");
        float[] values = new float[3];
        for (int index = 0; index < 3; index++) {
            if (!json.get(index).isJsonPrimitive() || !json.get(index).getAsJsonPrimitive().isNumber()) {
                throw new IllegalArgumentException("Attachment coordinates must be numbers");
            }
            values[index] = json.get(index).getAsFloat();
            if (!Float.isFinite(values[index]) || values[index] < min || values[index] > max) {
                throw new IllegalArgumentException("Attachment coordinate out of range");
            }
        }
        return new Point(values[0], values[1], values[2]);
    }
}
