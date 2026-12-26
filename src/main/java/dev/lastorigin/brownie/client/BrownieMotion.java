package dev.lastorigin.brownie.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.UseAnim;
import org.joml.Vector3f;

/** V2 visual layers. Samples the local player's movement without changing physics or inventory. */
final class BrownieMotion {
    private float distance, previousDistance, walk, walkOld, down, downOld, air, airOld, fall, fallOld;
    private float landing, landingOld, strength, vertical, bite, biteOld;
    private float sideStep, sideOld;
    private int offGround;
    private boolean backward;
    private InteractionHand foodHand = InteractionHand.MAIN_HAND;

    private static float ease(float value) {
        float t = Mth.clamp(value, 0, 1);
        return t*t*(3-2*t);
    }

    static boolean onLand(LocalPlayer p) {
        return !p.isInWaterOrBubble() && !p.isInLava() && !p.getAbilities().flying
            && !p.isPassenger() && !p.onClimbable() && !p.isFallFlying() && !p.isSleeping();
    }

    /** Direction of the last step, relative to the body. */
    boolean backward() { return backward; }

    void tick(LocalPlayer p, boolean prone) {
        previousDistance=distance;
        walkOld=walk; downOld=down; airOld=air; fallOld=fall; landingOld=landing;
        biteOld=bite; sideOld=sideStep;
        boolean land=onLand(p);
        float dx=(float)(p.getX()-p.xo), dz=(float)(p.getZ()-p.zo);
        float speed=Mth.sqrt(dx*dx+dz*dz);
        float yaw=p.yBodyRot*Mth.DEG_TO_RAD;
        float ahead=dz*Mth.cos(yaw)-dx*Mth.sin(yaw);
        float lateral=dx*Mth.cos(yaw)+dz*Mth.sin(yaw);
        boolean low=land && (prone || p.isVisuallyCrawling());
        down=Mth.approach(down,low ? 1 : 0, .125F);
        boolean moving=speed>.003F && speed<1 && (p.onGround() || p.isVisuallyCrawling());
        walk=Mth.approach(walk, moving ? 1 : 0, .25F);
        if (moving) {
            backward=ahead < -speed*.5F;
            float direction=backward ? -1 : 1;
            distance+=direction*Math.min(speed,low ? .12F : .20F);
            sideStep=Mth.approach(sideStep, direction*lateral/speed, .35F);
        }
        landing=Math.max(0,landing-1);
        if (!land || p.isVisuallyCrawling() || !p.isAlive()) {
            offGround=0;
            air=landing=fall=0;
        } else if (!p.onGround()) {
            offGround++;
            vertical=(float)(p.getY()-p.yo);
            air=Mth.approach(air,1,.45F);
            fall=Mth.approach(fall,vertical<.025F ? 1 : 0, .28F);
        } else {
            if (offGround>2 && vertical<-.07F) {
                strength=Mth.clamp(-vertical*2.7F,.35F,1);
                landing=landingOld=7;
            }
            offGround=0;
            air=Mth.approach(air,0,.5F);
            fall=0;
        }
        boolean eating=p.isUsingItem() && (p.getUseItem().getUseAnimation()==UseAnim.EAT
            || p.getUseItem().getUseAnimation()==UseAnim.DRINK);
        if (eating) foodHand=p.getUsedItemHand();
        bite=Mth.approach(bite,eating?1:0,.22F);
    }

    Pose sample(LocalPlayer p, float partial, float knee, boolean armed, float swim) {
        float ground=1-swim;
        float crawl=ease(Mth.lerp(partial,downOld,down))*ground;
        float inAir=ease(Mth.lerp(partial,airOld,air))*(1-crawl)*ground;
        float stride=ease(Mth.lerp(partial,walkOld,walk));
        float lowWalk=knee*stride*(1-crawl)*(1-inAir)*ground;
        float t=1-Mth.lerp(partial,landingOld,landing)/7F;
        float compress=(t<.29F?ease(t/.29F):ease((1-t)/.71F))*strength*(1-crawl)*(1-knee)*ground;
        float d=Mth.lerp(partial,previousDistance,distance);
        float hit=p.hurtTime>0 ? Mth.clamp((p.hurtTime-partial)/Math.max(1,p.hurtDuration),0,1) : 0;
        float death=p.isDeadOrDying()?Math.min(1,(p.deathTime+partial)/18F):0;
        int foodSide=(p.getMainArm()==HumanoidArm.RIGHT)==(foodHand==InteractionHand.MAIN_HAND)?1:-1;
        float food=ease(Mth.lerp(partial,biteOld,bite))*ground*(1-crawl);
        float chew=Mth.sin((p.getTicksUsingItem()+partial)*1.52F);
        return new Pose(d,lowWalk,crawl,stride,inAir,ease(Mth.lerp(partial,fallOld,fall)),compress,
            Mth.sin(hit*Mth.PI)*hit*1.65F,death,food,foodSide,chew,armed,Mth.lerp(partial,sideOld,sideStep),
            Mth.sin((p.tickCount+partial)*.112F),p.getMainArm()==HumanoidArm.RIGHT,p.swingingArm,
            p.getAttackAnim(partial)>0,p.isUsingItem(),p.getUsedItemHand());
    }

