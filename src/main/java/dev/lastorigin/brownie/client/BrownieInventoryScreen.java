package dev.lastorigin.brownie.client;

import static dev.lastorigin.brownie.client.PixelUi.*;
import static net.minecraft.world.inventory.InventoryMenu.*;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

/** Both pages use the player's open menu, including its cursor and crafting grid. */
final class BrownieInventoryScreen extends AbstractContainerScreen<InventoryMenu> {
    private final Supplier<BrownieModel> model;
    private final LocalPlayer player;
    private final Map<Integer,Integer> originalPositions = new HashMap<>();
    private final Cell[] cells = new Cell[SHIELD_SLOT + 1];
    private boolean items, inventoryHeld, rotating, paused;
    private int controlButton = -1;
    private int step, gearWidth, right, barY, bagY, selectedArmor = 1;
    private float yaw = 12;
    private long start = Util.getMillis(), pauseTime;
    private static final String[] PART = {"head","chest","legs","feet"};
    private static final EquipmentSlot[] ARMOR = {
        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    // Coordinates are local to the menu. A null entry has neither visuals nor a hitbox.
    private record Cell(int x, int y, int size) {
        int iconX() { return x+(size-16)/2; }
        int iconY() { return y+(size-16)/2; }
        boolean contains(double mx, double my) {
            return mx>=x && mx<x+size && my>=y && my<y+size;
        }
    }

    BrownieInventoryScreen(LocalPlayer player, Supplier<BrownieModel> model) {
        super(player.inventoryMenu, player.getInventory(), Component.translatable("ui.lao_t2_brownie.gear"));
        this.player = player;
        this.model = model;
        for (Slot slot : menu.slots) originalPositions.put(key(slot.x,slot.y),slot.index);
    }

    private static int key(int x, int y) { return x << 16 | (y & 65535); }
    private static String ui(String id) { return Component.translatable("ui.lao_t2_brownie."+id).getString(); }

    @Override protected void init() {
        imageWidth = Math.min(width-8, 448);
        imageHeight = Math.min(height-8, 254);
        super.init();
        var binding = minecraft.options.keyInventory.getKey();
        inventoryHeld = binding.getType() == InputConstants.Type.KEYSYM && binding.getValue() >= 0
            && InputConstants.isKeyDown(minecraft.getWindow().getWindow(),binding.getValue());
        layout();
    }

    private void layout() {
        java.util.Arrays.fill(cells,null);
        hoveredSlot = null;
        gearWidth = imageWidth*26/100;
        if (!items) {
            for (int i=0;i<4;i++) {
                int x = i<2 ? 12 : imageWidth-gearWidth-12;
                int y = imageHeight/2-43+(i%2)*54;
                cells[ARMOR_SLOT_START+i] = new Cell(x+5,y+7,24);
            }
            return;
        }
        step = Math.min(27,(imageWidth-32)/14);
        right = 22+step*9;
        bagY = imageHeight/2-54;
        barY = bagY+3*step+21;
        for (int i=INV_SLOT_START;i<INV_SLOT_END;i++) {
            int n = i-INV_SLOT_START;
            cells[i] = new Cell(12+n%9*step,bagY+n/9*step,step-1);
        }
        for (int i=USE_ROW_SLOT_START;i<USE_ROW_SLOT_END;i++)
            cells[i] = new Cell(12+(i-USE_ROW_SLOT_START)*step,barY,step-1);
        for (int i=0;i<CRAFT_SLOT_COUNT;i++)
            cells[CRAFT_SLOT_START+i] = new Cell(right+i%2*step,bagY+i/2*step,step-1);
        cells[RESULT_SLOT] = new Cell(imageWidth-12-step,bagY+step/2,step);
        cells[SHIELD_SLOT] = new Cell(right,barY,step-1);
    }

    @Override protected boolean isHovering(int x,int y,int w,int h,double mx,double my) {
        // Vanilla findSlot routes through this overload. Never mutate shared Slot coordinates.
        Integer id = originalPositions.get(key(x,y));
        if (id == null || id >= cells.length || cells[id] == null) return false;
        double u=mx-leftPos, v=my-topPos;
        if (!items) {
            Cell c=cells[id];
            return inside(u,v,c.x-5,c.y-7,gearWidth,38);
        }
        return cells[id].contains(u,v);
    }

    @Override protected void renderSlot(GuiGraphics g,Slot slot) {
        if (slot.index>=cells.length) return;
        Cell c = cells[slot.index];
        if (c==null) return;
        g.pose().pushPose();
        g.pose().translate(c.iconX()-slot.x,c.iconY()-slot.y,0);
        super.renderSlot(g,slot);
        g.pose().popPose();
    }

    @Override protected void renderSlotHighlight(GuiGraphics g,Slot slot,int mx,int my,float partial) {
        Cell c = cells[slot.index];
        if (c!=null) renderSlotHighlight(g,c.iconX(),c.iconY(),0,0x55ffda79);
    }

    @Override protected void renderLabels(GuiGraphics g,int mx,int my) {}

    @Override public void render(GuiGraphics g,int mx,int my,float partial) {
        super.render(g,mx,my,partial);
        renderTooltip(g,mx,my);
    }

    private static boolean inside(double x,double y,int left,int top,int w,int h) {
        return x>=left && x<left+w && y>=top && y<top+h;
    }

    private void changePage(boolean inventory) {
        if (isQuickCrafting || rotating || items==inventory) return;
        items=inventory;
        layout();
    }

    private void advance() {
        if (isQuickCrafting || rotating) return;
        if (items) onClose();
        else changePage(true);
    }

    @Override public boolean keyPressed(int code,int scan,int mods) {
        if (code==GLFW.GLFW_KEY_ESCAPE) return super.keyPressed(code,scan,mods);
        if (minecraft.options.keyInventory.isActiveAndMatches(InputConstants.getKey(code,scan))) {
            if (!inventoryHeld) advance();
            inventoryHeld=true;
            return true;
        }
        return super.keyPressed(code,scan,mods);
    }

    @Override public boolean keyReleased(int code,int scan,int mods) {
        if (minecraft.options.keyInventory.matches(code,scan)) inventoryHeld=false;
        return super.keyReleased(code,scan,mods);
    }

    private boolean canOpenVanilla() {
        if (!menu.getCarried().isEmpty() || isQuickCrafting) return false;
        for (int i=CRAFT_SLOT_START;i<CRAFT_SLOT_END;i++) if (menu.getSlot(i).hasItem()) return false;
        return true;
    }

    @Override public boolean mouseClicked(double mx,double my,int button) {
        double x=mx-leftPos, y=my-topPos;
        if (minecraft.options.keyInventory.matchesMouse(button)) {
            controlButton=button;
            advance();
            return true;
        }
        if (button==0 && !isQuickCrafting) {
            controlButton=button;
            if (inside(x,y,22,6,63,19)) { changePage(false); return true; }
            if (inside(x,y,87,6,65,19)) { changePage(true); return true; }
            if (inside(x,y,imageWidth-50,imageHeight-24,44,17)) { onClose(); return true; }
            if (inside(x,y,imageWidth-123,imageHeight-24,71,17)) { advance(); return true; }
            if (items && inside(x,y,8,imageHeight-24,104,17)) {
                if (canOpenVanilla()) minecraft.setScreen(new InventoryScreen(player));
                return true;
            }
            if (!items) {
                if (inside(x,y,8,imageHeight-24,44,17)) { yaw=0; return true; }
                if (inside(x,y,54,imageHeight-24,54,17)) {
                    if (paused) start+=Util.getMillis()-pauseTime;
                    else pauseTime=Util.getMillis();
                    paused=!paused;
                    return true;
                }
                if (inside(x,y,imageWidth/2-49,45,98,imageHeight-74) && menu.getCarried().isEmpty()) {
                    rotating=true;
                    return true;
                }
                for (int i=0;i<4;i++) {
                    Cell c=cells[ARMOR_SLOT_START+i];
                    if (inside(x,y,c.x-5,c.y-7,gearWidth,38)) selectedArmor=i;
                }
            }
            controlButton=-1;
        }
        return super.mouseClicked(mx,my,button);
    }

    @Override public boolean mouseDragged(double mx,double my,int button,double dx,double dy) {
        if (rotating) { yaw = (yaw+(float)dx*1.7F)%360; return true; }
        if (controlButton==button) return true;
        return super.mouseDragged(mx,my,button,dx,dy);
    }

    @Override public boolean mouseReleased(double mx,double my,int button) {
        if (button==controlButton) {
            rotating=false;
            controlButton=-1;
            return true;
        }
        return super.mouseReleased(mx,my,button);
    }

    @SuppressWarnings("deprecation") // 1.21.1 GuiGraphics uses drawManaged for batching.
    @Override protected void renderBg(GuiGraphics g,float partial,int mx,int my) {
        g.pose().pushPose();
        g.pose().translate(leftPos,topPos,0);
        int x=mx-leftPos, y=my-topPos;
        // Batch the many one-pixel bevels and line segments before drawing the 3D preview.
        g.drawManaged(()->{
            panel(g,0,0,imageWidth,imageHeight,false);
            bevel(g,4,27,imageWidth-8,imageHeight-54,0xff14252a,INK,EDGE);
            chrome(g,x,y);
            if (items) renderItems(g,x,y);
            else renderGear(g,x,y);
        });
        if (!items) renderPreview(g);
        g.pose().popPose();
    }

    private void button(GuiGraphics g,int x,int y,int w,String label,boolean active,boolean hover) {
        panel(g,x,y,w,17,active||hover);
        g.drawCenteredString(font,fit(label,w-6),x+w/2,y+5,active||hover?GOLD:TEXT);
    }

    private String fit(String str,int width) {
        if (font.width(str)<=width) return str;
        return font.plainSubstrByWidth(str,Math.max(0,width-font.width("..")))+"..";
    }

    private void chrome(GuiGraphics g,int x,int y) {
        for (int i=0;i<3;i++) {
            g.fill(7+i*2,10+i,19-i*2,12+i,GOLD);
            g.fill(7+i*2,15+i,19-i*2,17+i,GOLD);
        }
        button(g,22,7,63,"01 "+ui("gear"),!items,inside(x,y,22,6,63,19));
        button(g,87,7,65,"02 "+ui("items"),items,inside(x,y,87,6,65,19));
        String hp = "HP "+Mth.ceil(player.getHealth())+"/"+Mth.ceil(player.getMaxHealth());
        String def = ui("armor")+" "+player.getArmorValue();
        int end=imageWidth-10-font.width(def), hpWidth=Math.min(font.width(hp),end-171);
        g.drawString(font,def,end,12,TEXT);
        int hpX=end-12-hpWidth;
        g.drawString(font,fit(hp,hpWidth),hpX,12,MINT);
        if (hpX>194)
            meter(g,160,12,hpX-166,7,player.getHealth()/player.getMaxHealth(),MINT);
        int bottom=imageHeight-23;
        String invKey=minecraft.options.keyInventory.getTranslatedKeyMessage().getString();
        button(g,imageWidth-123,bottom,71,invKey+"  "+ui(items?"close":"items"),false,
            inside(x,y,imageWidth-123,bottom,71,17));
        button(g,imageWidth-50,bottom,44,"Esc",false,inside(x,y,imageWidth-50,bottom,44,17));
        if (items) {
            button(g,8,bottom,104,ui(minecraft.gameMode.hasInfiniteItems()?"creative":"vanilla"),false,
                canOpenVanilla() && inside(x,y,8,bottom,104,17));
            if (!canOpenVanilla()) g.fill(9,bottom+1,111,bottom+16,0x97081115);
        } else {
            button(g,8,bottom,44,ui("front"),false,inside(x,y,8,bottom,44,17));
            button(g,54,bottom,54,ui(paused?"play":"pause"),paused,inside(x,y,54,bottom,54,17));
            if (imageWidth>358)g.drawCenteredString(font,ui("rotate"),imageWidth/2,bottom+5,DIM);
        }
    }

    private static void heading(GuiGraphics g,net.minecraft.client.gui.Font f,int x,int y,int w,String text) {
        g.fill(x,y,x+2,y+8,MINT);
        g.drawString(f,text,x+6,y,TEXT);
        g.fill(x,y+11,x+w,y+12,EDGE);
    }

    private void renderItems(GuiGraphics g,int mx,int my) {
        int count=0;
        for(int i=INV_SLOT_START;i<INV_SLOT_END;i++) if (menu.getSlot(i).hasItem()) count++;
        int span=9*step-1;
        heading(g,font,12,bagY-16,span,ui("items"));
        String capacity=count+"/27";
        g.drawString(font,capacity,12+span-font.width(capacity),bagY-16,MINT);
        heading(g,font,12,barY-16,span,ui("hotbar"));
        int w=imageWidth-right-12;
        heading(g,font,right,bagY-16,w,ui("craft"));
        heading(g,font,right,barY-16,w,ui("offhand"));
        for(int i=0;i<cells.length;i++) {
            Cell c=cells[i];
            if(c==null) continue;
            boolean hot=i>=USE_ROW_SLOT_START && i<USE_ROW_SLOT_END;
            boolean current=hot && player.getInventory().selected==i-USE_ROW_SLOT_START;
            well(g,c.x,c.y,c.size,current || c.contains(mx,my));
            if (hot) g.drawCenteredString(font,Integer.toString(i-USE_ROW_SLOT_START+1),
                c.x+c.size/2,c.y+c.size+3,current?GOLD:DIM);
        }
        int center=(right+2*step+cells[RESULT_SLOT].x)/2;
        int y=bagY+step;
        g.fill(center-6,y-1,center+5,y+1,MINT);
        for(int i=0;i<5;i++) {
            g.fill(center+3-i,y-1-i,center+5-i,y+1-i,MINT);
            g.fill(center+3-i,y-1+i,center+5-i,y+1+i,MINT);
        }
        ItemStack result=menu.getSlot(RESULT_SLOT).getItem();
        if (!result.isEmpty()) g.drawString(font,fit(result.getHoverName().getString(),w),right,bagY+step*2+5,MINT);
        describe(g,menu.getSlot(SHIELD_SLOT).getItem(),right+step+4,barY+2,w-step-4);
    }

    private void describe(GuiGraphics g,ItemStack stack,int x,int y,int w) {
        String name=stack.isEmpty()?ui("empty"):stack.getHoverName().getString();
        g.drawString(font,fit(name,w),x,y,stack.isEmpty()?DIM:TEXT);
        if(stack.isDamageableItem()) {
            float health=1F-stack.getDamageValue()/(float)stack.getMaxDamage();
            meter(g,x,y+11,w,5,health,health<.2F?0xffff6848:MINT);
        }
    }

    private static String armorBonus(ItemStack stack, EquipmentSlot part) {
        if (stack.isEmpty()) return "";
        double[] value={0};
        stack.forEachModifier(part,(type,modifier)->{
            if (type.equals(Attributes.ARMOR) && modifier.operation()==AttributeModifier.Operation.ADD_VALUE)
                value[0]+=modifier.amount();
        });
        if (value[0]==0) return "";
        String amount = value[0]==(int)value[0] ? Integer.toString((int)value[0]) : Double.toString(value[0]);
        return (value[0]>0 ? "+" : "")+amount;
    }

    private void renderGear(GuiGraphics g,int mx,int my) {
        int mid=imageWidth/2, floor=imageHeight-40, h=floor-51;
        // A stepped scope and floor ring, using only integer grid coordinates.
        int radius=Math.min(h/2,mid-gearWidth-15);
        for (int i=0;i<72;i++) {
            double a=i*Math.PI/36;
            int px=mid+(int)Math.round(Math.cos(a)*radius);
            int py=floor-h/2+(int)Math.round(Math.sin(a)*radius);
            g.fill(px,py,px+2,py+2,i%9==0?EDGE:0xff2a474a);
        }
        for (int i=7;i>=0;i--) {
            int half=(int)Math.round(Math.sqrt(1-i*i/64D)*radius*.72);
            g.fill(mid-half,floor-i,mid+half,floor+i+1,0xff0b191e);
            g.fill(mid-half,floor-i,mid-half+3,floor-i+1,EDGE);
            g.fill(mid+half-3,floor+i,mid+half,floor+i+1,EDGE);
        }
        g.fill(mid-32,34,mid-9,46,GOLD);
        g.drawString(font,"T-2",mid-29,36,INK,false);
        g.drawString(font,"BROWNIE",mid-5,36,TEXT);
        int headerY=imageHeight/2-61;
        heading(g,font,12,headerY,gearWidth,ui("upper"));
        heading(g,font,imageWidth-gearWidth-12,headerY,gearWidth,ui("lower"));
        for (int i=0;i<4;i++) {
            int id=ARMOR_SLOT_START+i;
            Cell c=cells[id];
            int x=c.x-5, y=c.y-7;
            boolean active=inside(mx,my,x,y,gearWidth,38) || i==selectedArmor;
            int sign=i<2 ? 1 : -1;
            int endY=floor-Math.round(h*switch(i){case 0->.84f;case 1->.61f;case 2->.25f;default->.07f;});
            int startX=i<2?x+gearWidth:x;
            int endX=mid-sign*Math.round(h*(i==1?.26F:.20F));
            int color=active?GOLD:EDGE;
            int len=Math.abs(endX-startX);
            int pad=Math.min(9,len/5), span=Math.max(1,len-2*pad);
            for(int j=0;j<len;j++) {
                int px=startX+j*sign;
                int py=y+19+(endY-y-19)*Mth.clamp(j-pad,0,span)/span;
                int ny=y+19+(endY-y-19)*Mth.clamp(j+1-pad,0,span)/span;
                g.fill(px,Math.min(py,ny),px+1,Math.max(py,ny)+1,color);
            }
            g.fill(endX-1,endY-1,endX+2,endY+2,color);
            panel(g,x,y,gearWidth,38,active);
            well(g,c.x,c.y,c.size,active);
            ItemStack stack=menu.getSlot(id).getItem();
            String part=ui(PART[i]), bonus=armorBonus(stack,ARMOR[i]);
            g.drawString(font,part,x+33,y+5,active?GOLD:MINT);
            if (!bonus.isEmpty() && font.width(part)+font.width(bonus)<=gearWidth-40)
                g.drawString(font,bonus,x+gearWidth-5-font.width(bonus),y+5,active?GOLD:MINT);
            describe(g,stack,x+33,y+16,gearWidth-38);
        }
    }

    private void renderPreview(GuiGraphics g) {
        BrownieModel current=model.get();
        if (current==null) return;
        float scale=(imageHeight-91)/35F;
        g.pose().pushPose();
        try {
            g.pose().translate(imageWidth/2F,imageHeight-40,55);
            g.pose().scale(-scale,-scale,-scale);
            g.pose().mulPose(Axis.YP.rotationDegrees(yaw));
            Lighting.setupForEntityInInventory();
            float time=((paused?pauseTime:Util.getMillis())-start)%3000L/1000F;
            current.drawIdle(g.pose(),g.bufferSource(),player,time);
            g.flush();
        } finally {
            Lighting.setupFor3DItems();
            g.pose().popPose();
        }
    }
}
