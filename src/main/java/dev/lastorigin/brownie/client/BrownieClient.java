package dev.lastorigin.brownie.client;

import com.mojang.logging.LogUtils;
import com.mojang.math.Axis;
import dev.lastorigin.brownie.BrownieShot;
import dev.lastorigin.brownie.BoundEquipment;
import dev.lastorigin.brownie.FieldWorkbench;
import dev.lastorigin.brownie.Ghillie;
import dev.lastorigin.brownie.RifleAmmo;
import dev.lastorigin.brownie.SleepingBag;
import dev.lastorigin.brownie.T2Brownie;
import dev.lastorigin.brownie.Tent;
import java.io.IOException;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderHighlightEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

@Mod(value = T2Brownie.MOD_ID, dist = Dist.CLIENT)
public final class BrownieClient {
    private static final String CATEGORY = "key.categories.lao_t2_brownie";
    private final KeyMapping proneKey = new KeyMapping("key.lao_t2_brownie.prone", GLFW.GLFW_KEY_Z, CATEGORY);
    private final KeyMapping toggle = new KeyMapping("key.lao_t2_brownie.toggle", GLFW.GLFW_KEY_B, CATEGORY);
    private final KeyMapping equipment = new KeyMapping("key.lao_t2_brownie.equipment", GLFW.GLFW_KEY_V, CATEGORY);
    private final KeyMapping reloadKey = new KeyMapping("key.lao_t2_brownie.reload", GLFW.GLFW_KEY_R, CATEGORY);
    private float knee, kneeOld;
    private float reload, reloadOld, reloadWeight, reloadWeightOld;
    private boolean emptyReported;
    // Gait cycles walked so far. Walking backward runs it down. The walk and sprint clips share the same phase.
    private float stride, strideOld;
    private boolean strode;
    private float aim, aimOld;
    private int requested = -1;
    private BrownieModel model;
    private BrownieMotion motion = new BrownieMotion();
    private LocalPlayer owner;
    private boolean enabled = true;
    private boolean prone;
    private boolean attackClicked;
    private Mode activeShot;
    private int started;
    private int nextShot;
    private int step;

    // Lengths of the walk and sprint clips.
    private static final float WALK_TICKS = 16, SPRINT_TICKS = 10;

    private enum Mode {
        STANDING("standing"), RUNNING("running"), PRONE("prone");
        final String id;

        Mode(String id) {
            this.id = id;
        }
    }

