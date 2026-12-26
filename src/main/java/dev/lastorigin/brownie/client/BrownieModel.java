package dev.lastorigin.brownie.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.lastorigin.brownie.T2Brownie;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** The supplied geometry uses cuboids with per-face UVs and linear XYZ keyframes. */
final class BrownieModel {
    private static final ResourceLocation TEXTURE = asset("textures/entity/brownie.png");
    private final Map<String, Bone> bones = new HashMap<>();
    private final Map<String, Clip> clips = new HashMap<>();

    private static ResourceLocation asset(String path) {
        return ResourceLocation.fromNamespaceAndPath(T2Brownie.MOD_ID, path);
    }

    private static JsonObject read(ResourceManager resources, String path) throws IOException {
        try (var reader = resources.openAsReader(asset(path))) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    BrownieModel(ResourceManager resources) throws IOException {
        JsonObject geometry = read(resources, "geo/brownie.geo.json")
            .getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
        JsonObject description = geometry.getAsJsonObject("description");
        float width = description.get("texture_width").getAsFloat();
        float height = description.get("texture_height").getAsFloat();
        for (JsonElement entry : geometry.getAsJsonArray("bones")) {
            JsonObject data = entry.getAsJsonObject();
            String name = data.get("name").getAsString();
            Bone bone = new Bone(name, vector(data.get("pivot"), false), vector(data.get("rotation"), true));
            bones.put(name, bone);
            if (data.has("parent")) bones.get(data.get("parent").getAsString()).children.add(bone);
            if (data.has("cubes")) {
                for (var cube : data.getAsJsonArray("cubes")) {
                    bone.bake(cube.getAsJsonObject(), width, height);
                }
            }
        }
        loadClips(resources, "animations/brownie.animation.json");
        loadClips(resources, "animations/brownie_unarmed.animation.json");
        loadClips(resources, "animations/brownie_kneel.animation.json");
        loadClips(resources, "animations/brownie_reload.animation.json");
    }

    private void loadClips(ResourceManager resources, String path) throws IOException {
        var animations = read(resources, path).getAsJsonObject("animations");
        animations.entrySet().forEach(entry -> {
            JsonObject data = entry.getValue().getAsJsonObject();
            Map<String, Motion> tracks = new HashMap<>();
            data.getAsJsonObject("bones").entrySet().forEach(track -> {
                var channels = track.getValue().getAsJsonObject();
                tracks.put(track.getKey(), new Motion(new Curve(channels.get("position"), false),
                    new Curve(channels.get("rotation"), true)));
            });
            clips.put(entry.getKey().substring("animation.brownie.".length()),
                new Clip(data.get("animation_length").getAsFloat(), tracks));
        });
    }

    // Mirror Bedrock X into the editor coordinate system. Euler X and Y have opposite signs.
    private static Vector3f vector(JsonElement value, boolean rotation) {
        if (value == null) return new Vector3f();
        JsonArray xyz = value.getAsJsonArray();
        return new Vector3f(-xyz.get(0).getAsFloat(), xyz.get(1).getAsFloat() * (rotation ? -1 : 1),
            xyz.get(2).getAsFloat());
    }

    private static Quaternionf orientation(Vector3f angles) {
        return new Quaternionf().rotationZYX(angles.z * Mth.DEG_TO_RAD,
            angles.y * Mth.DEG_TO_RAD, angles.x * Mth.DEG_TO_RAD);
    }

    private record Key(float time, Vector3f value) {}
    private record Motion(Curve position, Curve rotation) {}
    private record Clip(float length, Map<String, Motion> tracks) {}

    private static final class Curve {
        private final List<Key> keys = new ArrayList<>();

        Curve(JsonElement data, boolean rotation) {
            if (data == null || data.isJsonArray()) {
                keys.add(new Key(0, vector(data, rotation)));
            } else {
                data.getAsJsonObject().entrySet().forEach(entry ->
                    keys.add(new Key(Float.parseFloat(entry.getKey()), vector(entry.getValue(), rotation))));
                keys.sort(java.util.Comparator.comparingDouble(Key::time));
            }
        }

        Vector3f sample(float time) {
            int last = keys.size() - 1;
            if (time <= keys.getFirst().time || last == 0) return keys.getFirst().value;
            if (time >= keys.getLast().time) return keys.getLast().value;
            int first = 0;
            while (last - first > 1) {
                int middle = (first + last) / 2;
                if (keys.get(middle).time <= time) first = middle;
                else last = middle;
            }
            Key a = keys.get(first), b = keys.get(last);
            return a.value.lerp(b.value, (time - a.time) / (b.time - a.time), new Vector3f());
        }
    }

    private record Face(Vector3f[] points, Vector3f normal, float u, float v, float u2, float v2) {
        void draw(PoseStack.Pose pose, VertexConsumer buffer, int light) {
            for (int i = 0; i < 4; i++) {
                Vector3f point = points[i];
                buffer.addVertex(pose, point.x, point.y, point.z).setColor(-1)
                    .setUv(i == 0 || i == 3 ? u : u2, i < 2 ? v : v2)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                    .setNormal(pose, normal.x, normal.y, normal.z);
            }
        }
    }

    private static final class Bone {
        final String name;
        final Vector3f pivot;
        final Vector3f rest;
        final List<Bone> children = new ArrayList<>();
        final List<Face> faces = new ArrayList<>();

        Bone(String name, Vector3f pivot, Vector3f rest) {
            this.name = name;
            this.pivot = pivot;
            this.rest = rest;
        }

        void bake(JsonObject cube, float width, float height) {
            Vector3f start = vector(cube.get("origin"), false);
            Vector3f end = vector(cube.get("size"), false).add(start);
            float pad = cube.has("inflate") ? cube.get("inflate").getAsFloat() : 0;
            Vector3f center = vector(cube.get("pivot"), false);
            Quaternionf rotation = orientation(vector(cube.get("rotation"), true));
            Vector3f[] corners = new Vector3f[8];
            for (int i = 0; i < 8; i++) {
                corners[i] = new Vector3f((i & 1) == 0 ? end.x - pad : start.x + pad,
                    (i & 2) == 0 ? start.y - pad : end.y + pad,
                    (i & 4) == 0 ? start.z - pad : end.z + pad)
                    .sub(center).rotate(rotation).add(center);
            }
            for (var entry : cube.getAsJsonObject("uv").entrySet()) {
                // Corners run from the upper left clockwise, as viewed from outside.
                int[] order = switch (entry.getKey()) {
                    case "north" -> new int[]{3, 2, 0, 1};
                    case "south" -> new int[]{6, 7, 5, 4};
                    case "east" -> new int[]{7, 3, 1, 5};
                    case "west" -> new int[]{2, 6, 4, 0};
                    case "up" -> new int[]{2, 3, 7, 6};
                    case "down" -> new int[]{4, 5, 1, 0};
                    default -> throw new IllegalArgumentException(entry.getKey());
                };
                Vector3f[] vertices = {corners[order[0]], corners[order[1]], corners[order[2]], corners[order[3]]};
                Vector3f normal = new Vector3f(vertices[3]).sub(vertices[0])
                    .cross(new Vector3f(vertices[1]).sub(vertices[0])).normalize();
                JsonObject face = entry.getValue().getAsJsonObject();
                JsonArray uv = face.getAsJsonArray("uv"), size = face.getAsJsonArray("uv_size");
                float u = uv.get(0).getAsFloat() / width, v = uv.get(1).getAsFloat() / height;
                faces.add(new Face(vertices, normal, u, v, u + size.get(0).getAsFloat() / width,
                    v + size.get(1).getAsFloat() / height));
            }
        }

        void draw(PoseStack stack, Frame frame) {
            if (!frame.armed && name.equals("weapon_anchor")) return;
            stack.pushPose();
            boolean lowering = frame.transition != null && frame.transition.tracks.containsKey(name);
            Motion motion = (lowering ? frame.transition : frame.clip).tracks.get(name);
            Vector3f rotation = new Vector3f(rest);
            // R01-C1 was authored with relaxed arms. The equipped geometry has a different bind pose.
            if (!frame.armed) {
                switch (name) {
                    case "arm_left" -> rotation.set(0, 0, -7);
                    case "arm_right" -> rotation.set(0, 0, 7);
                    case "arm_bot_left" -> rotation.set(0, 0, -3);
                    case "arm_bot_right" -> rotation.set(0, 0, 3);
                    case "hand_left", "hand_right" -> rotation.zero();
                }
            }
            Vector3f offset = new Vector3f();
            // The source clip already lies flat. Let the pose layer lower the body once.
            if (frame.lowerFromIdle != null && (name.equals("root") || name.equals("torso")
                    || name.equals("head") || name.startsWith("leg_") || name.startsWith("foot_"))) {
                motion = frame.lowerFromIdle.tracks.get(name);
            }
            if (motion != null) {
                float at = lowering ? frame.knee : frame.time;
                offset.set(motion.position.sample(at)).mul(1 - frame.swim);
                rotation.add(motion.rotation.sample(at));
            }
            if (!frame.armed && !frame.preview) frame.animate(name, rotation);
            if (!frame.preview) frame.pose.apply(name, rotation, offset);
            Motion hands = frame.reload == null ? null : frame.reload.tracks.get(name);
            if (hands != null) {
                rotation.add(hands.rotation.sample(frame.reloadTime).mul(frame.reloadWeight, new Vector3f()));
            }
            stack.translate(offset.x,offset.y,offset.z);
            stack.rotateAround(orientation(rotation), pivot.x, pivot.y, pivot.z);
            if (!faces.isEmpty()) {
                var buffer = frame.buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
                for (Face face : faces) face.draw(stack.last(), buffer, frame.light);
            }
            for (Bone child : children) child.draw(stack, frame);
            if (!frame.armed && !frame.preview && (name.equals("hand_right") || name.equals("hand_left"))) {
                frame.item(stack, pivot, name.equals("hand_left"));
            }
            stack.popPose();
        }
    }

    private record Frame(MultiBufferSource buffers, int light, LocalPlayer player, Clip clip, float time,
                         boolean armed, float swim, float phase, float tread, float swing, boolean preview,
                         HumanoidModel<?> vanilla, float knee, Clip transition, BrownieMotion.Pose pose, Clip lowerFromIdle,
                         Clip reload, float reloadTime, float reloadWeight) {
        void animate(String name, Vector3f angles) {
            boolean left = name.endsWith("_left");
            int side = left ? -1 : 1;
            boolean main = left == (player.getMainArm() == HumanoidArm.LEFT);
            InteractionHand hand = main ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
            boolean using = player.isUsingItem() && player.getUsedItemHand() == hand;
            boolean action = swing > 0 && hand == player.swingingArm;
            boolean carrying = !player.getItemInHand(hand).isEmpty();
            var arm = left ? vanilla.leftArm : vanilla.rightArm;
            float turn = -vanilla.body.yRot * Mth.RAD_TO_DEG;
            float arc = action ? Mth.sin(Mth.sqrt(swing) * Mth.PI) : 0;
            float follow = action ? Mth.sin(swing * Mth.PI) : 0;
            float elbow = 22 * arc - 11 * follow;
            float wrist = 12 * Mth.sin(swing * Mth.TWO_PI) * follow;
            // Tread water at the surface. Blend into a broad pull and alternating kicks while swimming.
            float pull = Mth.cos(phase);
            float kick = side * Mth.sin(phase * 2);
            switch (name) {
                case "arm_left", "arm_right" -> {
                    if (action || using || carrying) {
                        // The vanilla arm is a single rigid bone. Split its arc across the V2 joints.
                        float pitch = -arm.xRot * Mth.RAD_TO_DEG + (vanilla.crouching ? 23 : 0);
                        angles.set(pitch - elbow - (action ? wrist : 0) + knee*9,
                            -arm.yRot * Mth.RAD_TO_DEG - turn, arm.zRot * Mth.RAD_TO_DEG + side*5);
                    }
                    if (tread > 0) angles.lerp(new Vector3f(15 + side * pull * 20, 0, side * 42), tread);
                    if (swim > 0) angles.lerp(new Vector3f(15 + 21 * Mth.sin(phase),
                        side * 9, side * (96 + 67 * pull)), swim);
                }
                case "arm_bot_left", "arm_bot_right" -> {
                    if (action || using || carrying) angles.set(6+elbow,0,0);
                    if (tread > 0) angles.lerp(new Vector3f(30, 0, -side * 10), tread);
                    if (swim > 0) angles.lerp(new Vector3f(23 - 18 * pull, 0, side * 10), swim);
                }
                case "hand_left", "hand_right" -> {
                    if (action || using || carrying) angles.set(action ? wrist : 0, 0, 0);
                }
                case "leg_left", "leg_right" -> {
                    if (tread > 0) angles.lerp(new Vector3f(18 + side * 18 * pull, 0, side * 7), tread);
                    if (swim > 0) angles.lerp(new Vector3f(4 + kick * 19, 0, side * 3), swim);
                }
                case "leg_bot_left", "leg_bot_right" -> {
                    if (tread > 0) angles.lerp(new Vector3f(-35 + side * 15 * Mth.sin(phase), 0, 0), tread);
                    if (swim > 0) angles.lerp(new Vector3f(-16 - side * 14 * Mth.cos(phase * 2), 0, 0), swim);
                }
                case "foot_left", "foot_right" -> angles.x = Mth.lerp(swim, angles.x, -18 - kick * 8);
                case "head" -> {
                    angles.y -= turn;
                    angles.x -= Mth.clamp(vanilla.head.xRot * Mth.RAD_TO_DEG, -40, 50)*.65F;
                    angles.x = Mth.lerp(swim, angles.x, 56 + 3 * pull);
                }
                case "torso" -> {
                    angles.y += turn;
                    angles.z = Mth.lerp(swim, angles.z, 4 * Mth.sin(phase));
                }
            }
        }

        void item(PoseStack stack, Vector3f pivot, boolean left) {
            boolean main = left == (player.getMainArm() == HumanoidArm.LEFT);
            var held = main ? player.getMainHandItem() : player.getOffhandItem();
            if (held.isEmpty()) return;
            stack.pushPose();
            // The generated handheld model's grip sits behind its origin on this shorter V2 hand.
            float grip = held.has(DataComponents.TOOL) ? 2.65F : 1.5F;
            stack.translate(pivot.x, pivot.y - grip, pivot.z - 1.4F);
            stack.scale(16, 16, 16);
            stack.mulPose(Axis.XP.rotationDegrees(-90));
            var context = left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
            Minecraft.getInstance().getEntityRenderDispatcher().getItemInHandRenderer()
                .renderItem(player, held, context, left, stack, buffers, light);
            stack.popPose();
        }
    }

    void draw(PoseStack stack, MultiBufferSource buffers, int light, LocalPlayer player,
              String name, float seconds, float partial, boolean armed, float swim,
              HumanoidModel<?> vanilla, float knee, BrownieMotion.Pose pose, float reload, float reloadWeight) {
        Clip clip = clips.get(name);
        float phase = (player.tickCount + partial) * .28F;
        float tread = player.isInWater() && !player.onGround() ? 1 - swim : 0;
        float swing = player.getAttackAnim(partial);
        boolean prone = name.equals("rifle.fire.prone");
        // Rotation offsets on top of the current armed pose. Lying down needs its own set.
        Clip hands = reloadWeight > 0 ? clips.get(prone ? "rifle.reload.prone" : "rifle.reload") : null;
        bones.get("root").draw(stack, new Frame(buffers, light, player, clip, seconds % clip.length,
            armed, swim, phase, tread, swing, false, vanilla, knee,
            knee > 0 && knee < 1 ? clips.get("knee_transition") : null, pose,
            prone ? clips.get("rifle.idle") : null, hands, hands == null ? 0 : reload * hands.length, reloadWeight));
    }

    // Sample the unarmed clip without borrowing the player's hands, swing or swimming state.
    void drawIdle(PoseStack stack, MultiBufferSource buffers, LocalPlayer player, float seconds) {
        Clip idle = clips.get("idle");
        bones.get("root").draw(stack, new Frame(buffers, net.minecraft.client.renderer.LightTexture.FULL_BRIGHT,
            player, idle, seconds % idle.length, false, 0, 0, 0, 0, true, null, 0, null, null, null, null, 0, 0));
    }

    void drawEquipment(PoseStack stack, MultiBufferSource buffers, int light) {
        Bone prop = bones.get("rifle_root");
        stack.translate(-prop.pivot.x, -prop.pivot.y, -prop.pivot.z);
        var buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        for (Bone child : prop.children) {
            for (Face face : child.faces) face.draw(stack.last(), buffer, light);
        }
    }

    void drawArm(PoseStack stack, MultiBufferSource buffers, int light, boolean right) {
        Bone forearm = bones.get(right ? "arm_bot_right" : "arm_bot_left");
        Bone hand = bones.get(right ? "hand_right" : "hand_left");
        stack.translate(-hand.pivot.x, -hand.pivot.y, -hand.pivot.z);
        var buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        for (Face face : forearm.faces) face.draw(stack.last(), buffer, light);
        for (Face face : hand.faces) face.draw(stack.last(), buffer, light);
    }
}
