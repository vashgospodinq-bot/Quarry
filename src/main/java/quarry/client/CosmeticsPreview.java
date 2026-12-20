package quarry.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Превью скина игрока для вкладки Cosmetics: вращается по двум осям, пока зажата ЛКМ. */
@Environment(EnvType.CLIENT)
final class CosmeticsPreview {
   static void target(DrawContext g,net.minecraft.entity.LivingEntity target,int x,int y,float size){
      var mc=MinecraftClient.getInstance();
      var state=mc.getEntityRenderDispatcher().getRenderer(target).getAndUpdateRenderState(target,mc.getRenderTickCounter().getTickProgress(false));
      float fit=size/Math.max(1F,Math.max(target.getHeight()*1.24F,target.getWidth()*1.6F));
      g.addEntity(state,fit,new Vector3f(0,target.getHeight()*.55F,0),new Quaternionf().rotateZ((float)Math.PI).rotateY((float)Math.toRadians(160-target.getYaw())),null,x,y,x+Math.round(size),y+Math.round(size));
   }
   static void draw(DrawContext ctx, int x1, int y1, int x2, int y2, float yawDeg, float pitchDeg) {
      draw(ctx,x1,y1,x2,y2,yawDeg,pitchDeg,0F,1F);
   }
   static void draw(DrawContext ctx,int x1,int y1,int x2,int y2,float yawDeg,float pitchDeg,float focus,float zoom) {
      ClientPlayerEntity p = MinecraftClient.getInstance().player;
      if (p == null) {
         return;
      }

      // Allow for the tallest ears and helmet at either tilt extreme.
      float span = switch (Config.setting("cosmetics", "pet")) {
         case 1, 3, 4 -> 1.8F;
         case 2, 5, 6 -> 2.85F;
         default -> 1.32F;
      };
      if(Config.setting("cosmetics","mascot")>=6)span=1.86F;
      else if (Config.get("wings") || Config.get("crystalwings")) span = Math.max(span, .65F + 3.12F * Config.setting("wings", "size") / 100F);
      float scale = Math.min((y2-y1)/Math.max(2.64F,span*.82F),(x2-x1)/span);
      if(Config.setting("cosmetics","mascot")>=6)scale=Math.min((y2-y1)/2.08F,(x2-x1)/1.94F);
      scale+=(Math.min((y2-y1)/1.28F,(x2-x1)/1.22F)-scale)*focus;
      scale*=zoom;
      float lift=Math.clamp((zoom-1.1F)*.33F,0F,.37F);
      Vector3f translation = new Vector3f(0.0F,(Config.setting("cosmetics","mascot")>=6?.93F:1.16F)+.43F*focus+lift*(1-focus),0.0F);
      Quaternionf rot = new Quaternionf().rotateZ((float)Math.PI)
         .rotateX((float)Math.toRadians(pitchDeg)).rotateY((float)Math.toRadians(yawDeg));
      MinecraftClient mc = MinecraftClient.getInstance();
      var renderer = mc.getEntityRenderDispatcher().getRenderer(p);
      EntityRenderState state = renderer.getAndUpdateRenderState(p, mc.getRenderTickCounter().getTickProgress(false));
      // Set the final interpolated angles only on the preview. The player and
      // previous tick values remain untouched even while looking up or down.
      if (state instanceof PlayerEntityRenderState preview) {
         preview.bodyYaw = 180F;
         preview.relativeHeadYaw = 0F;
         preview.pitch = 0F;
         preview.limbSwingAmplitude = 0F;
         preview.shaking = false;
      }
      ctx.addEntity(state, scale, translation, rot, null, x1, y1, x2, y2);
   }
}