    record Pose(float distance, float sneak, float crawl, float stride, float air, float fall,
                float land, float hurt, float death, float food, int foodSide, float chew,
                boolean armed, float lateral, float breath, boolean rightMain,
                InteractionHand swingHand, boolean swinging, boolean using, InteractionHand useHand) {
        // Absolute angles are in V2's editor axes. Lower-leg rotations preserve the authored hinge.
        private static void target(Vector3f a,float weight,float x,float y,float z) {
            a.set(Mth.lerp(weight,a.x,x),Mth.lerp(weight,a.y,y),Mth.lerp(weight,a.z,z));
        }
        private static void shin(Vector3f a,Vector3f pos,float weight,float angle,float roll) {
            target(a,weight,angle,0,roll);
            float rad=angle*Mth.DEG_TO_RAD;
            target(pos,weight,-1.9F*Mth.sin(rad)*Mth.sin(roll*Mth.DEG_TO_RAD),
                1.9F*Mth.sin(rad)*Mth.cos(roll*Mth.DEG_TO_RAD),1.9F*(1-Mth.cos(rad)));
        }

        // Solve hip and knee from the desired ankle position. During stance the sole stays level.
        private static void leg(String bone,Vector3f a,Vector3f pos,float weight,float hip,
                                float step,float lift,float spread) {
            float height=hip-1.4F-lift;
            float bend=(float)Math.acos(Mth.clamp((height*height+step*step-5.2F*5.2F-5.4F*5.4F)/(2*5.2F*5.4F),-1,1));
            float thigh=(float)(Math.atan2(step,height)+Math.atan2(5.4*Math.sin(bend),5.2+5.4*Math.cos(bend)));
            if (bone.startsWith("leg_bot_")) shin(a,pos,weight,-bend*Mth.RAD_TO_DEG,0);
            else if (bone.startsWith("leg_")) target(a,weight,thigh*Mth.RAD_TO_DEG,0,spread);
            else target(a,weight,(bend-thigh)*Mth.RAD_TO_DEG,0,-spread);
        }

        void apply(String bone,Vector3f a,Vector3f pos) {
            if (bone.equals("root")) {
                float cycle=distance*Mth.TWO_PI/.88F;
                if(sneak>0) target(pos,sneak,.32F*Mth.cos(cycle),-3.18F+.18F*Mth.cos(2*cycle),0);
                if(air>0) target(pos,air,0,0,0);
                if(land>0) target(pos,land,0,-2.8F,.28F);
                if(crawl>0) {
                    float pull=distance*Mth.TWO_PI/1.38F;
                    target(pos,crawl,.29F*stride*Mth.cos(pull),-9.64F+.12F*stride*Mth.sin(2*pull),
                        .32F*stride*Mth.sin(2*pull));
                }
                if(death>0) {
                    float fold=ease(death/.38F);
                    float roll=ease((death-.17F)/.83F);
                    float angle=roll*89;
                    float hip=12-4.2F*fold;
                    // Pivot the fall near the pelvis, moving the support point to the side of the body.
                    float y=hip*Mth.cos(angle*Mth.DEG_TO_RAD)+5.35F*Mth.sin(angle*Mth.DEG_TO_RAD);
                    target(pos,fold,12*Mth.sin(angle*Mth.DEG_TO_RAD)-roll*6,y-12*Mth.cos(angle*Mth.DEG_TO_RAD),0);
                    target(a,fold,0,0,angle);
                }
                return;
            }
            boolean left=bone.endsWith("_left");
            int s=left?-1:1;
            boolean leg=bone.startsWith("leg_")||bone.startsWith("foot_");
            boolean arm=bone.startsWith("arm_")||bone.startsWith("hand_");
            boolean body=bone.equals("torso"), head=bone.equals("head");
            if(!leg && !arm && !body && !head && !bone.startsWith("coat_flap_")) return;
            InteractionHand hand=left!=rightMain ? InteractionHand.MAIN_HAND:InteractionHand.OFF_HAND;
            boolean free=!armed && !(swinging && swingHand==hand) && !(using && useHand==hand);
            boolean fore=bone.startsWith("arm_bot_"), palm=bone.startsWith("hand_");
            if(sneak>0) {
                float cycle=distance*Mth.TWO_PI/.88F;
                float wave=s*Mth.sin(cycle);
                float step=s*(float)(2/Math.PI*Math.asin(Mth.sin(cycle)));
                float lift=Math.max(0,s*Mth.cos(cycle));
                if(leg) leg(bone,a,pos,sneak,8.82F+.18F*Mth.cos(2*cycle),
                    step*4.1F*(1-.68F*Math.abs(lateral)),lift*lift*1.15F,s*2+step*lateral*17);
                if(body) target(a,sneak,-21,5*Mth.sin(cycle),2*Mth.cos(cycle));
                if(head) a.add(15*sneak,-4*Mth.sin(cycle)*sneak,0);
                if(arm && free) target(a,sneak,palm?-5:fore?37+6*wave:29-18*wave,0,palm?0:s*9);
                if(bone.startsWith("coat_flap_")) target(a,sneak,-14,0,s*5);
            }
            if(air>0) {
                float lead=s*Mth.cos(distance*4);
                if(leg) {
                    if(bone.startsWith("leg_bot_")) shin(a,pos,air,Mth.lerp(fall,-57-18*lead,-24+9*lead),0);
                    else if(bone.startsWith("leg_"))target(a,air,Mth.lerp(fall,31+23*lead,12-8*lead),0,s*5);
                    else target(a,air,-9+fall*5,0,0);
                }
                if(body)target(a,air,-7+fall*10,0,lead*2);
                if(head)a.x-=6*air*fall;
                if(arm && free)target(a,air,palm?0:fore?18:6-24*lead*(1-fall),0,palm?0:s*(19+fall*25));
                if(bone.startsWith("coat_flap_"))a.x+=air*(10+fall*16);
            }
            if(land>0) {
                if(leg)leg(bone,a,pos,land,9.2F,s*.8F,0,s*5);
                if(body)a.x-=18*land;
                if(head)a.x+=10*land;
                if(arm && free && !palm)a.x+=(fore?15:22)*land;
            }
            if(crawl>0) {
                float phase=distance*Mth.TWO_PI/1.38F;
                float drive=s*Mth.sin(phase)*stride;
                float push=s*Mth.cos(phase)*stride;
                // Fold the knees under the hips first, then extend the legs behind the body.
                if(leg) {
                    float tuck=Math.min(1,2*crawl);
                    float extend=Math.max(0,2*crawl-1);
                    float flex=17+16*drive;
                    float drop=1-Mth.cos(tuck*Mth.HALF_PI);
                    leg(bone,a,pos,Math.min(1,4*tuck),12-5.42F*tuck,-5.4F*drop,0,s*4);
                    if(bone.startsWith("leg_bot_")) {
                        float angle=Mth.lerp(extend,a.x,-12-5*push);
                        shin(a,pos,1,angle,Mth.lerp(extend,a.z,-s*(flex+12)));
                    } else if(bone.startsWith("leg_"))target(a,extend,-85+2*push,s*flex,0);
                    else target(a,tuck,-8,0,s*5);
                }
                float reach=crawl*(1-crawl);
                // With the rifle the chest stays up on the elbows, which keeps both hands above the ground.
                if(body)target(a,crawl+.78F*reach,(armed?-60:-76)+1.3F*breath+stride*Mth.cos(phase*2),armed?-11:5*Mth.sin(phase)*stride,3*stride*Mth.cos(phase));
                if(head)target(a,crawl+.54F*reach,(armed?51:67)-breath,armed?8:0,-2*stride*Mth.cos(phase));
                if(arm && !armed) {
                    if(palm)target(a,crawl,-12+4*push,0,s*3);
                    else if(fore)target(a,crawl*crawl,74-28*drive+5*push,s*12,-s*20);
                    else target(a,crawl+.4F*reach,99+21*drive,-s*12,s*(24-10*drive));
                }
                if(arm && armed && !palm)a.x+=(fore?-5:6)*drive*crawl;
                if(bone.startsWith("coat_flap_"))target(a,crawl,8,0,s*5);
            }
            if(food>0) {
                if(head) {a.x-=(10+2*chew)*food; a.y-=foodSide*7*food;}
                if(body)a.x-=3*food;
                if(arm && s==foodSide) {
                    if(palm)target(a,food,-13+4*chew,0,-s*9);
                    else if(fore)target(a,food,104+3*chew,s*15,-s*43);
                    else target(a,food,48+4*chew,s*9,s*4);
                }
            }
            if(hurt>0) {
                if(body)a.add(13*hurt,5*hurt,-7*hurt);
                if(head)a.add(-10*hurt,0,6*hurt);
                if(arm && free && !fore && !palm)a.z+=s*14*hurt;
            }
            if(death>0) {
                float fold=ease(death/.38F),roll=ease((death-.17F)/.83F);
                if(leg)leg(bone,a,pos,fold,7.8F,s*1.4F,0,0);
                if(body)target(a,fold,-24+roll*9,roll*7,0);
                if(head)target(a,fold,-13,roll*12,6);
                if(arm)target(a,fold,palm?0:fore?25:22+s*13,0,s*(15-11*roll));
            }
        }
    }
}