    public BrownieClient(IEventBus modBus) {
        modBus.addListener(this::keys);
        modBus.addListener(this::resources);
        modBus.addListener((RegisterClientExtensionsEvent event) ->
            event.registerItem(HungGhillie.extension(() -> model), Ghillie.HOOD, Ghillie.CAPE));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerBlockEntityRenderer(Tent.ENTITY.get(), TentRenderer::new));
        modBus.addListener(new BrownieHud(() -> enabled && model != null, this::reloadProgress, reloadKey::getTranslatedKeyMessage)::register);
        NeoForge.EVENT_BUS.addListener(this::tick);
        NeoForge.EVENT_BUS.addListener(this::attack);
        NeoForge.EVENT_BUS.addListener(this::renderPlayer);
        NeoForge.EVENT_BUS.addListener(this::renderHand);
        NeoForge.EVENT_BUS.addListener(this::openInventory);
        NeoForge.EVENT_BUS.addListener(this::onKey);
        NeoForge.EVENT_BUS.addListener(this::onMouse);
        // The roof of the tent is hidden above the ceiling, so an outline would hang in the air.
        NeoForge.EVENT_BUS.addListener((RenderHighlightEvent.Block event) -> {
            var state = event.getCamera().getEntity().level().getBlockState(event.getTarget().getBlockPos());
            if (state.getBlock() instanceof Tent && Tent.cell(state).y() == 2) event.setCanceled(true);
        });
    }

    private void openInventory(ScreenEvent.Opening event) {
        Minecraft game = Minecraft.getInstance();
        if (!enabled || model == null || game.player == null || game.player.isSpectator()
                || game.player.containerMenu != game.player.inventoryMenu || event.getCurrentScreen() != null
                || event.getNewScreen() == null || event.getNewScreen().getClass() != InventoryScreen.class) return;
        event.setNewScreen(new BrownieInventoryScreen(game.player, () -> model));
    }

    private void protectHiddenTool() {
        Minecraft game = Minecraft.getInstance();
        if (game.screen == null && equipped() && BoundEquipment.selected(owner)) {
            // Do not drop or swap an ordinary tool hidden under the character equipment.
            game.options.keyDrop.consumeClick();
            game.options.keySwapOffhand.consumeClick();
        }
    }

    private void onMouse(InputEvent.MouseButton.Post event) {
        protectHiddenTool();
    }

    private void onKey(InputEvent.Key event) {
        protectHiddenTool();
        // A held key can still generate GLFW repeats after the third press closed the menu.
        Minecraft game = Minecraft.getInstance();
        if (enabled && game.screen == null && event.getAction() == GLFW.GLFW_REPEAT
                && game.options.keyInventory.matches(event.getKey(), event.getScanCode())) {
            game.options.keyInventory.consumeClick();
        }
    }

    private void keys(RegisterKeyMappingsEvent event) {
        event.register(proneKey);
        event.register(toggle);
        event.register(equipment);
        event.register(reloadKey);
    }

    private void resources(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) resources -> {
            try {
                model = new BrownieModel(resources);
            } catch (IOException | RuntimeException failure) {
                model = null;
                LogUtils.getLogger().error("Could not load Brownie animation resources", failure);
            }
        });
    }

    private void announce() {
        owner.displayClientMessage(enabled
            ? Component.translatable("message.lao_t2_brownie.mode",
                Component.translatable(prone ? "message.lao_t2_brownie.prone" : "message.lao_t2_brownie.auto"))
            : Component.translatable("message.lao_t2_brownie.off"), true);
    }

    private boolean moving() {
        return owner.walkAnimation.speed() > 0.035F;
    }

    private void attack(InputEvent.InteractionKeyMappingTriggered event) {
        if (event.isUseItem() && owner != null && Minecraft.getInstance().hitResult instanceof BlockHitResult hit
                && FieldWorkbench.asked(owner, hit.getBlockPos())) {
            // One ingot for one click. Held down, it would use them all up and then open the crafting screen with the empty hand.
            Minecraft.getInstance().options.keyUse.setDown(false);
            // The rifle stays out meanwhile, so its bar can be seen filling up.
            if (BoundEquipment.selected(owner)) event.setSwingHand(false);
            return;
        }
        if (event.isUseItem() && owner != null && BoundEquipment.selected(owner)) {
            select(-1);
            return;
        }
        if (!event.isAttack() || !equipped()) return;
        // The same event covers the initial swing and continued block breaking.
        event.setCanceled(true);
        event.setSwingHand(false);
        attackClicked = true;
    }

    private void select(int slot) {
        requested = slot;
        PacketDistributor.sendToServer(new BoundEquipment.Selection(slot));
        activeShot = null;
        prone = false;
    }

    private void tick(ClientTickEvent.Post event) {
        Minecraft game = Minecraft.getInstance();
        boolean clicked = attackClicked;
        attackClicked = false;
        if (owner != game.player) {
            owner = game.player;
            motion = new BrownieMotion();
            requested = -1;
            knee = kneeOld = 0;
            reload = reloadOld = reloadWeight = reloadWeightOld = 0;
            emptyReported = false;
            stride = strideOld = aim = aimOld = 0;
            strode = false;
            prone = false;
            activeShot = null;
            nextShot = 0;
            clicked = false;
        }
        if (owner != null && !game.isPaused()) {
            if (requested >= 0 && (owner.getInventory().selected != requested || !visible())) select(-1);
            kneeOld = knee;
            if (!BrownieMotion.onLand(owner) || !owner.isAlive()) prone = false;
            motion.tick(owner, prone);
            strideOld = stride;
            if (moving()) {
                // Set off with the feet passing each other, close to the standing pose.
                if (!strode) stride = strideOld = .3F;
                stride += (motion.backward() ? -1 : 1) * (owner.isSprinting() ? 1 / SPRINT_TICKS : 1 / WALK_TICKS);
            }
            strode = moving();
            aimOld = aim;
            aim = equipped() && (activeShot != null || prone) ? Math.min(1, aim + .5F) : Math.max(0, aim - .25F);
            boolean low = owner.isCrouching() && !prone && !owner.isVisuallySwimming() && owner.onGround();
            knee = Mth.approach(knee, low ? 1 : 0, .25F);
            reloadOld = reload;
            reloadWeightOld = reloadWeight;
            boolean reloading = equipped() && RifleAmmo.reloading(owner);
            if (!reloading) reloadWeight = Mth.approach(reloadWeight, 0, .34F);
            else {
                if (reloadWeight < 1) reload = reloadOld = 0;
                reloadWeight = reloadWeightOld = 1;
                reload = Math.min(1, reload + 1F / RifleAmmo.RELOAD_TICKS);
            }
        }
        if (owner == null || game.screen != null || game.getOverlay() != null || game.isPaused() || !game.isWindowActive()) {
            while (toggle.consumeClick() | proneKey.consumeClick() | equipment.consumeClick() | reloadKey.consumeClick()) {
                // Ignore input queued while a menu or another window had focus.
            }
            return;
        }
        while (toggle.consumeClick()) {
            if (requested >= 0 || BoundEquipment.selected(owner)) select(-1);
            enabled = !enabled;
            activeShot = null;
            prone = false;
            announce();
        }
        while (equipment.consumeClick()) {
            if (!visible()) continue;
            if (BoundEquipment.legacyCard(owner)) {
                owner.displayClientMessage(Component.translatable("message.lao_t2_brownie.card"), true);
                continue;
            }
            select(requested >= 0 || BoundEquipment.selected(owner) ? -1 : owner.getInventory().selected);
            owner.displayClientMessage(Component.translatable("message.lao_t2_brownie."
                + (requested >= 0 ? "draw" : "stow")), true);
        }
        while (proneKey.consumeClick()) {
            if (!visible() || !BrownieMotion.onLand(owner)) continue;
            prone = !prone;
            activeShot = null;
            announce();
        }
        while (reloadKey.consumeClick()) {
            if (equipped()) PacketDistributor.sendToServer(new RifleAmmo.Reload());
        }
        if (!equipped() || RifleAmmo.reloading(owner)) {
            activeShot = null;
            return;
        }
        int now = owner.tickCount;
        if (now < nextShot) return;
        if (!clicked && !game.options.keyAttack.isDown()) {
            activeShot = null;
            emptyReported = false;
            return;
        }
        if (RifleAmmo.loaded(owner) == 0 && !owner.hasInfiniteMaterials()) {
            // The server answers an empty shot with a click. Ask once per press.
            if (!emptyReported) PacketDistributor.sendToServer(new BrownieShot(false));
            emptyReported = true;
            activeShot = null;
            return;
        }
        Mode selected = owner.isSprinting() ? Mode.RUNNING : Mode.STANDING;
        if (prone) selected = Mode.PRONE;
        // The running loop contains two shots, one on each alternating step.
        step = selected == Mode.RUNNING && activeShot == Mode.RUNNING ? 1 - step : 0;
        activeShot = selected;
        aim = Math.max(aim, .5F);
        emptyReported = false;
        started = now;
        BrownieShot shot = new BrownieShot(selected == Mode.RUNNING);
        nextShot = now + shot.interval(owner);
        PacketDistributor.sendToServer(shot);
    }

    /** For the HUD: 0 to 1 while reloading, otherwise negative. */
    private float reloadProgress(float partial) {
        return owner != null && RifleAmmo.reloading(owner) ? Mth.lerp(partial, reloadOld, reload) : -1;
    }

    private boolean visible() {
        return enabled && model != null && owner != null && !owner.isInvisible()
            && owner.isAlive() && !owner.isSpectator() && !owner.isSleeping()
            && !owner.isPassenger() && !owner.isFallFlying();
    }

    private boolean equipped() {
        return visible() && BrownieShot.available(owner);
    }

    /**
     * Lays the V2 model down with closed eyes. In a sleeping bag every player shows only a head,
     * because the vanilla pose is made for the height and length of a bed.
     */
    private void renderAsleep(RenderPlayerEvent.Pre event) {
        var player = event.getEntity();
        var bed = player.getSleepingPos().orElse(null);
        var toHead = player.getBedOrientation();
        if (bed == null || toHead == null || toHead.getAxis().isVertical() || player.isInvisible()) return;
        boolean bag = player.level().getBlockState(bed).getBlock() instanceof SleepingBag;
        boolean brownie = player == owner && enabled && model != null;
        if (!bag && !brownie) return;
        float partial = event.getPartialTick(), scale = player.getScale();
        var stack = event.getPoseStack();
        stack.pushPose();
        // From the feet, at the height of the spine. The entity itself settles at different heights on client and server.
        var at = player.getPosition(partial);
        double feet = (bag ? brownie ? 1.36 : 1.57 : 1.52) * scale;
        stack.translate(bed.getX() + .5 - at.x - toHead.getStepX() * feet, bed.getY() + (bag ? .29 : .69) - at.y,
            bed.getZ() + .5 - at.z - toHead.getStepZ() * feet);
        stack.mulPose(Axis.YP.rotationDegrees(90 - toHead.toYRot()));
        stack.mulPose(Axis.ZP.rotationDegrees(90));
        stack.mulPose(Axis.YP.rotationDegrees(270));
        if (brownie) {
            stack.scale(scale * .053F, scale * .053F, scale * .053F);
            // Half the waking pace, as slow breathing.
            model.drawIdle(stack, event.getMultiBufferSource(), event.getPackedLight(), owner, (owner.tickCount + partial) / 40,
                bag ? BrownieModel.Rest.BAG : BrownieModel.Rest.BED);
        } else {
            var skin = event.getRenderer().getTextureLocation((AbstractClientPlayer) player);
            var vanilla = event.getRenderer().getModel();
            var buffer = event.getMultiBufferSource().getBuffer(vanilla.renderType(skin));
            float size = scale * .9375F;
            stack.scale(-size, -size, size);
            stack.translate(0, -1.501F, 0);
            vanilla.head.resetPose();
            vanilla.hat.resetPose();
            vanilla.head.render(stack, buffer, event.getPackedLight(), OverlayTexture.NO_OVERLAY);
            if (player.isModelPartShown(PlayerModelPart.HAT)) {
                vanilla.hat.render(stack, buffer, event.getPackedLight(), OverlayTexture.NO_OVERLAY);
            }
        }
        stack.popPose();
        event.setCanceled(true);
    }

    private void renderPlayer(RenderPlayerEvent.Pre event) {
        if (event.getEntity().isSleeping()) {
            renderAsleep(event);
            return;
        }
        if (event.getEntity() != owner || owner == null) return;
        boolean dying = enabled && model != null && owner.isDeadOrDying() && !owner.isSpectator()
            && !owner.isInvisible() && !owner.isRemoved();
        if (!visible() && !dying) return;
        float partial = event.getPartialTick();
        boolean crawling = !dying && (prone || owner.isVisuallyCrawling());
        boolean armed = !dying && equipped();
        float amount = Mth.lerp(partial, kneeOld, knee);
        float blend = amount*amount*(3-2*amount);
        boolean kneeling = blend > 0 && !crawling && !owner.isVisuallySwimming() && !dying;
        String clip, legs = null;
        float ticks = owner.tickCount + partial;
        if (dying) {
            clip = "idle";
        } else if (armed && activeShot != null) {
            clip = kneeling ? "fire.kneel" : "fire." + activeShot.id;
            ticks = owner.tickCount - started + partial + (kneeling ? 0 : step * 5);
        } else if (armed && prone) {
            clip = "fire.prone";
            ticks = 0;
        } else if (crawling) {
            clip = "idle";
        } else if (kneeling) {
            clip = "kneel";
        } else if (moving()) {
            clip = owner.isSprinting() ? "sprint" : "walk";
            ticks = Mth.lerp(partial, strideOld, stride) * (owner.isSprinting() ? SPRINT_TICKS : WALK_TICKS);
        } else {
            clip = "idle";
        }
        if (clip.equals("fire.standing") && moving()) legs = "rifle.walk";
        var stack = event.getPoseStack();
        stack.pushPose();
        if (owner.isCrouching()) stack.translate(0, owner.getScale() / 8F, 0);
        float aiming = armed ? Mth.lerp(partial, aimOld, aim) : 0;
        float yaw = Mth.rotLerp(partial, owner.yBodyRotO, owner.yBodyRot);
        yaw = crawling || owner.isSwimming() ? owner.getViewYRot(partial)
            : Mth.rotLerp(aiming, yaw, owner.getViewYRot(partial));
        stack.mulPose(Axis.YP.rotationDegrees(180 - yaw));
        float scale = owner.getScale() * .053F;
        stack.scale(scale, scale, scale);
        float swim = armed || dying || crawling || (!owner.isInWater() && !owner.isVisuallySwimming()) ? 0 : owner.getSwimAmount(partial);
        if (swim > 0) {
            // Rotate around the middle of the body, lowering it into the swimming hitbox.
            stack.translate(0, Mth.lerp(swim, 16F, 5.7F), 0);
            float pitch = owner.isInWater() ? owner.getViewXRot(partial) : 0;
            stack.mulPose(Axis.XP.rotationDegrees((-90 - pitch) * swim));
            stack.translate(0, -16, 0);
        }
        var vanilla = event.getRenderer().getModel();
        if (!armed) {
            // PlayerRenderer has set the actual main/offhand poses before RenderPlayerEvent.Pre.
            vanilla.attackTime = owner.getAttackAnim(partial);
            vanilla.prepareMobModel(owner, 0, 0, partial);
            vanilla.setupAnim(owner, owner.walkAnimation.position(partial), owner.walkAnimation.speed(partial),
                owner.tickCount+partial, Mth.wrapDegrees(owner.getViewYRot(partial)-yaw), owner.getViewXRot(partial));
        }
        model.draw(stack, event.getMultiBufferSource(), event.getPackedLight(), owner,
            armed ? "rifle." + clip : clip, ticks / 20F, partial, armed, swim, vanilla, kneeling ? blend : 0, motion.sample(owner, partial, kneeling ? blend : 0, armed, swim),
            Mth.lerp(partial, reloadOld, reload), armed ? Mth.lerp(partial, reloadWeightOld, reloadWeight) : 0,
            new BrownieModel.Look(-owner.getViewXRot(partial), Mth.wrapDegrees(owner.getViewYRot(partial) - yaw), aiming),
            legs, Mth.lerp(partial, strideOld, stride) * WALK_TICKS / 20F);
        stack.popPose();
        event.setCanceled(true);
    }

    private void renderHand(RenderHandEvent event) {
        if (!visible()) return;
        if (event.getHand() != InteractionHand.MAIN_HAND) {
            if (equipped()) event.setCanceled(true);
            return;
        }
        boolean empty = !equipped() && owner.getMainHandItem().isEmpty() && event.getItemStack().isEmpty();
        if (!empty && !equipped()) return;
        var stack = event.getPoseStack();
        stack.pushPose();
        if (empty) {
            int side = owner.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
            float progress = event.getSwingProgress();
            float swing = Mth.sin(Mth.sqrt(progress) * Mth.PI);
            float lift = Mth.sin(Mth.sqrt(progress) * Mth.TWO_PI);
            float reach = Mth.sin(progress * Mth.PI);
            float swim = owner.getSwimAmount(event.getPartialTick());
            float stroke = swim * Mth.cos((owner.tickCount + event.getPartialTick()) * .28F);
            stack.translate(side * (.32 - swing * .19 + stroke * .05),
                -.28 - event.getEquipProgress() * .42 + lift * .155 - swim * .08, -.48 - reach * .28);
            stack.mulPose(Axis.YP.rotationDegrees(side * (24 + 10 * stroke + 25 * swing)));
            stack.mulPose(Axis.ZP.rotationDegrees(-side * 18 * Mth.sin(progress*progress*Mth.PI)));
            stack.mulPose(Axis.XP.rotationDegrees(127 - swing * 22 - lift * 9));
            stack.scale(.061F, .061F, .061F);
            model.drawArm(stack, event.getMultiBufferSource(), event.getPackedLight(), side == 1);
        } else {
            drawEquipment(event);
        }
        stack.popPose();
        event.setCanceled(true);
    }

    private void drawEquipment(RenderHandEvent event) {
        var stack = event.getPoseStack();
        float elapsed = owner.tickCount - started + event.getPartialTick();
        float kick = activeShot == null ? 0 : Math.max(0, 1 - elapsed / 4);
        // Raise the muzzle and roll the underside into view, with a short knock as the magazine seats.
        float at = Mth.lerp(event.getPartialTick(), reloadOld, reload);
        float dip = Mth.lerp(event.getPartialTick(), reloadWeightOld, reloadWeight)
            * Mth.clamp(Math.min(at, 1 - at) * 6, 0, 1);
        dip *= dip * (3 - 2 * dip);
        float knock = dip * Math.max(0, 1 - Math.abs(at - .74F) * 22);
        stack.translate(.30 - .04 * dip, -.38 + .025 * kick - .05 * dip + .035 * knock, -.55 + .07 * kick - .08 * dip);
        stack.mulPose(Axis.YP.rotationDegrees(9 + 16 * dip));
        stack.mulPose(Axis.XP.rotationDegrees(3 + kick * 5 + 24 * dip + 4 * knock));
        stack.mulPose(Axis.ZP.rotationDegrees(-38 * dip));
        stack.scale(.052F, .052F, .052F);
        model.drawEquipment(stack, event.getMultiBufferSource(), event.getPackedLight());
    }
}
