package dev.lastorigin.brownie.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.lastorigin.brownie.T2Brownie;
import dev.lastorigin.brownie.Tent;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Draws a whole tent from its anchor. The camera decides which one: the dome from outside, or a room of blocks with a
 * ceiling higher than the dome from inside. Stepping through the door changes it between two frames, with nothing to load.
 */
final class TentRenderer implements BlockEntityRenderer<Tent.Entity> {
    private static final ResourceLocation MESH = id("geo/tent.mesh.json");
    // Vanilla light by direction, and the shadow in the corners.
    private static final float UP = 1, DOWN = .5F, ENDS = .8F, SIDES = .6F, CORNER = .7F;
    private static final double DOORSTEP = 2.5;
    // Heights in the room, the outer end of the doorway and the thickness of the corner poles.
    private static final float FLOOR = .012F, EAVES = 2.5F, TOP = 3.5F, OUTSIDE = 2.95F, POLE = 2 / 16F;

    /** Quads of five numbers per corner in blocks and texture shares, and the cells outside the tent that light them. */
    private record Mesh(float[] corners, int[] cells) {}

    private final Map<String, Mesh> dome = new HashMap<>();
    // Light of the 4 by 2 by 4 cells of the room, or -1 where a solid block stands. Refreshed for every frame.
    private final int[] light = new int[32];
    private int doorway;

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(T2Brownie.MOD_ID, path);
    }

    private static TextureAtlasSprite sprite(String name) {
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(id("block/" + name));
    }

    TentRenderer(BlockEntityRendererProvider.Context context) {
        try (var reader = Minecraft.getInstance().getResourceManager().openAsReader(MESH)) {
            JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
            json.entrySet().forEach(group -> {
                JsonArray quads = group.getValue().getAsJsonArray();
                var mesh = new Mesh(new float[quads.size() * 20], new int[quads.size() * 3]);
                for (int i = 0; i < quads.size(); i++) {
                    JsonArray quad = quads.get(i).getAsJsonArray();
                    for (int j = 0; j < 20; j++) mesh.corners[i * 20 + j] = quad.get(j).getAsFloat();
                    for (int j = 0; j < 3; j++) mesh.cells[i * 3 + j] = quad.get(20 + j).getAsInt();
                }
                dome.put(group.getKey(), mesh);
            });
        } catch (IOException failure) {
            throw new IllegalStateException("Could not load the tent", failure);
        }
    }

    @Override
    public boolean shouldRenderOffScreen(Tent.Entity tent) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 256;
    }

    @Override
    public AABB getRenderBoundingBox(Tent.Entity tent) {
        return new AABB(tent.middle()).inflate(4);
    }

    @Override
    public void render(Tent.Entity tent, float partial, PoseStack stack, MultiBufferSource buffers, int packedLight, int overlay) {
        Level level = tent.getLevel();
        if (level == null) return;
        BlockPos middle = tent.middle(), offset = middle.subtract(tent.getBlockPos());
        Direction facing = tent.getBlockState().getValue(Tent.FACING);
        boolean open = tent.getBlockState().getValue(Tent.OPEN);
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(Vec3.atLowerCornerOf(middle));
        stack.pushPose();
        stack.translate(offset.getX(), offset.getY(), offset.getZ());
        stack.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        // In the room, or in the doorway halfway through the wall.
        double ahead = camera.x * facing.getStepX() + camera.z * facing.getStepZ(), aside = camera.x * facing.getStepZ() - camera.z * facing.getStepX();
        if (camera.y > -1 && camera.y < 3 && (Math.abs(ahead) < 2 && Math.abs(aside) < 2 || open && ahead >= 2 && ahead < DOORSTEP && Math.abs(aside) < 1)) {
            room(new Painter(stack.last(), buffers.getBuffer(RenderType.solid())), level, middle, facing, open);
        } else {
            var buffer = buffers.getBuffer(RenderType.cutout());
            dome("always", stack.last(), buffer, level, middle, facing);
            dome(open ? "open" : "closed", stack.last(), buffer, level, middle, facing);
            if (open) {
                dome("dark", stack.last(), buffer, level, middle, facing);
                curtain(stack.last(), buffer, level, middle, facing);
            }
        }
        stack.popPose();
    }

    private void dome(String part, PoseStack.Pose pose, VertexConsumer buffer, Level level, BlockPos middle, Direction facing) {
        Mesh mesh = dome.get(part);
        TextureAtlasSprite cloth = sprite("tent");
        float[] c = mesh.corners;
        BlockPos last = null;
        int packed = 0;
        for (int i = 0; i < mesh.cells.length / 3; i++) {
            BlockPos source = new Tent.Cell(mesh.cells[i * 3], mesh.cells[i * 3 + 1], mesh.cells[i * 3 + 2]).at(middle, facing);
            if (!source.equals(last)) {
                last = source;
                // A block right beside the tent has no light of its own. The air above the roof does.
                packed = LevelRenderer.getLightColor(level, level.getBlockState(source).isSolidRender(level, source) ? middle.above(3) : source);
            }
            int at = i * 20;
            Vector3f normal = new Vector3f(c[at + 10] - c[at], c[at + 11] - c[at + 1], c[at + 12] - c[at + 2])
                .cross(c[at + 15] - c[at + 5], c[at + 16] - c[at + 6], c[at + 17] - c[at + 7]).normalize();
            for (int j = at; j < at + 20; j += 5) {
                buffer.addVertex(pose, c[j], c[j + 1], c[j + 2]).setColor(-1).setUv(cloth.getU(c[j + 3]), cloth.getV(c[j + 4]))
                    .setLight(packed).setNormal(pose, normal.x, normal.y, normal.z);
            }
        }
    }

    /** From outside the open door shows only darkness. At night a light in the room makes it glow. */
    private static void curtain(PoseStack.Pose pose, VertexConsumer buffer, Level level, BlockPos middle, Direction facing) {
        TextureAtlasSprite cloth = sprite("tent_lining");
        float lamp = level.getBrightness(LightLayer.BLOCK, new Tent.Cell(0, 1, 0).at(middle, facing)) / 15F;
        float glow = lamp * Mth.lerp(((ClientLevel) level).getSkyDarken(1), .95F, .1F);
        int packed = glow > 0 ? LightTexture.FULL_BRIGHT : LevelRenderer.getLightColor(level, new Tent.Cell(0, 1, 2).at(middle, facing));
        // Height, distance and half width, in front of the furniture and behind the cloth.
        float[][] rows = {{.04F, 2.35F, 2.55F}, {1.75F, 2.12F, 2.1F}, {2.26F, 1.74F, 1.7F}};
        for (int i = 0; i < 2; i++) {
            float[] low = rows[i], high = rows[i + 1];
            for (float[] c : new float[][]{{-low[2], low[0], low[1]}, {low[2], low[0], low[1]}, {high[2], high[0], high[1]}, {-high[2], high[0], high[1]}}) {
                float up = 1 - .25F * c[1];
                buffer.addVertex(pose, c[0], c[1], c[2]).setColor(.12F + glow * up, .12F + .72F * glow * up, .12F + .3F * glow * up, 1)
                    .setUv(cloth.getU(.5F), cloth.getV(.5F)).setLight(packed).setNormal(pose, 0, 0, 1);
            }
        }
    }

    private int light(int x, int y, int z) {
        if (z == 2 && (x == -1 || x == 0) && y >= 0 && y < 2) return doorway;
        return x < -2 || x > 1 || y < 0 || y > 1 || z < -2 || z > 1 ? -1 : light[(y * 4 + z + 2) * 4 + x + 2];
    }

    /** Smooth light like that of blocks: the average of the free cells of the room that touch this point. */
    private int light(float x, float y, float z) {
        int block = 0, sky = 0, count = 0;
        for (int i = 0; i < 8; i++) {
            int found = light((int) Math.floor(x + ((i & 1) == 0 ? -.5F : .5F)), (int) Math.floor(Math.min(y, 2) + ((i & 2) == 0 ? -.5F : .5F)),
                (int) Math.floor(z + ((i & 4) == 0 ? -.5F : .5F)));
            if (found < 0) continue;
            block += found & 0xFFFF;
            sky += found >>> 16;
            count++;
        }
        return count == 0 ? 0 : sky / count << 16 | block / count;
    }

    private void room(Painter paint, Level level, BlockPos middle, Direction facing, boolean open) {
        for (Tent.Cell cell : Tent.ROOM) {
            BlockPos pos = cell.at(middle, facing);
            light[(cell.y() * 4 + cell.z() + 2) * 4 + cell.x() + 2] = level.getBlockState(pos).isSolidRender(level, pos) ? -1 : LevelRenderer.getLightColor(level, pos);
        }
        doorway = open ? LevelRenderer.getLightColor(level, new Tent.Cell(0, 1, 2).at(middle, facing)) : -1;
        var lining = sprite("tent_lining");
        var tarp = sprite("tent_tarp");
        var pole = sprite("tent_pole");
        for (int a = -2; a < 2; a++) {
            for (int b = -2; b < 2; b++) {
                paint.quad(tarp, UP, a, FLOOR, b + 1, a + 1, FLOOR, b + 1, a + 1, FLOOR, b, a, FLOOR, b);
                float y = a == -2 || a == 1 || b == -2 || b == 1 ? EAVES : TOP;
                paint.quad(lining, DOWN, a, y, b, a + 1, y, b, a + 1, y, b + 1, a, y, b + 1);
            }
            for (int y = 0; y < 3; y++) {
                boolean doorway = y < 2 && (a == -1 || a == 0);
                wall(paint, lining, a, y, Math.min(y + 1, EAVES), 2, !doorway);
                if (doorway && !open) paint.quad(sprite("tent_flap"), ENDS, a + 1, y, 2, a, y, 2, a, y + 1, 2, a + 1, y + 1, 2);
            }
        }
        // The middle of the ceiling is a block higher, like the inside of a dome.
        for (int a = -1; a < 1; a++) wall(paint, lining, a, EAVES, TOP, 1, true);
        if (open) {
            // The thickness of the wall around the doorway.
            for (int y = 0; y < 2; y++) {
                paint.quad(lining, SIDES, -1, y, OUTSIDE, -1, y, 2, -1, y + 1, 2, -1, y + 1, OUTSIDE);
                paint.quad(lining, SIDES, 1, y, 2, 1, y, OUTSIDE, 1, y + 1, OUTSIDE, 1, y + 1, 2);
            }
            for (int a = -1; a < 1; a++) {
                paint.quad(lining, DOWN, a, 2, 2, a + 1, 2, 2, a + 1, 2, OUTSIDE, a, 2, OUTSIDE);
                paint.quad(tarp, UP, a, FLOOR, OUTSIDE, a + 1, FLOOR, OUTSIDE, a + 1, FLOOR, 2, a, FLOOR, 2);
            }
            // The door rolled up above it, and the cord that lets it down again. Both hang in front of pieces that work the door.
            var cord = sprite("tent_cord");
            bar(paint, sprite("tent_flap"), -1.1F, 2.03F, 1.7F, 0, 2.33F, 2);
            bar(paint, sprite("tent_flap"), 0, 2.03F, 1.7F, 1.1F, 2.33F, 2);
            for (float x : new float[]{-.62F, .62F}) bar(paint, tarp, x - .05F, 2.01F, 1.68F, x + .05F, 2.35F, 2);
            bar(paint, cord, -1.3F, 2.14F, 1.88F, -1.1F, 2.19F, 1.93F);
            bar(paint, cord, -1.3F, 1.24F, 1.88F, -1.25F, 2.19F, 1.93F);
            bar(paint, cord, -1.34F, 1.1F, 1.84F, -1.21F, 1.24F, 1.97F);
        }
        for (int x = -2; x <= 2; x += 4) {
            for (int z = -2; z <= 2; z += 4) {
                float inX = x - Math.signum(x) * POLE, inZ = z - Math.signum(z) * POLE;
                for (int y = 0; y < 3; y++) {
                    float top = Math.min(y + 1, EAVES);
                    // The two visible sides, each counterclockwise as seen from the room.
                    if (x * z > 0) {
                        paint.quad(pole, SIDES, inX, y, inZ, inX, y, z, inX, top, z, inX, top, inZ);
                        paint.quad(pole, ENDS, x, y, inZ, inX, y, inZ, inX, top, inZ, x, top, inZ);
                    } else {
                        paint.quad(pole, SIDES, inX, y, z, inX, y, inZ, inX, top, inZ, inX, top, z);
                        paint.quad(pole, ENDS, inX, y, inZ, x, y, inZ, x, top, inZ, inX, top, inZ);
                    }
                }
            }
        }
    }

    /** One tile of all four walls at this distance from the middle. */
    private static void wall(Painter paint, TextureAtlasSprite tile, int a, float low, float high, int away, boolean front) {
        paint.quad(tile, ENDS, a, low, -away, a + 1, low, -away, a + 1, high, -away, a, high, -away);
        paint.quad(tile, SIDES, -away, low, a + 1, -away, low, a, -away, high, a, -away, high, a + 1);
        paint.quad(tile, SIDES, away, low, a, away, low, a + 1, away, high, a + 1, away, high, a);
        if (front) paint.quad(tile, ENDS, a + 1, low, away, a, low, away, a, high, away, a + 1, high, away);
    }

    /** A small box on the front wall. Its back stays hidden. */
    private static void bar(Painter paint, TextureAtlasSprite tile, float x0, float y0, float z0, float x1, float y1, float z1) {
        paint.quad(tile, ENDS, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0);
        paint.quad(tile, SIDES, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
        paint.quad(tile, SIDES, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1);
        paint.quad(tile, UP, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0);
        paint.quad(tile, DOWN, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
    }

    /** Draws one face of a block at a time, with the whole tile on it. Corners run counterclockwise from the lower left. */
    private final class Painter {
        private final PoseStack.Pose pose;
        private final VertexConsumer buffer;

        Painter(PoseStack.Pose pose, VertexConsumer buffer) {
            this.pose = pose;
            this.buffer = buffer;
        }

        void quad(TextureAtlasSprite tile, float shade, float... c) {
            Vector3f normal = new Vector3f(c[6] - c[0], c[7] - c[1], c[8] - c[2]).cross(c[9] - c[3], c[10] - c[4], c[11] - c[5]).normalize();
            // A wall shorter than a block shows only the lower part of its tile.
            float rise = c[10] - c[1], top = rise == 0 ? 0 : 1 - rise;
            for (int i = 0; i < 4; i++) {
                float x = c[i * 3], y = c[i * 3 + 1], z = c[i * 3 + 2];
                // Two surfaces meet here besides the one that is drawn.
                int edges = (Math.abs(x) == 2 ? 1 : 0) + (Math.abs(z) == 2 ? 1 : 0) + (y == 0 || y == FLOOR || y == EAVES || y == TOP ? 1 : 0);
                float bright = shade * (edges > 1 ? CORNER : 1);
                buffer.addVertex(pose, x, y, z).setColor(bright, bright, bright, 1)
                    .setUv(tile.getU(i == 0 || i == 3 ? 0 : 1), tile.getV(i < 2 ? 1 : top)).setLight(light(x, y, z)).setNormal(pose, normal.x, normal.y, normal.z);
            }
        }
    }
}
