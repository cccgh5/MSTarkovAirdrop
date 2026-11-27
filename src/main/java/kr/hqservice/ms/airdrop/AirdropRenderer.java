package kr.hqservice.ms.airdrop;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class AirdropRenderer {
    private static final double PLANE_RANGE_SQR = 512 * 512;
    private static final double CRATE_RANGE_SQR = 256 * 256;
    private static final int SKY_LIGHT = LightTexture.pack(0, 15);
    private static final ResourceLocation BODY = texture("aircraft_body"), FRAME = texture("aircraft_frame"),
            GLASS = texture("aircraft_glass"), RUBBER = texture("aircraft_rubber");
    private static final ResourceLocation WHITE = ResourceLocation.withDefaultNamespace("textures/misc/white.png");
    private static volatile java.util.Map<ResourceLocation, ParachuteRig> rigs = java.util.Map.of();

    private AirdropRenderer() {}

    static void reload(ResourceManager resources) {
        var loaded = new java.util.HashMap<ResourceLocation, ParachuteRig>();
        for (var kind : AirdropKind.values()) loaded.computeIfAbsent(kind.rig(), location -> ParachuteRig.load(resources, location));
        rigs = java.util.Map.copyOf(loaded);
    }

    static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || AirdropClient.drops().isEmpty()) return;
        var client = Minecraft.getInstance();
        var level = client.level;
        if (level == null) return;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 camera = event.getCamera().getPosition();
        Quaternionf cameraRotation = event.getCamera().rotation();
        PoseStack pose = event.getPoseStack();
        var buffers = client.renderBuffers().bufferSource();
        for (var drop : AirdropClient.drops()) {
            if (drop.level() != level) continue;
            double age = drop.renderAge(partial);
            if (age < AirdropTimeline.DEPARTURE_TICK) {
                Vec3 position = drop.planePosition(age);
                if (position.distanceToSqr(camera) < PLANE_RANGE_SQR) {
                    pose.pushPose();
                    pose.translate(position.x - camera.x, position.y - camera.y, position.z - camera.z);
                    renderPlane(drop.heading(), age, cameraRotation, pose, buffers);
                    pose.popPose();
                }
            }
            double fallAge = age - AirdropTimeline.RELEASE_TICK;
            boolean grounded = fallAge >= AirdropTimeline.FALL_TICKS;
            if (fallAge >= 0 && !(grounded && drop.landed())) {
                Vec3 position = drop.cratePosition(age);
                if (position.distanceToSqr(camera) < CRATE_RANGE_SQR) {
                    int light = grounded ? LevelRenderer.getLightColor(level, BlockPos.containing(position)) : SKY_LIGHT;
                    pose.pushPose();
                    pose.translate(position.x - camera.x, position.y - camera.y, position.z - camera.z);
                    renderCrate(drop.kind(), pose, buffers, light);
                    if (!grounded) renderParachute(drop.kind(), AirdropTimeline.opening(fallAge), (float) fallAge, pose, buffers, light);
                    pose.popPose();
                }
            }
        }
        buffers.endLastBatch();
        buffers.endBatch(RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS));
    }

    private static void renderPlane(float heading, double age, Quaternionf cameraRotation, PoseStack pose, MultiBufferSource buffers) {
        pose.mulPose(Axis.YP.rotationDegrees(heading));
        drawParts(AircraftAppearance.BODY, pose, buffers, SKY_LIGHT);
        for (float x : new float[]{-AircraftAppearance.ENGINE_X, AircraftAppearance.ENGINE_X}) {
            pose.pushPose();
            pose.translate(x, AircraftAppearance.ENGINE_Y, AircraftAppearance.PROPELLER_Z);
            pose.mulPose(Axis.ZP.rotationDegrees((float) (age * 45)));
            drawParts(AircraftAppearance.PROPELLER, pose, buffers, SKY_LIGHT);
            pose.popPose();
        }
        for (var lamp : AircraftAppearance.LAMPS) drawLamp(lamp, age, heading, cameraRotation, pose, buffers);
    }

    private static void drawParts(java.util.List<AircraftAppearance.Part> parts, PoseStack pose, MultiBufferSource buffers, int light) {
        for (var material : AircraftAppearance.Material.values()) {
            ResourceLocation texture = switch (material) {
                case BODY -> BODY;
                case FRAME -> FRAME;
                case GLASS -> GLASS;
                case RUBBER -> RUBBER;
            };
            VertexConsumer consumer = null;
            for (var part : parts) {
                if (part.material() != material) continue;
                if (consumer == null) consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
                for (var quad : part.faces()) drawTexturedQuad(consumer, pose, quad, light);
            }
        }
    }

    private static void drawLamp(AircraftAppearance.Lamp lamp, double age, float heading, Quaternionf cameraRotation,
                                 PoseStack pose, MultiBufferSource buffers) {
        double intensity = AircraftAppearance.intensity(lamp, age);
        if (intensity <= 0.01) return;
        int r = (lamp.rgb() >> 16) & 255, g = (lamp.rgb() >> 8) & 255, b = lamp.rgb() & 255;
        var point = lamp.position();
        pose.pushPose();
        pose.translate(point.x(), point.y(), point.z());
        var core = buffers.getBuffer(RenderType.eyes(WHITE));
        int alpha = (int) (intensity * 255);
        pose.pushPose();
        pose.scale(lamp.size(), lamp.size(), lamp.size());
        for (var face : AircraftAppearance.LIGHT_CORE.faces()) {
            drawQuad(core, pose, face, (int) (r * intensity), (int) (g * intensity), (int) (b * intensity), alpha, AircraftAppearance.FULL_BRIGHT);
        }
        pose.popPose();
        pose.mulPose(Axis.YP.rotationDegrees(-heading));
        pose.mulPose(cameraRotation);
        float radius = lamp.size() * 3.2F;
        pose.scale(radius, radius, radius);
        for (var face : AircraftAppearance.LIGHT_HALO) {
            vertex(core, pose, face.a(), face.normal(), 0.5F, 0.5F, (int) (r * intensity * 0.7), (int) (g * intensity * 0.7), (int) (b * intensity * 0.7), alpha, AircraftAppearance.FULL_BRIGHT);
            vertex(core, pose, face.b(), face.normal(), 0.5F, 0.5F, 0, 0, 0, 0, AircraftAppearance.FULL_BRIGHT);
            vertex(core, pose, face.c(), face.normal(), 0.5F, 0.5F, 0, 0, 0, 0, AircraftAppearance.FULL_BRIGHT);
            vertex(core, pose, face.d(), face.normal(), 0.5F, 0.5F, 0, 0, 0, 0, AircraftAppearance.FULL_BRIGHT);
        }
        pose.popPose();
    }

    private static void renderCrate(AirdropKind kind, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.translate(-0.5, 0, -0.5);
        renderModel(kind.crate(), pose, buffers, light);
        pose.popPose();
    }

    private static void renderParachute(AirdropKind kind, float linearOpening, float age, PoseStack pose, MultiBufferSource buffers, int light) {
        var current = rigs.getOrDefault(kind.rig(), ParachuteRig.DEFAULT);
        float opening = linearOpening * linearOpening * (3 - 2 * linearOpening);
        float width = Mth.lerp(opening, current.closedWidth(), current.openWidth());
        float height = Mth.lerp(opening, current.closedHeight(), current.openHeight());
        float verticalScale = Mth.lerp(opening, current.closedVerticalScale(), 1);
        float sway = (float) Math.sin(age * 0.07) * 2 * opening;
        pose.pushPose();
        pose.translate(0, height, 0);
        pose.mulPose(Axis.ZP.rotationDegrees(sway));
        pose.scale(width, current.openWidth() * verticalScale, width);
        pose.translate(-0.5, 0, -0.5);
        renderModel(kind.canopy(), pose, buffers, light);
        pose.popPose();
        var rotation = new Quaternionf().rotationZ(sway * Mth.DEG_TO_RAD);
        for (var cord : current.cords()) {
            var anchor = cord.canopy();
            var target = new Vector3f((anchor.x() / 16 - 0.5F) * width,
                    anchor.y() / 16 * current.openWidth() * verticalScale, (anchor.z() / 16 - 0.5F) * width);
            target.rotate(rotation).add(0, height, 0);
            var start = cord.crate();
            var direction = target.sub(start.x(), start.y(), start.z());
            float length = direction.length();
            if (length < 0.0001F) continue;
            pose.pushPose();
            pose.translate(start.x(), start.y(), start.z());
            pose.mulPose(new Quaternionf().rotationTo(new Vector3f(0, 1, 0), direction.normalize()));
            float thickness = current.cordWidth();
            drawBox(current.cordTexture(), pose, buffers, light, -thickness / 2, 0, -thickness / 2, thickness, length, thickness);
            pose.popPose();
        }
    }

    private static void renderModel(ModelResourceLocation location, PoseStack pose, MultiBufferSource buffers, int light) {
        var client = Minecraft.getInstance();
        var model = client.getModelManager().getModel(location);
        var type = RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS);
        client.getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffers.getBuffer(type), null, model,
                1, 1, 1, light, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, type);
    }

    private static void drawBox(ResourceLocation texture, PoseStack pose, MultiBufferSource buffers, int light,
                                float x, float y, float z, float width, float height, float depth) {
        float[][] vertices = {{x, y, z}, {x + width, y, z}, {x + width, y + height, z}, {x, y + height, z},
                {x, y, z + depth}, {x + width, y, z + depth}, {x + width, y + height, z + depth}, {x, y + height, z + depth}};
        int[][] faces = {{0, 3, 2, 1}, {5, 6, 7, 4}, {4, 7, 3, 0}, {1, 2, 6, 5}, {3, 7, 6, 2}, {4, 0, 1, 5}};
        float[][] normals = {{0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}, {0, 1, 0}, {0, -1, 0}};
        float[][] uv = {{0, 1}, {0, 0}, {1, 0}, {1, 1}};
        var consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
        var transform = pose.last();
        for (int face = 0; face < faces.length; face++) {
            for (int corner = 0; corner < 4; corner++) {
                float[] point = vertices[faces[face][corner]], normal = normals[face];
                consumer.addVertex(transform.pose(), point[0], point[1], point[2])
                        .setColor(255, 255, 255, 255)
                        .setUv(uv[corner][0], uv[corner][1])
                        .setOverlay(OverlayTexture.NO_OVERLAY)
                        .setLight(light)
                        .setNormal(transform, normal[0], normal[1], normal[2]);
            }
        }
    }

    private static void drawTexturedQuad(VertexConsumer consumer, PoseStack pose, AircraftAppearance.Quad quad, int light) {
        vertex(consumer, pose, quad.a(), quad.normal(), quad.ua().u(), quad.ua().v(), 255, 255, 255, 255, light);
        vertex(consumer, pose, quad.b(), quad.normal(), quad.ub().u(), quad.ub().v(), 255, 255, 255, 255, light);
        vertex(consumer, pose, quad.c(), quad.normal(), quad.uc().u(), quad.uc().v(), 255, 255, 255, 255, light);
        vertex(consumer, pose, quad.d(), quad.normal(), quad.ud().u(), quad.ud().v(), 255, 255, 255, 255, light);
    }

    private static void drawQuad(VertexConsumer consumer, PoseStack pose, AircraftAppearance.Quad quad, int r, int g, int b, int alpha, int light) {
        vertex(consumer, pose, quad.a(), quad.normal(), 0, 1, r, g, b, alpha, light);
        vertex(consumer, pose, quad.b(), quad.normal(), 0, 0, r, g, b, alpha, light);
        vertex(consumer, pose, quad.c(), quad.normal(), 1, 0, r, g, b, alpha, light);
        vertex(consumer, pose, quad.d(), quad.normal(), 1, 1, r, g, b, alpha, light);
    }

    private static void vertex(VertexConsumer consumer, PoseStack pose, AircraftAppearance.Point point, AircraftAppearance.Point normal,
                               float u, float v, int r, int g, int b, int alpha, int light) {
        var transform = pose.last();
        consumer.addVertex(transform.pose(), point.x(), point.y(), point.z()).setColor(r, g, b, alpha)
                .setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(transform, normal.x(), normal.y(), normal.z());
    }

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(MSAirdrop.ID, "textures/entity/" + name + ".png");
    }
}
