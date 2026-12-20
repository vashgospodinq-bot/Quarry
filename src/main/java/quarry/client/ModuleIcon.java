package quarry.client;

/** Shared pictograms for related functions, with a distinct symbol for each visual family. */
final class ModuleIcon {
   static int forId(String id) {
      return switch(id) {
         case "hud_coords","waypoints","targetbeam" -> 0;
         case "hud_speed","sprint","speedlines","sprintfov" -> 1;
         case "hud_graph","hud_ping","accuracy" -> 2;
         case "hud_clock","hud_session","combattimer","hud_cooldowns","customtime" -> 3;
         case "hud_world","hud_worldinfo","skyfx","dynamicsky","chunkborders" -> 4;
         case "hud_memory","optimize" -> 5;
         case "hud_direction","hud_minimap","radar" -> 6;
         case "grasstint","foliagetint","chinahat","itemphysics" -> 7;
         case "fullbright","hud_fps","aurora","glitter","fireflies" -> 8;
         case "hud_keys","hud_cps","wheelbind","autoswap","hands" -> 9;
         case "pvppace","pvpwindow","pvpbest","pvpburst","hud_combo","crit","hitslash","swordslash","weaponglow","bladetrail","attackind" -> 10;
         case "pvpsupply","hud_inventory","hud_items","blockoutline","hitbox","lootbeams","crystalweapons" -> 11;
         case "dmgtracker","lowhp","camshake","cambreath","hud_warn","shockwave","dmgnum" -> 12;
         case "zoom","hud_reach" -> 13;
         case "mainmenu","menustyle","hudscale","hud_arraylist","hud_watermark","island" -> 18;
         case "worldlyrics","hud_media","cinematic","swinganim","cinebars" -> 19;
         case "configs","uifont","liquidui" -> 20;
         case "hud_server","alts" -> 21;
         case "killfx","hitsparks","jumpgalaxy","meteors","galaxyhand","streak" -> 23;
         case "wings","dragon","butterflies" -> 24;
         case "fireaura","thunder","dmgflash","hitcolor" -> 25;
         case "blackhole","saturn","orbs","magiccircle","ring","jumpcircles" -> 26;
         case "christmas","snowstorm","customweather","customfog" -> 27;
         case "hud_target","crosshair","crosshairhp","target_esp","hitmarker" -> 28;
         case "freelook","camdist","seeinblocks","norender","vignette" -> 29;
         case "pvpfriend","friends","quarryusers","companion","nametags","chatfx" -> 30;
         case "hitsound","uisounds","hud_notify","alerts" -> 31;
         case "pvpguard","pvpshield","hud_armor","shield","pvpsafe","totempops" -> 32;
         case "watertint","liquidglass","bubbles","hud_effects" -> 33;
         case "soultrail","ghostdash","trail","phantom","projtrails","footsteps" -> 34;
         default -> 35;
      };
   }
}
