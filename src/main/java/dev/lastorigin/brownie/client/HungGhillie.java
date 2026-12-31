package dev.lastorigin.brownie.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.function.Supplier;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

/** A ghillie piece on an armor stand: the hood and cape of the V2 model instead of a flat layer. */
final class HungGhillie extends Model {
    private final BrownieModel brownie;
    private final EquipmentSlot slot;
    private final float size;

    private HungGhillie(BrownieModel brownie, EquipmentSlot slot, boolean small) {
        super(RenderType::armorCutoutNoCull);
        this.brownie = brownie;
        this.slot = slot;
        size = small ? .5F : 1;
    }

    static IClientItemExtensions extension(Supplier<BrownieModel> brownie) {
        return new IClientItemExtensions() {
            @Override
            public Model getGenericArmorModel(LivingEntity wearer, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
                return wearer instanceof ArmorStand stand && brownie.get() != null ? new HungGhillie(brownie.get(), slot, stand.isSmall()) : original;
            }
        };
    }

    @Override
    public void renderToBuffer(PoseStack stack, VertexConsumer buffer, int light, int overlay, int color) {
        stack.pushPose();
        // Vanilla models hang upside down from the neck. Back to the feet, then up until the shoulders rest on the crossbar.
        stack.translate(0, 1.501F, 0);
        stack.scale(-size, -size, size);
        stack.translate(0, .19F, 0);
        stack.scale(.056F, .056F, .056F);
        brownie.drawClothes(slot, stack, buffer, light);
        stack.popPose();
    }
}
