package dev.lastorigin.brownie;

import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Hood and dorongi, a straw rain cape. Worn together they shorten the range at which hostile mobs notice the wearer. */
public final class Ghillie {
    // R06 balance, listed in SPEC_V0.1.md. Vanilla sneaking multiplies this by a further 0.8.
    static final double VISIBILITY = .5;
    private static final int DURABILITY = 5;

    private static final DeferredRegister<ArmorMaterial> MATERIALS =
        DeferredRegister.create(Registries.ARMOR_MATERIAL, T2Brownie.MOD_ID);
    private static final Holder<ArmorMaterial> MATERIAL = MATERIALS.register("ghillie", () -> new ArmorMaterial(
        Map.of(ArmorItem.Type.HELMET, 1, ArmorItem.Type.CHESTPLATE, 2), 15, SoundEvents.ARMOR_EQUIP_LEATHER,
        () -> Ingredient.of(Items.VINE),
        // Only the ordinary player model uses this layer. The V2 model draws its own geometry.
        List.of(new ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath(T2Brownie.MOD_ID, "ghillie"))), 0, 0));
    public static final DeferredItem<ArmorItem> HOOD = piece("ghillie_hood", ArmorItem.Type.HELMET);
    public static final DeferredItem<ArmorItem> CAPE = piece("ghillie_cape", ArmorItem.Type.CHESTPLATE);

    private Ghillie() {}

    private static DeferredItem<ArmorItem> piece(String id, ArmorItem.Type type) {
        return T2Brownie.ITEMS.register(id, () -> new ArmorItem(MATERIAL, type,
            new Item.Properties().durability(type.getDurability(DURABILITY))) {
            // On an armor stand client/HungGhillie draws the pieces of the V2 model, which have their own texture.
            @Override
            public ResourceLocation getArmorTexture(ItemStack stack, Entity wearer, EquipmentSlot slot, ArmorMaterial.Layer layer, boolean inner) {
                return wearer instanceof ArmorStand ? ResourceLocation.fromNamespaceAndPath(T2Brownie.MOD_ID, "textures/entity/ghillie.png") : null;
            }
        });
    }

    static void register(IEventBus bus) {
        MATERIALS.register(bus);
        NeoForge.EVENT_BUS.addListener(Ghillie::visibility);
    }

    /** Whether the ghillie piece for this slot is worn. */
    public static boolean worn(LivingEntity wearer, EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> wearer.getItemBySlot(slot).is(HOOD.get());
            case CHEST -> wearer.getItemBySlot(slot).is(CAPE.get());
            default -> false;
        };
    }

    // Mobs ask for this only while looking for a new target. One that is already chasing or was hit does not forget.
    private static void visibility(LivingEvent.LivingVisibilityEvent event) {
        var looking = event.getLookingEntity();
        if (looking instanceof Enemy && !looking.getType().is(Tags.EntityTypes.BOSSES)
                && worn(event.getEntity(), EquipmentSlot.HEAD) && worn(event.getEntity(), EquipmentSlot.CHEST)) {
            event.modifyVisibility(VISIBILITY);
        }
    }
}
