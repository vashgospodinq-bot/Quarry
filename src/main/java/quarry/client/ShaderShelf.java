package quarry.client;

import java.util.*;

/** Presentation only. Profiles, key bindings and the HUD retain the original module IDs. */
final class ShaderShelf {
   static final String TITLE="Шейдеры";
   static final String[] LABELS={"Все","Стекло","Предметы","Свет","Небо","Мир","Вода"};
   private static final String[] GROUPS={
      "",
      "liquidui liquidglass invglass glassdock",
      "snblade bowheat qmaterial qmetal qdrops bladeaura glovepulse arcsword mercury dissolve auroraarmor prismforge glintfx weaponglow galaxyhand crystalweapons",
      "snmini snink sndetail snred snchroma snduo sngrade snphoto qvwetroad qvpines qvrime qvtidelight qvtorch qvbounce qvpenumbra qvnightfocus qvpearlglass qvstreak shaderdesk bloomfx motionblur rgbshift focusblur screenreflect ambientshade lensstar heatwave exposure filmgrade shafts saturation fullbright godrays softshadows torchlight sunflare cinelight vignette edge_glow impactlens",
      "tsfront tsgust snworld dawnveil qweather infinity qvhorizon qvcrepuscle qvsunwash qvbluehour qvmoonsea qvnightwaves qvorion qvnightfalls qvemberhour qvspire qvsquall dynsun biomeair branchstorm skyfx dynamicsky planetary meteorfall silksky qvsundogs qvmoonhalo qvlightpillar qvvenusbelt qvnoctilucent qvpearlclouds qvmaretails qvzodiaclight qvtwincomet qvrainbowarch nebula volclouds blackholesky oceansky polarveil horizonfire dustlane blacksun shootingstars",
      "tsgrass tslee tsthaw critbend pearlbend portalnight qglass qportal qflame qgrass qblast qshade qvgeode qvkiln qvemberveil qvvoid lavashader qvbasaltrafts qvgoldveins qvmagmablisters qvcaldera qvcarbonflakes qvobsidianbloom qvsulfurclouds liquidfire volfog fxforge dynamicwind meadowwind morningdew wildflowers canopywind leaflight leafdrift cloudshade grasstint foliagetint customfog mistbanks snowphysics groundveil gusts yearcycle qvwindflutes qvsoftbanks qvfirn qvdiamonddust qvrimeferns qvbluecavities qvspindrift qvalpenglow qvicelenses qvsuncups qvfrostseams qvsnowrosettes sandgale",
      "tsdrain tswake tsspray snocean riverprism qvdives qvsubrays qvdivesparks wetworld underlens rain glasswater qvkoipond qvlilypads qvpinklotus qvmaplecurrent qvbubblerafts qvmoonjellies qvribbonkelp qvtidalfoam qvinkestuary reflections watertint oceandepth waterlace moonplankton sunpaths waterwake fallmist lensrain reef"
   };
   private static final Map<String,Integer> groups=new HashMap<>(),order=new HashMap<>();
   static {
      for(int i=1;i<GROUPS.length;i++)for(String key:GROUPS[i].split(" ")){
         groups.put(key,i);order.put(key,order.size());
      }
   }
   static int group(String id){return groups.getOrDefault(id,0);}
   static String category(String[] row){return group(row[1])>0?"Shaders":row[0];}
   static int order(String[] row){return order.getOrDefault(row[1],Integer.MAX_VALUE);}
   static String keywords(String id){
      int section=group(id);
      if(section==0)return "";
      String base=TITLE+" shaders "+LABELS[section];
      for(String[] row:Vesper.ITEMS)if(id.equals(row[1]))return base+" vesper веспер rc17";
      return base;
   }
}
