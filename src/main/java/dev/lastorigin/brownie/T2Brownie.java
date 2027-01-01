package dev.lastorigin.brownie;

import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(T2Brownie.MOD_ID)
public final class T2Brownie {
    public static final String MOD_ID = "lao_t2_brownie";
    static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    /** From the first builds and no longer offered. It stays registered so that worlds of that time keep theirs. */
    static final DeferredItem<Item> TEST_CARD = ITEMS.registerSimpleItem("test_card");
    static final DeferredItem<Item> BOUND_RIFLE = ITEMS.registerSimpleItem("bound_rifle", new Item.Properties().durability(RifleAmmo.DURABILITY));
    static final DeferredItem<Item> RIFLE_AMMO = ITEMS.registerSimpleItem("rifle_ammo");

    public T2Brownie(IEventBus modBus) {
        Ghillie.register(modBus);
        SleepingBag.register(modBus);
        Tent.register(modBus);
        FieldWorkbench.register();
        ITEMS.register(modBus);
        BoundEquipment.register(modBus);
        RifleAmmo.register(modBus);
        modBus.addListener(this::addCreativeItem);
        modBus.addListener(BrownieShot::register);
    }

    private void addCreativeItem(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(RIFLE_AMMO);
            event.accept(Ghillie.HOOD);
            event.accept(Ghillie.CAPE);
        } else if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(SleepingBag.ITEM);
            event.accept(Tent.ITEM);
        }
    }
}
