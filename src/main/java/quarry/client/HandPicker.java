package quarry.client;

import java.nio.FloatBuffer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.texture.GlTexture;
import net.minecraft.util.Arm;
import org.lwjgl.BufferUtils;
import org.lwjgl.glfw.GLFW;
import static org.lwjgl.opengl.GL33C.*;

/** Sample the same first-person silhouette as WeaponGlow before the HUD clears depth. */
final class HandPicker {
   private static final FloatBuffer pixel=BufferUtils.createFloatBuffer(1);
   private static int reader;
   private static double x,y;
   private static long stamp;
   private static ChatScreen screen;
   private static boolean covered,failed;

   static void sample(boolean rendered){
      var mc=MinecraftClient.getInstance();
      if(!rendered || !(mc.currentScreen instanceof ChatScreen chat) || Hud.grabbedHand()!=null || failed || !Config.get("hands")
            || mc.options.hudHidden || !mc.options.getPerspective().isFirstPerson()){
         screen=null;
         return;
      }
      var win=mc.getWindow();
      if(win.getWidth()<1 || win.getHeight()<1){screen=null;return;}
      double u=mc.mouse.getX()/win.getWidth(),v=mc.mouse.getY()/win.getHeight();
      double mx=u*win.getScaledWidth(),my=v*win.getScaledHeight();
      if(u<0 || u>=1 || v<0 || my>=win.getScaledHeight()-16){screen=null;return;}
      long now=System.nanoTime();
      if(chat==screen && mx==x && my==y && now-stamp<40_000_000L && GLFW.glfwGetMouseButton(win.getHandle(),0)==0)return;
      screen=null;
      if(!(mc.getFramebuffer().getDepthAttachment() instanceof GlTexture depth))return;
      int old=glGetInteger(GL_READ_FRAMEBUFFER_BINDING);
      int pack=glGetInteger(GL_PIXEL_PACK_BUFFER_BINDING);
      int rows=glGetInteger(GL_PACK_SKIP_ROWS),skip=glGetInteger(GL_PACK_SKIP_PIXELS);
      try{
         if(reader==0)reader=glGenFramebuffers();
         glBindFramebuffer(GL_READ_FRAMEBUFFER,reader);
         glReadBuffer(GL_NONE);
         glFramebufferTexture2D(GL_READ_FRAMEBUFFER,GL_DEPTH_ATTACHMENT,GL_TEXTURE_2D,depth.getGlId(),0);
         if(glCheckFramebufferStatus(GL_READ_FRAMEBUFFER)!=GL_FRAMEBUFFER_COMPLETE)return;
         glBindBuffer(GL_PIXEL_PACK_BUFFER,0);
         glPixelStorei(GL_PACK_SKIP_ROWS,0);
         glPixelStorei(GL_PACK_SKIP_PIXELS,0);
         pixel.clear();
         pixel.put(0,1F);
         int w=depth.getWidth(0),h=depth.getHeight(0);
         glReadPixels((int)(u*w),h-1-(int)(v*h),1,1,GL_DEPTH_COMPONENT,GL_FLOAT,pixel);
         covered=pixel.get(0)<.999999F;
         screen=chat;x=mx;y=my;stamp=now;
      }catch(RuntimeException err){
         failed=true;
         org.slf4j.LoggerFactory.getLogger("Quarry").warn("Hand picking unavailable",err);
      }finally{
         glPixelStorei(GL_PACK_SKIP_ROWS,rows);
         glPixelStorei(GL_PACK_SKIP_PIXELS,skip);
         glBindBuffer(GL_PIXEL_PACK_BUFFER,pack);
         glFramebufferTexture2D(GL_READ_FRAMEBUFFER,GL_DEPTH_ATTACHMENT,GL_TEXTURE_2D,0,0);
         glBindFramebuffer(GL_READ_FRAMEBUFFER,old);
      }
   }

   static String hover(MinecraftClient mc,double mx,double my){
      if(screen==null || mc.currentScreen!=screen || !covered || mc.player==null || !Config.get("hands")
         || Math.abs(mx-x)>1 || Math.abs(my-y)>1 || System.nanoTime()-stamp>250_000_000L)return null;
      if(mc.player.getOffHandStack().isEmpty())return "";
      var win=mc.getWindow();
      if(GLFW.glfwGetKey(win.getHandle(),340)==1 || GLFW.glfwGetKey(win.getHandle(),344)==1)return "o";
      double side=mc.player.getMainArm()==Arm.RIGHT?1:-1;
      return distance(mc,mx,my,"o",-side)<distance(mc,mx,my,"",side)?"o":"";
   }
   // The final depth attachment contains both hands. Resolve overlap by projected grip.
   private static double distance(MinecraftClient mc,double mx,double my,String p,double side){
      var win=mc.getWindow();
      double focal=win.getScaledHeight()*.714;
      double depth=Math.max(.22,.72-Config.setting("hands",p+"z")*.01);
      double px=win.getScaledWidth()*.5+focal*(side*.48+Config.setting("hands",p+"x")*.01)/depth;
      double py=win.getScaledHeight()*.5+focal*(.32-Config.setting("hands",p+"y")*.01)/depth;
      return Math.hypot(px-mx,py-my);
   }
   static void close(){
      if(reader!=0)glDeleteFramebuffers(reader);
      reader=0;screen=null;
   }
}
