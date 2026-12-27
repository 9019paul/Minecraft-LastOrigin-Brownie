package dev.lastorigin.brownie.client;

import com.google.gson.JsonObject;
import dev.lastorigin.brownie.Tent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.IDynamicBakedModel;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.geometry.IGeometryBakingContext;
import net.neoforged.neoforge.client.model.geometry.IGeometryLoader;
import net.neoforged.neoforge.client.model.geometry.IUnbakedGeometry;
import net.neoforged.neoforge.client.model.pipeline.QuadBakingVertexConsumer;
import org.joml.Vector3f;

/**
 * The tent mesh from models/block/tent.json. Its sloped quads are listed under the cell that draws them, separately for the
 * lowered and the rolled up door. The texture is already shaded, so the game must not shade the slopes again.
 */
record TentModel(JsonObject quads) implements IUnbakedGeometry<TentModel> {
    static final IGeometryLoader<TentModel> LOADER = (json, context) -> new TentModel(json.getAsJsonObject("quads"));

    @Override
    public BakedModel bake(IGeometryBakingContext context, ModelBaker baker, Function<Material, TextureAtlasSprite> sprites,
                           ModelState state, ItemOverrides overrides) {
        var cloth = sprites.apply(context.getMaterial("tent"));
        List<List<BakedQuad>> baked = new ArrayList<>();
        for (int side = 0; side < 4; side++) {
            for (String door : new String[]{"closed", "open"}) {
                for (Tent.Cell cell : Tent.CELLS) {
                    List<BakedQuad> piece = new ArrayList<>();
                    for (String group : new String[]{"always", door}) {
                        var list = quads.getAsJsonObject(group).getAsJsonArray(cell.x() + "," + cell.y() + "," + cell.z());
                        if (list == null) continue;
                        for (var quad : list) {
                            float[] v = new float[20];
                            for (int i = 0; i < v.length; i++) v[i] = quad.getAsJsonArray().get(i).getAsFloat();
                            piece.add(quad(v, cell, Direction.from2DDataValue(side), cloth));
                        }
                    }
                    baked.add(List.copyOf(piece));
                }
            }
        }
        return new Baked(baked, sprites.apply(context.getMaterial("particle")));
    }

    private static BakedQuad quad(float[] v, Tent.Cell cell, Direction facing, TextureAtlasSprite cloth) {
        Vector3f[] corners = new Vector3f[4];
        for (int i = 0; i < 4; i++) {
            float x = v[i * 5] - cell.x(), y = v[i * 5 + 1] - cell.y(), z = v[i * 5 + 2] - cell.z();
            corners[i] = switch (facing) {
                case WEST -> new Vector3f(1 - z, y, x);
                case NORTH -> new Vector3f(1 - x, y, 1 - z);
                case EAST -> new Vector3f(z, y, 1 - x);
                default -> new Vector3f(x, y, z);
            };
        }
        // The diagonals also work for a triangle, whose last corner is repeated.
        Vector3f normal = new Vector3f(corners[2]).sub(corners[0]).cross(new Vector3f(corners[3]).sub(corners[1])).normalize();
        var baker = new QuadBakingVertexConsumer();
        baker.setSprite(cloth);
        baker.setDirection(Direction.getNearest(normal.x, normal.y, normal.z));
        baker.setShade(false);
        baker.setHasAmbientOcclusion(false);
        for (int i = 0; i < 4; i++) {
            baker.addVertex(corners[i].x, corners[i].y, corners[i].z).setColor(-1)
                .setUv(cloth.getU(v[i * 5 + 3]), cloth.getV(v[i * 5 + 4])).setNormal(normal.x, normal.y, normal.z);
        }
        return baker.bakeQuad();
    }

    private record Baked(List<List<BakedQuad>> pieces, TextureAtlasSprite particle) implements IDynamicBakedModel {
        @Override
        public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random, ModelData data, RenderType type) {
            if (state == null || side != null) return List.of();
            int variant = state.getValue(Tent.FACING).get2DDataValue() * 2 + (state.getValue(Tent.OPEN) ? 1 : 0);
            return pieces.get(variant * Tent.CELLS.size() + state.getValue(Tent.PART));
        }

        @Override
        public boolean useAmbientOcclusion() {
            return false;
        }

        @Override
        public boolean isGui3d() {
            return false;
        }

        @Override
        public boolean usesBlockLight() {
            return false;
        }

        @Override
        public boolean isCustomRenderer() {
            return false;
        }

        @Override
        public TextureAtlasSprite getParticleIcon() {
            return particle;
        }

        @Override
        public ItemOverrides getOverrides() {
            return ItemOverrides.EMPTY;
        }
    }
}
