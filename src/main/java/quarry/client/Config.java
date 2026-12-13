package quarry.client;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;

@Environment(EnvType.CLIENT)
public class Config {
   public static final String[] THEME_NAMES = new String[]{
      "Ember", "Christmas", "Pine", "Gold", "Rose", "Owl", "Violet", "Ocean", "Mint", "Lime", "Ice", "Sunset"
   };
   public static final int[] THEME_COLORS = new int[]{
      -30133, -1555125, -12599446, -868018, -33839, -13250330, -5870593, -11826177, -10688832, -4788150, -6628097, -41334
   };
   public static final int[] THEME_COLORS2 = new int[]{
      -11930, -12599446, -5705544, -30133, -25994, -11826177, -33839, -13244720, -11826177, -12599446, -3557633, -19641
   };
   public static final String[][] FEATURES = new String[][]{
      {
            "Interface",
            "hud_watermark",
            "Watermark",
            "\u041d\u0430\u0437\u0432\u0430\u043d\u0438\u0435 \u043a\u043b\u0438\u0435\u043d\u0442\u0430 \u0438 \u0432\u0430\u0448 \u043d\u0438\u043a \u0432 \u0443\u0433\u043b\u0443 \u044d\u043a\u0440\u0430\u043d\u0430"
      },
      {
            "Interface",
            "hud_arraylist",
            "ArrayList",
            "\u0421\u043f\u0438\u0441\u043e\u043a \u0432\u043a\u043b\u044e\u0447\u0451\u043d\u043d\u044b\u0445 \u0444\u0443\u043d\u043a\u0446\u0438\u0439 \u0441\u043f\u0440\u0430\u0432\u0430, \u0441 \u0430\u043d\u0438\u043c\u0430\u0446\u0438\u0435\u0439"
      },
      {
            "Interface",
            "hud_notify",
            "Notifications",
            "\u0412\u0441\u043f\u043b\u044b\u0432\u0430\u044e\u0449\u0438\u0435 \u0443\u0432\u0435\u0434\u043e\u043c\u043b\u0435\u043d\u0438\u044f \u043f\u0440\u0438 \u0432\u043a\u043b\u044e\u0447\u0435\u043d\u0438\u0438 \u0438 \u0432\u044b\u043a\u043b\u044e\u0447\u0435\u043d\u0438\u0438 \u0444\u0443\u043d\u043a\u0446\u0438\u0439"
      },
      {
            "Interface",
            "quarryusers",
            "Quarry Users",
            "\u0417\u043d\u0430\u0447\u043e\u043a \u25c6 \u0443 \u043d\u0438\u043a\u043e\u0432 \u0442\u0435\u0445, \u043a\u0442\u043e \u0442\u043e\u0436\u0435 \u0438\u0433\u0440\u0430\u0435\u0442 \u0441 Quarry (\u0432 TAB \u0438 \u043d\u0430\u0434 \u0433\u043e\u043b\u043e\u0432\u043e\u0439). \u041e\u0442\u043f\u0440\u0430\u0432\u043b\u044f\u0435\u0442 \u0432\u0430\u0448 \u043d\u0438\u043a \u043d\u0430 \u043f\u0443\u0431\u043b\u0438\u0447\u043d\u044b\u0439 \u0441\u0435\u0440\u0432\u0438\u0441 ntfy.sh"
      },
      {
            "Interface",
            "hudscale",
            "HUD Scale",
            "\u0420\u0430\u0437\u043c\u0435\u0440 \u043f\u043b\u0430\u0448\u0435\u043a \u0445\u0443\u0434\u0430. \u0412 \u043e\u0442\u043a\u0440\u044b\u0442\u043e\u043c \u0447\u0430\u0442\u0435 \u043a\u043e\u043b\u0435\u0441\u043e \u043c\u044b\u0448\u0438 \u043d\u0430\u0434 \u044d\u043b\u0435\u043c\u0435\u043d\u0442\u043e\u043c \u043c\u0435\u043d\u044f\u0435\u0442 \u0440\u0430\u0437\u043c\u0435\u0440 \u0442\u043e\u043b\u044c\u043a\u043e \u0435\u0433\u043e"
      },
      {
            "Interface",
            "combattimer",
            "Combat Timer",
            "\u0421\u043a\u043e\u043b\u044c\u043a\u043e \u0441\u0435\u043a\u0443\u043d\u0434 \u0432\u044b \u0435\u0449\u0451 \u00ab\u0432 \u0431\u043e\u044e\u00bb \u043f\u043e\u0441\u043b\u0435 \u0443\u0434\u0430\u0440\u0430 \u0438\u043b\u0438 \u0443\u0440\u043e\u043d\u0430"
      },
      {
            "Interface",
            "accuracy",
            "Accuracy",
            "\u0422\u043e\u0447\u043d\u043e\u0441\u0442\u044c \u0443\u0434\u0430\u0440\u043e\u0432: \u0441\u043a\u043e\u043b\u044c\u043a\u043e \u0432\u0437\u043c\u0430\u0445\u043e\u0432 \u043f\u043e\u043f\u0430\u043b\u043e \u0432 \u0446\u0435\u043b\u044c"
      },
      {
            "Interface",
            "streak",
            "Kill Streak",
            "\u0421\u043a\u043e\u043b\u044c\u043a\u043e \u0446\u0435\u043b\u0435\u0439 \u043f\u043e\u0434\u0440\u044f\u0434 \u0432\u044b \u0434\u043e\u0431\u0438\u043b\u0438, \u043f\u043e\u043a\u0430 \u043d\u0435 \u0443\u043c\u0435\u0440\u043b\u0438"
      },
      {
            "Interface",
            "dmgtracker",
            "Damage Tracker",
            "\u0421\u043a\u043e\u043b\u044c\u043a\u043e \u0443\u0440\u043e\u043d\u0430 \u0432\u044b \u043d\u0430\u043d\u0435\u0441\u043b\u0438 \u0446\u0435\u043b\u0438 \u0438 \u0441\u043a\u043e\u043b\u044c\u043a\u043e \u0432 \u0441\u0435\u043a\u0443\u043d\u0434\u0443 (DPS)"
      },
      {
            "Interface",
            "mainmenu",
            "Main Menu",
            "\u0421\u0432\u043e\u0451 \u0433\u043b\u0430\u0432\u043d\u043e\u0435 \u043c\u0435\u043d\u044e: \u0447\u0430\u0441\u044b, \u0434\u0430\u0442\u0430 \u0438 \u043a\u0440\u0443\u0433\u043b\u044b\u0435 \u043a\u043d\u043e\u043f\u043a\u0438"
      },
      {
            "Interface",
            "hud_media",
            "Media Player",
            "\u0427\u0442\u043e \u0441\u0435\u0439\u0447\u0430\u0441 \u0438\u0433\u0440\u0430\u0435\u0442 \u043d\u0430 \u043a\u043e\u043c\u043f\u044c\u044e\u0442\u0435\u0440\u0435: Spotify, Chrome, \u043f\u043b\u0435\u0435\u0440 (\u0442\u043e\u043b\u044c\u043a\u043e Windows)"
      },
      {
            "Interface",
            "hud_session",
            "Session Info",
            "\u0421\u043a\u043e\u043b\u044c\u043a\u043e \u0432\u044b \u0438\u0433\u0440\u0430\u0435\u0442\u0435 \u0438 \u0441\u043a\u043e\u043b\u044c\u043a\u043e \u0446\u0435\u043b\u0435\u0439 \u0434\u043e\u0431\u0438\u043b\u0438"
      },
      {
            "Interface",
            "hud_direction",
            "Direction",
            "\u0421\u0442\u043e\u0440\u043e\u043d\u0430 \u0441\u0432\u0435\u0442\u0430 \u0438 \u0443\u0433\u043e\u043b, \u043a\u0443\u0434\u0430 \u0432\u044b \u0441\u043c\u043e\u0442\u0440\u0438\u0442\u0435"
      },
      {
            "Interface",
            "hud_worldinfo",
            "World Info",
            "\u0411\u0438\u043e\u043c \u0438 \u0443\u0440\u043e\u0432\u0435\u043d\u044c \u0441\u0432\u0435\u0442\u0430 \u0442\u0430\u043c, \u0433\u0434\u0435 \u0432\u044b \u0441\u0442\u043e\u0438\u0442\u0435"
      },
      {
            "Interface",
            "hud_server",
            "Server Info",
            "\u0410\u0434\u0440\u0435\u0441 \u0441\u0435\u0440\u0432\u0435\u0440\u0430 \u0438 \u0441\u043a\u043e\u043b\u044c\u043a\u043e \u0438\u0433\u0440\u043e\u043a\u043e\u0432 \u043e\u043d\u043b\u0430\u0439\u043d"
      },
      {
            "Interface",
            "hud_fps",
            "FPS",
            "\u0421\u0447\u0451\u0442\u0447\u0438\u043a \u043a\u0430\u0434\u0440\u043e\u0432 \u0441\u0432\u0435\u0440\u0445\u0443 \u044d\u043a\u0440\u0430\u043d\u0430"
      },
      {"Interface", "hud_ping", "Ping", "\u0417\u0430\u0434\u0435\u0440\u0436\u043a\u0430 \u0434\u043e \u0441\u0435\u0440\u0432\u0435\u0440\u0430"},
      {
            "Interface",
            "hud_coords",
            "Coordinates",
            "\u0412\u0430\u0448\u0438 \u043a\u043e\u043e\u0440\u0434\u0438\u043d\u0430\u0442\u044b \u0438 \u0441\u0442\u043e\u0440\u043e\u043d\u0430 \u0441\u0432\u0435\u0442\u0430"
      },
      {"Interface", "hud_speed", "Speed", "\u0421\u043a\u043e\u0440\u043e\u0441\u0442\u044c \u0434\u0432\u0438\u0436\u0435\u043d\u0438\u044f"},
      {
            "Interface",
            "hud_clock",
            "Clock",
            "\u0420\u0435\u0430\u043b\u044c\u043d\u043e\u0435 \u0432\u0440\u0435\u043c\u044f \u043d\u0430 \u0432\u0430\u0448\u0435\u043c \u043a\u043e\u043c\u043f\u044c\u044e\u0442\u0435\u0440\u0435"
      },
      {
            "Interface",
            "hud_world",
            "World Time",
            "\u0412\u0440\u0435\u043c\u044f \u0441\u0443\u0442\u043e\u043a \u0432\u043d\u0443\u0442\u0440\u0438 \u0438\u0433\u0440\u044b"
      },
      {
            "Interface",
            "hud_cps",
            "CPS",
            "\u041a\u043b\u0438\u043a\u0438 \u043b\u0435\u0432\u043e\u0439 \u043a\u043d\u043e\u043f\u043a\u043e\u0439 \u0432 \u0441\u0435\u043a\u0443\u043d\u0434\u0443"
      },
      {
            "Interface",
            "hud_memory",
            "Memory",
            "\u0421\u043a\u043e\u043b\u044c\u043a\u043e \u041e\u0417\u0423 \u0438\u0441\u043f\u043e\u043b\u044c\u0437\u0443\u0435\u0442 \u0438\u0433\u0440\u0430"
      },
      {
            "Interface",
            "hud_armor",
            "Armor",
            "\u041f\u0440\u043e\u0447\u043d\u043e\u0441\u0442\u044c \u043d\u0430\u0434\u0435\u0442\u043e\u0439 \u0431\u0440\u043e\u043d\u0438"
      },
      {
            "Interface",
            "hud_effects",
            "Effects",
            "\u0410\u043a\u0442\u0438\u0432\u043d\u044b\u0435 \u044d\u0444\u0444\u0435\u043a\u0442\u044b \u0437\u0435\u043b\u0438\u0439"
      },
      {
            "Interface",
            "hud_items",
            "Items",
            "\u0422\u043e\u0442\u0435\u043c\u044b, \u044f\u0431\u043b\u043e\u043a\u0438, \u0436\u0435\u043c\u0447\u0443\u0433, \u0441\u0442\u0440\u0435\u043b\u044b"
      },
      {"Interface", "hud_keys", "Keys", "\u041d\u0430\u0436\u0430\u0442\u044b\u0435 \u043a\u043b\u0430\u0432\u0438\u0448\u0438 WASD"},
      {
            "Interface",
            "hud_warn",
            "Armor Alert",
            "\u041f\u0440\u0435\u0434\u0443\u043f\u0440\u0435\u0436\u0434\u0435\u043d\u0438\u0435, \u0435\u0441\u043b\u0438 \u0431\u0440\u043e\u043d\u044f \u043d\u0430 \u0438\u0441\u0445\u043e\u0434\u0435"
      },
      {
            "Interface",
            "hud_target",
            "Target HUD",
            "\u0418\u043c\u044f, \u0434\u0438\u0441\u0442\u0430\u043d\u0446\u0438\u044f \u0438 \u0437\u0434\u043e\u0440\u043e\u0432\u044c\u0435 \u0442\u043e\u0433\u043e, \u043d\u0430 \u043a\u043e\u0433\u043e \u0432\u044b \u0441\u043c\u043e\u0442\u0440\u0438\u0442\u0435"
      },
      {
            "Interface",
            "hud_combo",
            "Combo",
            "\u0421\u043a\u043e\u043b\u044c\u043a\u043e \u0443\u0434\u0430\u0440\u043e\u0432 \u043f\u043e\u0434\u0440\u044f\u0434 \u0432\u044b \u043d\u0430\u043d\u0435\u0441\u043b\u0438"
      },
      {
            "Interface",
            "hud_reach",
            "Reach",
            "\u0421 \u043a\u0430\u043a\u043e\u0433\u043e \u0440\u0430\u0441\u0441\u0442\u043e\u044f\u043d\u0438\u044f \u0431\u044b\u043b \u043f\u043e\u0441\u043b\u0435\u0434\u043d\u0438\u0439 \u0443\u0434\u0430\u0440"
      },
      {
            "Interface",
            "hud_cooldowns",
            "Cooldowns",
            "\u041f\u0435\u0440\u0435\u0437\u0430\u0440\u044f\u0434\u043a\u0430 \u0436\u0435\u043c\u0447\u0443\u0433\u0430, \u044f\u0431\u043b\u043e\u043a, \u0449\u0438\u0442\u0430"
      },
      {
            "Visuals",
            "christmas",
            "Christmas",
            "\u041d\u043e\u0432\u044b\u0439 \u0433\u043e\u0434: \u0441\u043d\u0435\u0433 \u0432 \u043c\u0438\u0440\u0435 \u0438 \u0432 \u043c\u0435\u043d\u044e, \u0433\u0438\u0440\u043b\u044f\u043d\u0434\u0430, \u0448\u0430\u043f\u043a\u0430 \u0421\u0430\u043d\u0442\u044b \u043d\u0430 \u0438\u0433\u0440\u043e\u043a\u0430\u0445"
      },
      {
            "Visuals",
            "totempops",
            "Totem Pops",
            "\u041f\u0438\u0448\u0435\u0442, \u043a\u043e\u0433\u0434\u0430 \u0443 \u0438\u0433\u0440\u043e\u043a\u0430 \u0440\u044f\u0434\u043e\u043c \u043b\u043e\u043f\u043d\u0443\u043b \u0442\u043e\u0442\u0435\u043c, \u0438 \u0441\u0447\u0438\u0442\u0430\u0435\u0442 \u044d\u0442\u043e"
      },
      {
            "Visuals",
            "crosshairhp",
            "Target Health",
            "\u0417\u0434\u043e\u0440\u043e\u0432\u044c\u0435 \u0446\u0435\u043b\u0438 \u043f\u043e\u0434 \u043f\u0440\u0438\u0446\u0435\u043b\u043e\u043c, \u0442\u0435\u043a\u0441\u0442\u043e\u043c \u0443 \u043f\u0440\u0438\u0446\u0435\u043b\u0430"
      },
      {
            "Visuals",
            "seeinblocks",
            "See In Blocks",
            "\u0423\u0431\u0438\u0440\u0430\u0435\u0442 \u0447\u0451\u0440\u043d\u043e\u0435 \u0437\u0430\u0442\u0435\u043c\u043d\u0435\u043d\u0438\u0435, \u043a\u043e\u0433\u0434\u0430 \u0432\u044b \u0432\u043d\u0443\u0442\u0440\u0438 \u0431\u043b\u043e\u043a\u0430: \u0432\u0438\u0434\u043d\u043e \u0432\u0441\u0451 \u0432\u043e\u043a\u0440\u0443\u0433"
      },
      {
            "Visuals",
            "crit",
            "Crit Indicator",
            "\u041f\u043e\u043a\u0430\u0437\u044b\u0432\u0430\u0435\u0442 \u00abCRIT\u00bb \u043f\u0440\u0438 \u043a\u0440\u0438\u0442\u0438\u0447\u0435\u0441\u043a\u043e\u043c \u0443\u0434\u0430\u0440\u0435 \u0438 \u0441\u0447\u0438\u0442\u0430\u0435\u0442 \u043a\u0440\u0438\u0442\u044b"
      },
      {
            "Visuals",
            "attackind",
            "Attack Indicator",
            "\u041a\u043e\u043b\u044c\u0446\u043e \u0438\u043b\u0438 \u043f\u043e\u043b\u043e\u0441\u043a\u0430 \u0443 \u043f\u0440\u0438\u0446\u0435\u043b\u0430 \u043f\u043e\u043a\u0430\u0437\u044b\u0432\u0430\u0435\u0442, \u043a\u043e\u0433\u0434\u0430 \u0443\u0434\u0430\u0440 \u0437\u0430\u0440\u044f\u0436\u0435\u043d"
      },
      {
            "Visuals",
            "killfx",
            "Kill Effect",
            "\u042d\u0444\u0444\u0435\u043a\u0442, \u043a\u043e\u0433\u0434\u0430 \u0432\u044b \u0434\u043e\u0431\u0438\u0432\u0430\u0435\u0442\u0435 \u0446\u0435\u043b\u044c: \u0432\u0441\u043f\u044b\u0448\u043a\u0430, \u0434\u0443\u0445 \u0438\u043b\u0438 \u0432\u043e\u043b\u043d\u044b"
      },
      {
            "Visuals",
            "cosmetics",
            "Cosmetics",
            "\u0428\u043b\u044f\u043f\u044b, \u043c\u0430\u0441\u043a\u0438 \u0438 \u043f\u043b\u0430\u0449 \u0441 \u043b\u043e\u0433\u043e\u0442\u0438\u043f\u043e\u043c \u043d\u0430 \u0432\u0430\u0448\u0435\u043c \u043f\u0435\u0440\u0441\u043e\u043d\u0430\u0436\u0435"
      },
      {
            "Visuals",
            "waypoints",
            "Waypoints",
            "\u041c\u0435\u0442\u043a\u0438 \u043c\u0435\u0441\u0442 \u043d\u0430 \u044d\u043a\u0440\u0430\u043d\u0435. \u041a\u043e\u043c\u0430\u043d\u0434\u044b: /wp add|del|list|clear. \u0422\u043e\u0447\u043a\u0430 \u0441\u043c\u0435\u0440\u0442\u0438 \u0441\u0442\u0430\u0432\u0438\u0442\u0441\u044f \u0441\u0430\u043c\u0430"
      },
      {
            "Visuals",
            "nametags",
            "NameTags",
            "\u041a\u0440\u0430\u0441\u0438\u0432\u044b\u0435 \u043d\u0438\u043a\u0438 \u043d\u0430\u0434 \u0438\u0433\u0440\u043e\u043a\u0430\u043c\u0438: \u0442\u0451\u043c\u043d\u0430\u044f \u043f\u043b\u0430\u0448\u043a\u0430, \u0437\u0434\u043e\u0440\u043e\u0432\u044c\u0435, \u043f\u0440\u0435\u0434\u043c\u0435\u0442\u044b"
      },
      {
            "Visuals",
            "jumpcircles",
            "Jump Circles",
            "\u0421\u0432\u0435\u0442\u044f\u0449\u0438\u0435\u0441\u044f \u043a\u0440\u0443\u0433\u0438, \u043a\u043e\u0442\u043e\u0440\u044b\u0435 \u0440\u0430\u0441\u0445\u043e\u0434\u044f\u0442\u0441\u044f \u043f\u0440\u0438 \u043f\u0440\u044b\u0436\u043a\u0435"
      },
      {
            "Visuals",
            "chinahat",
            "China Hat",
            "\u0421\u0432\u0435\u0442\u044f\u0449\u0430\u044f\u0441\u044f \u0448\u043b\u044f\u043f\u0430-\u043a\u043e\u043d\u0443\u0441 \u043d\u0430 \u0433\u043e\u043b\u043e\u0432\u0435 (\u0432\u0438\u0434\u043d\u0430 \u0432 \u0440\u0435\u0436\u0438\u043c\u0435 F5)"
      },
      {
            "Visuals",
            "dmgnum",
            "Damage Numbers",
            "\u0412\u0441\u043f\u043b\u044b\u0432\u0430\u044e\u0449\u0438\u0435 \u0446\u0438\u0444\u0440\u044b \u0443\u0440\u043e\u043d\u0430 \u043d\u0430\u0434 \u0446\u0435\u043b\u044c\u044e"
      },
      {
            "Visuals",
            "hitsound",
            "Hit Sound",
            "\u0417\u0432\u0443\u043a, \u043a\u043e\u0433\u0434\u0430 \u0432\u044b \u043f\u043e\u043f\u0430\u0434\u0430\u0435\u0442\u0435 \u043f\u043e \u0446\u0435\u043b\u0438"
      },
      {
            "Visuals",
            "blockoutline",
            "Block Outline",
            "\u0426\u0432\u0435\u0442\u043d\u0430\u044f \u043f\u043e\u0434\u0441\u0432\u0435\u0442\u043a\u0430 \u0431\u043b\u043e\u043a\u0430, \u043d\u0430 \u043a\u043e\u0442\u043e\u0440\u044b\u0439 \u0432\u044b \u0441\u043c\u043e\u0442\u0440\u0438\u0442\u0435"
      },
      {
            "Visuals",
            "customtime",
            "Custom Time",
            "\u0421\u0432\u043e\u0451 \u0432\u0440\u0435\u043c\u044f \u0441\u0443\u0442\u043e\u043a (\u0432\u0438\u0434\u0438\u0442\u0435 \u0442\u043e\u043b\u044c\u043a\u043e \u0432\u044b)"
      },
      {
            "Visuals",
            "customweather",
            "Custom Weather",
            "\u0421\u0432\u043e\u044f \u043f\u043e\u0433\u043e\u0434\u0430 (\u0432\u0438\u0434\u0438\u0442\u0435 \u0442\u043e\u043b\u044c\u043a\u043e \u0432\u044b)"
      },
      {
            "Visuals",
            "crosshair",
            "Custom Crosshair",
            "\u0421\u0432\u043e\u0439 \u043f\u0440\u0438\u0446\u0435\u043b: \u043a\u0440\u0435\u0441\u0442, \u0442\u043e\u0447\u043a\u0430, \u043a\u043e\u043b\u044c\u0446\u043e, \u043a\u0432\u0430\u0434\u0440\u0430\u0442 \u0438\u043b\u0438 \u0440\u043e\u043c\u0431"
      },
      {
            "Visuals",
            "hands",
            "Custom Hands",
            "\u041e\u0441\u043d\u043e\u0432\u043d\u0430\u044f \u0438 \u0432\u0442\u043e\u0440\u0430\u044f \u0440\u0443\u043a\u0430 \u043d\u0430\u0441\u0442\u0440\u0430\u0438\u0432\u0430\u044e\u0442\u0441\u044f \u043f\u043e \u043e\u0442\u0434\u0435\u043b\u044c\u043d\u043e\u0441\u0442\u0438. \u0412 \u0447\u0430\u0442\u0435: \u041b\u041a\u041c \u0442\u0430\u0449\u0438\u0442 \u043e\u0441\u043d\u043e\u0432\u043d\u0443\u044e \u0440\u0443\u043a\u0443, Shift+\u041b\u041a\u041c \u0432\u0442\u043e\u0440\u0443\u044e, \u043a\u043e\u043b\u0435\u0441\u043e \u043c\u0435\u043d\u044f\u0435\u0442 \u0440\u0430\u0437\u043c\u0435\u0440 (Shift: \u0432\u0442\u043e\u0440\u043e\u0439 \u0440\u0443\u043a\u0438)"
      },
      {
            "Visuals",
            "hitcolor",
            "Hit Color",
            "\u041f\u043e\u0434\u0441\u0432\u0435\u0447\u0438\u0432\u0430\u0435\u0442 \u0441\u0430\u043c\u043e\u0433\u043e \u043c\u043e\u0431\u0430 \u0438\u043b\u0438 \u0438\u0433\u0440\u043e\u043a\u0430 \u0446\u0432\u0435\u0442\u043e\u043c, \u043a\u043e\u0433\u0434\u0430 \u0432\u044b \u043f\u043e \u043d\u0435\u043c\u0443 \u043f\u043e\u043f\u0430\u0434\u0430\u0435\u0442\u0435"
      },
      {
            "Visuals",
            "trail",
            "Trail",
            "\u041a\u0440\u0430\u0441\u0438\u0432\u044b\u0435 \u0441\u0432\u0435\u0442\u044f\u0449\u0438\u0435\u0441\u044f \u0441\u043b\u0435\u0434\u044b \u0437\u0430 \u043f\u0435\u0440\u0441\u043e\u043d\u0430\u0436\u0435\u043c: \u043b\u0435\u043d\u0442\u044b \u0438 \u0438\u0441\u043a\u0440\u044b (\u0432\u0438\u0434\u043d\u044b \u0442\u043e\u043b\u044c\u043a\u043e \u0432 \u0440\u0435\u0436\u0438\u043c\u0435 F5)"
      },
      {
            "Visuals",
            "zoom",
            "Zoom",
            "\u041f\u0440\u0438\u0431\u043b\u0438\u0436\u0435\u043d\u0438\u0435 \u043f\u043e \u0437\u0430\u0436\u0430\u0442\u043e\u0439 \u043a\u043b\u0430\u0432\u0438\u0448\u0435 C"
      },
      {
            "Visuals",
            "ring",
            "Crosshair Ring",
            "\u0426\u0432\u0435\u0442\u043d\u043e\u0435 \u043a\u043e\u043b\u044c\u0446\u043e \u0432\u043e\u043a\u0440\u0443\u0433 \u043f\u0440\u0438\u0446\u0435\u043b\u0430"
      },
      {
            "Visuals",
            "edge_glow",
            "Edge Glow",
            "\u041f\u043e\u0434\u0441\u0432\u0435\u0442\u043a\u0430 \u0441\u0432\u0435\u0440\u0445\u0443 \u0438 \u0441\u043d\u0438\u0437\u0443 \u044d\u043a\u0440\u0430\u043d\u0430"
      },
      {
            "Visuals",
            "hitbox",
            "Hitboxes",
            "\u041a\u043e\u043d\u0442\u0443\u0440\u044b \u0441\u0443\u0449\u0435\u0441\u0442\u0432, \u043d\u0435 \u0432\u0438\u0434\u043d\u044b \u0441\u043a\u0432\u043e\u0437\u044c \u0441\u0442\u0435\u043d\u044b"
      },
      {
            "Visuals",
            "target_esp",
            "Target ESP",
            "\u042d\u0444\u0444\u0435\u043a\u0442 \u0432\u043e\u043a\u0440\u0443\u0433 \u0446\u0435\u043b\u0438: \u043f\u0440\u0438\u0437\u0440\u0430\u043a\u0438, \u0440\u043e\u043c\u0431\u044b, \u043a\u043e\u043b\u044c\u0446\u043e, \u0448\u0430\u0440\u044b \u0438\u043b\u0438 \u0440\u0430\u043c\u043a\u0430"
      },
      {
            "Visuals",
            "aurora",
            "Aurora Sky",
            "Северное сияние в небе: переливающиеся занавесы над горизонтом (ночью)"
      },
      {
            "Visuals",
            "hit_fx",
            "Hit Effects",
            "\u0421\u0432\u043e\u0438 \u043a\u0440\u0430\u0441\u0438\u0432\u044b\u0435 \u0447\u0430\u0441\u0442\u0438\u0446\u044b \u0432 \u043c\u0435\u0441\u0442\u0435 \u043f\u043e\u043f\u0430\u0434\u0430\u043d\u0438\u044f: \u0438\u0441\u043a\u0440\u044b, \u043a\u043e\u043b\u044c\u0446\u043e \u0438\u043b\u0438 \u0443\u0433\u043e\u043b\u044c\u043a\u0438"
      },
      {
            "Helper",
            "autoswap",
            "Auto Swap",
            "\u041a\u043b\u0430\u0432\u0438\u0448\u0430 \u043c\u0435\u043d\u044f\u0435\u0442 \u043f\u0440\u0435\u0434\u043c\u0435\u0442 \u0432 \u043b\u0435\u0432\u043e\u0439 \u0440\u0443\u043a\u0435 \u0441 \u043f\u0440\u0435\u0434\u043c\u0435\u0442\u043e\u043c \u0438\u0437 \u0432\u044b\u0431\u0440\u0430\u043d\u043d\u043e\u0433\u043e \u0441\u043b\u043e\u0442\u0430 (\u043d\u0430\u043f\u0440\u0438\u043c\u0435\u0440, \u0442\u043e\u0442\u0435\u043c \u0438 \u0441\u0444\u0435\u0440\u0430); \u043b\u043e\u043f\u043d\u0443\u0432\u0448\u0438\u0439 \u0442\u043e\u0442\u0435\u043c \u0437\u0430\u043c\u0435\u043d\u044f\u0435\u0442\u0441\u044f \u043d\u043e\u0432\u044b\u043c. \u0421\u0435\u0440\u0432\u0435\u0440\u044b \u043c\u043e\u0433\u0443\u0442 \u0441\u0447\u0438\u0442\u0430\u0442\u044c \u044d\u0442\u043e \u0447\u0438\u0442\u043e\u043c"
      },
      {
            "Helper",
            "alts",
            "Alt Manager",
            "\u0421\u043f\u0438\u0441\u043e\u043a \u043d\u0438\u043a\u043e\u0432 \u0434\u043b\u044f \u0441\u043c\u0435\u043d\u044b \u0430\u043a\u043a\u0430\u0443\u043d\u0442\u0430 \u0431\u0435\u0437 \u043f\u0435\u0440\u0435\u0437\u0430\u043f\u0443\u0441\u043a\u0430 \u0438\u0433\u0440\u044b (\u043a\u043d\u043e\u043f\u043a\u0430 Accounts \u0432 \u0433\u043b\u0430\u0432\u043d\u043e\u043c \u043c\u0435\u043d\u044e). \u0420\u0430\u0431\u043e\u0442\u0430\u0435\u0442 \u043d\u0430 \u0441\u0435\u0440\u0432\u0435\u0440\u0430\u0445 \u0431\u0435\u0437 \u043b\u0438\u0446\u0435\u043d\u0437\u0438\u0438"
      },
      {
            "Helper",
            "wheelbind",
            "Wheel Bind",
            "\u041a\u043e\u043b\u0435\u0441\u043e \u043c\u044b\u0448\u0438 \u043f\u0440\u0438 \u0437\u0430\u0436\u0430\u0442\u043e\u0439 \u043a\u043b\u0430\u0432\u0438\u0448\u0435 (Alt, Ctrl \u0438\u043b\u0438 Shift) \u043c\u0435\u043d\u044f\u0435\u0442 \u0432\u044b\u0431\u0440\u0430\u043d\u043d\u0443\u044e \u0444\u0443\u043d\u043a\u0446\u0438\u044e. \u0412 \u0447\u0430\u0442\u0435 \u043a\u043e\u043b\u0435\u0441\u043e \u043c\u0435\u043d\u044f\u0435\u0442 \u0440\u0430\u0437\u043c\u0435\u0440 \u0440\u0443\u043a"
      },
      {
            "Helper",
            "alerts",
            "Safety Alerts",
            "\u041f\u0440\u0435\u0434\u0443\u043f\u0440\u0435\u0436\u0434\u0430\u0435\u0442: \u0438\u043d\u0441\u0442\u0440\u0443\u043c\u0435\u043d\u0442 \u0432\u043e\u0442-\u0432\u043e\u0442 \u0441\u043b\u043e\u043c\u0430\u0435\u0442\u0441\u044f, \u043d\u0435\u0442 \u0442\u043e\u0442\u0435\u043c\u0430 \u043f\u0440\u0438 \u043d\u0438\u0437\u043a\u043e\u043c \u0437\u0434\u043e\u0440\u043e\u0432\u044c\u0435, \u0433\u043e\u043b\u043e\u0434"
      },
      {
            "Helper",
            "friends",
            "Friends",
            "\u0414\u0440\u0443\u0437\u044c\u044f \u043f\u043e\u0434\u0441\u0432\u0435\u0447\u0438\u0432\u0430\u044e\u0442\u0441\u044f \u0432 \u043d\u0438\u043a\u0430\u0445. \u041a\u043e\u043c\u0430\u043d\u0434\u044b: /friend add|del|list"
      },
      {
            "Helper",
            "pvpsafe",
            "PvP Safe",
            "\u041d\u0435 \u0434\u0430\u0451\u0442 \u0441\u043b\u0443\u0447\u0430\u0439\u043d\u043e \u0443\u0434\u0430\u0440\u0438\u0442\u044c \u0434\u0440\u0443\u0433\u0430 \u0438\u0437 \u0441\u043f\u0438\u0441\u043a\u0430 Friends"
      },
      {
            "Helper",
            "configs",
            "Config Manager",
            "\u041f\u0440\u043e\u0444\u0438\u043b\u0438 \u043d\u0430\u0441\u0442\u0440\u043e\u0435\u043a. \u041a\u043e\u043c\u0430\u043d\u0434\u044b: /quarry save|load|list <\u0438\u043c\u044f>"
      },
      {
            "Helper",
            "sprint",
            "Auto Sprint",
            "\u0411\u0435\u0433 \u0431\u0435\u0437 \u0437\u0430\u0436\u0430\u0442\u0438\u044f \u043a\u043b\u0430\u0432\u0438\u0448\u0438, \u043a\u0430\u043a \u00ab\u041f\u0435\u0440\u0435\u043a\u043b\u044e\u0447\u0435\u043d\u0438\u0435 \u0441\u043f\u0440\u0438\u043d\u0442\u0430\u00bb"
      },
      {
            "Helper",
            "norender",
            "NoRender",
            "\u0423\u0431\u0438\u0440\u0430\u0435\u0442 \u043e\u0433\u043e\u043d\u044c \u043f\u0435\u0440\u0435\u0434 \u043b\u0438\u0446\u043e\u043c, \u0442\u0440\u044f\u0441\u043a\u0443 \u0438 \u044d\u0444\u0444\u0435\u043a\u0442\u044b \u043f\u043e\u043b\u044f \u0437\u0440\u0435\u043d\u0438\u044f"
      },
      {
            "Helper",
            "fullbright",
            "FullBright",
            "\u041c\u0430\u043a\u0441\u0438\u043c\u0430\u043b\u044c\u043d\u0430\u044f \u044f\u0440\u043a\u043e\u0441\u0442\u044c \u0432 \u0442\u0451\u043c\u043d\u044b\u0445 \u043c\u0435\u0441\u0442\u0430\u0445 (\u043f\u0440\u043e\u0432\u0435\u0440\u044c\u0442\u0435 \u043f\u0440\u0430\u0432\u0438\u043b\u0430 \u0441\u0435\u0440\u0432\u0435\u0440\u0430)"
      },
      {
            "Helper",
            "lowhp",
            "Low Health",
            "\u041a\u0440\u0430\u0441\u043d\u0430\u044f \u043f\u043e\u0434\u0441\u0432\u0435\u0442\u043a\u0430 \u044d\u043a\u0440\u0430\u043d\u0430 \u043f\u0440\u0438 \u043d\u0438\u0437\u043a\u043e\u043c \u0437\u0434\u043e\u0440\u043e\u0432\u044c\u0435"
      },
      {
            "Helper",
            "optimize",
            "Optimization",
            "\u041f\u0440\u043e\u0440\u0438\u0441\u043e\u0432\u043a\u0430 4 \u0447\u0430\u043d\u043a\u0430 \u0438 \u0443\u0441\u043a\u043e\u0440\u0435\u043d\u0438\u0435 \u0438\u0433\u0440\u044b"
      }
   };
   public static final Map<String, List<Config.Setting>> SETTINGS = Map.ofEntries(
      Map.entry(
         "christmas",
         List.of(
            new Config.Setting("menu_snow", "Menu Snow", onOff(), 0, 0, 1),
            new Config.Setting("inv_snow", "Inventory Snow", onOff(), 0, 0, 1),
            new Config.Setting("world_snow", "World Snow", onOff(), 0, 0, 1),
            new Config.Setting("hat_self", "Santa Hat (Me)", onOff(), 0, 0, 1),
            new Config.Setting("hat_others", "Santa Hat (Others)", onOff(), 0, 0, 1),
            new Config.Setting("garland", "Garland", onOff(), 0, 0, 1),
            new Config.Setting("density", "Snow Amount", null, 20, 200, 90)
         )
      ),
      Map.entry(
         "trail",
         List.of(
            new Config.Setting("type", "Style", new String[]{"Ribbon", "Rainbow Ribbon", "Sparkles"}, 0, 0, 0),
            new Config.Setting("density", "Sparkle Amount", null, 1, 8, 3),
            new Config.Setting("length", "Ribbon Length", null, 8, 60, 26)
         )
      ),
      Map.entry("hudscale", List.of(new Config.Setting("global", "Size %", null, 60, 160, 100))),
      Map.entry(
         "autoswap",
         List.of(
            new Config.Setting("key", "Key", new String[]{"R", "G", "X", "C", "V", "Z", "B"}, 0, 0, 0),
            new Config.Setting("slot", "Hotbar Slot", null, 1, 9, 9),
            new Config.Setting("refill", "Replace Popped Totem", onOff(), 0, 0, 1),
            new Config.Setting("delay", "Delay ms", null, 0, 300, 50)
         )
      ),
      Map.entry("hud_armor", List.of(new Config.Setting("bars", "Durability Bars", onOff(), 0, 0, 1))),
      Map.entry(
         "wheelbind",
         List.of(
            new Config.Setting("key", "Hold", new String[]{"Alt", "Ctrl", "Shift"}, 0, 0, 0),
            new Config.Setting("action", "Changes", new String[]{"Hands Size", "Zoom FOV", "Crosshair Size", "ESP Size"}, 0, 0, 0)
         )
      ),
      Map.entry(
         "alerts",
         List.of(
            new Config.Setting("tool", "Tool Breaking", onOff(), 0, 0, 1),
            new Config.Setting("totem", "No Totem", onOff(), 0, 0, 1),
            new Config.Setting("food", "Low Food", onOff(), 0, 0, 1),
            new Config.Setting("ping", "High Ping", onOff(), 0, 0, 1)
         )
      ),
      Map.entry("hud_media", List.of(new Config.Setting("bar", "Progress Bar", onOff(), 0, 0, 1))),
      Map.entry("mainmenu", List.of(new Config.Setting("clock", "Show Clock", onOff(), 0, 0, 1))),
      Map.entry(
         "attackind", List.of(new Config.Setting("style", "Style", new String[]{"Ring", "Bar"}, 0, 0, 0), new Config.Setting("size", "Size", null, 6, 20, 11))
      ),
      Map.entry(
         "killfx",
         List.of(
            new Config.Setting("style", "Style", new String[]{"Burst", "Spirit", "Pulse"}, 0, 0, 0),
            new Config.Setting("color", "Color", new String[]{"Theme", "Rainbow"}, 0, 0, 0),
            new Config.Setting("sound", "Sound", onOff(), 0, 0, 1)
         )
      ),
      Map.entry(
         "cosmetics",
         List.of(
            new Config.Setting("hat", "Hat", new String[]{"None", "Crown", "Top Hat", "Halo", "Horns", "Cat Ears", "Bunny Ears"}, 0, 0, 0),
            new Config.Setting("mask", "Mask", new String[]{"None", "Visor", "Ninja", "Oni"}, 0, 0, 0),
            new Config.Setting("cape", "Cape", onOff(), 0, 0, 0),
            new Config.Setting("self", "On Me", onOff(), 0, 0, 1),
            new Config.Setting("others", "On Quarry Users", onOff(), 0, 0, 1)
         )
      ),
      Map.entry("waypoints", List.of(new Config.Setting("dist", "Show Distance", onOff(), 0, 0, 1), new Config.Setting("size", "Size", null, 70, 140, 100))),
      Map.entry(
         "crosshair",
         List.of(
            new Config.Setting("style", "Style", new String[]{"Cross", "Dot", "Circle", "Square", "Diamond"}, 0, 0, 0),
            new Config.Setting("color", "Color", new String[]{"Theme", "White", "Red", "Rainbow"}, 0, 0, 0),
            new Config.Setting("target", "Red On Target", onOff(), 0, 0, 1),
            new Config.Setting("outline", "Outline", onOff(), 0, 0, 1),
            new Config.Setting("dynamic", "Spread On Move", onOff(), 0, 0, 1),
            new Config.Setting("size", "Size", null, 2, 20, 8),
            new Config.Setting("gap", "Gap", null, 0, 12, 4),
            new Config.Setting("thickness", "Thickness", null, 1, 6, 2)
         )
      ),
      Map.entry(
         "hands",
         List.of(
            new Config.Setting("x", "Main: Left / Right", null, -50, 50, 0),
            new Config.Setting("y", "Main: Down / Up", null, -50, 50, 0),
            new Config.Setting("z", "Main: Far / Close", null, -50, 50, 0),
            new Config.Setting("scale", "Main: Size", null, 50, 150, 100),
            new Config.Setting("ox", "Off: Left / Right", null, -50, 50, 0),
            new Config.Setting("oy", "Off: Down / Up", null, -50, 50, 0),
            new Config.Setting("oz", "Off: Far / Close", null, -50, 50, 0),
            new Config.Setting("oscale", "Off: Size", null, 50, 150, 100)
         )
      ),
      Map.entry(
         "hitcolor",
         List.of(
            new Config.Setting("color", "Color", new String[]{"Red", "Theme", "White", "Rainbow"}, 0, 0, 0),
            new Config.Setting("strength", "Strength", null, 10, 100, 60),
            new Config.Setting("duration", "Duration", null, 100, 800, 350)
         )
      ),
      Map.entry(
         "nametags",
         List.of(
            new Config.Setting("health", "Health Bar", onOff(), 0, 0, 1),
            new Config.Setting("items", "Armor & Items", onOff(), 0, 0, 1),
            new Config.Setting("scaling", "Distance Scale", onOff(), 0, 0, 1),
            new Config.Setting("self", "Show Own (F5)", onOff(), 0, 0, 0),
            new Config.Setting("size", "Size", null, 60, 160, 100),
            new Config.Setting("range", "Range", null, 16, 128, 64)
         )
      ),
      Map.entry(
         "jumpcircles",
         List.of(new Config.Setting("color", "Color", new String[]{"Theme", "Rainbow"}, 0, 0, 0), new Config.Setting("size", "Size", null, 5, 30, 14))
      ),
      Map.entry(
         "chinahat",
         List.of(
            new Config.Setting("color", "Color", new String[]{"Theme", "Rainbow"}, 0, 0, 0),
            new Config.Setting("self", "On Me", onOff(), 0, 0, 1),
            new Config.Setting("others", "On Others", onOff(), 0, 0, 1),
            new Config.Setting("size", "Size", null, 6, 16, 10)
         )
      ),
      Map.entry("dmgnum", List.of(new Config.Setting("range", "Range", null, 8, 48, 24), new Config.Setting("size", "Size", null, 60, 160, 100))),
      Map.entry(
         "hitsound",
         List.of(
            new Config.Setting("type", "Sound", new String[]{"Ding", "Arrow", "Crystal", "Level", "Pop"}, 0, 0, 0),
            new Config.Setting("volume", "Volume", null, 1, 10, 6),
            new Config.Setting("pitch", "Pitch", null, 5, 20, 12)
         )
      ),
      Map.entry(
         "blockoutline",
         List.of(new Config.Setting("color", "Color", new String[]{"Theme", "Rainbow"}, 0, 0, 0), new Config.Setting("fill", "Fill", onOff(), 0, 0, 1))
      ),
      Map.entry("customtime", List.of(new Config.Setting("hour", "Hour", null, 0, 23, 12))),
      Map.entry("customweather", List.of(new Config.Setting("type", "Weather", new String[]{"Clear", "Rain", "Thunder"}, 0, 0, 0))),
      Map.entry("hud_target", List.of(new Config.Setting("mode", "Position", new String[]{"Fixed", "Follow"}, 0, 0, 0))),
      Map.entry("zoom", List.of(new Config.Setting("fov", "Zoom FOV", null, 30, 60, 30))),
      Map.entry("ring", List.of(new Config.Setting("radius", "Ring Radius", null, 4, 16, 8))),
      Map.entry("edge_glow", List.of(new Config.Setting("power", "Intensity", null, 10, 100, 50))),
      Map.entry(
         "hitbox",
         List.of(
            new Config.Setting("target", "Show", new String[]{"Players", "Mobs", "All"}, 0, 0, 0),
            new Config.Setting("color", "Color", colors(), 0, 0, 0),
            new Config.Setting("alpha", "Opacity", null, 20, 100, 100),
            new Config.Setting("range", "Range", null, 8, 64, 32)
         )
      ),
      Map.entry(
         "target_esp",
         List.of(
            new Config.Setting("style", "Style", new String[]{"Ghosts", "Diamond", "Diamonds", "Halo", "Orbs", "Dashed Box", "Solid Box", "Ghost V2"}, 0, 0, 0),
            new Config.Setting("color", "Color", espColors(), 0, 0, 0),
            new Config.Setting("dust", "Floating Dots", onOff(), 0, 0, 1),
            new Config.Setting("size", "Size", null, 5, 20, 10),
            new Config.Setting("speed", "Speed", null, 0, 20, 8),
            new Config.Setting("dash", "Box Dash Length", null, 4, 30, 14)
         )
      ),
      Map.entry(
         "aurora",
         List.of(
            new Config.Setting("intensity", "Intensity", null, 10, 100, 70),
            new Config.Setting("height", "Height", null, 20, 100, 60),
            new Config.Setting("speed", "Speed", null, 1, 20, 8),
            new Config.Setting("palette", "Palette", new String[]{"Classic", "Violet", "Ice", "Theme"}, 0, 0, 0),
            new Config.Setting("night", "Night Only", onOff(), 0, 0, 1)
         )
      ),
      Map.entry(
         "hit_fx",
         List.of(
            new Config.Setting("type", "Style", new String[]{"Sparks", "Ring Pop", "Embers"}, 0, 0, 0),
            new Config.Setting("color", "Color", new String[]{"Theme", "Rainbow", "White", "Red"}, 0, 0, 0),
            new Config.Setting("count", "Amount", null, 1, 12, 6)
         )
      ),
      Map.entry("sprint", List.of(new Config.Setting("water", "Sprint In Water", onOff(), 0, 0, 0))),
      Map.entry(
         "norender",
         List.of(
            new Config.Setting("fire", "Fire Overlay", hideKeep(), 0, 0, 0),
            new Config.Setting("hurt", "Hurt Shake", hideKeep(), 0, 0, 0),
            new Config.Setting("fov", "FOV Effects", hideKeep(), 0, 0, 0),
            new Config.Setting("nausea", "Nausea / Portal", hideKeep(), 0, 0, 0),
            new Config.Setting("bob", "View Bobbing", hideKeep(), 0, 0, 1)
         )
      ),
      Map.entry("hud_keys", List.of(new Config.Setting("extra", "Mouse & Space", onOff(), 0, 0, 1))),
      Map.entry("hud_watermark", List.of(new Config.Setting("name", "Show Nickname", onOff(), 0, 0, 1))),
      Map.entry(
         "hud_arraylist", List.of(new Config.Setting("gradient", "Gradient", onOff(), 0, 0, 1), new Config.Setting("bg", "Background", onOff(), 0, 0, 1))
      ),
      Map.entry("hud_clock", List.of(new Config.Setting("fmt", "Format", new String[]{"24h", "12h"}, 0, 0, 0))),
      Map.entry("hud_speed", List.of(new Config.Setting("unit", "Units", new String[]{"blocks/s", "km/h"}, 0, 0, 0))),
      Map.entry(
         "optimize",
         List.of(
            new Config.Setting("rd", "Render Distance", null, 2, 16, 4),
            new Config.Setting("sim", "Simulation Dist.", null, 5, 12, 6),
            new Config.Setting("particles", "Particles", new String[]{"Keep", "Fewer", "Minimal"}, 0, 0, 0),
            new Config.Setting("clouds", "Clouds", offKeep(), 0, 0, 0),
            new Config.Setting("shadows", "Entity Shadows", offKeep(), 0, 0, 0),
            new Config.Setting("blend", "Biome Blend", offKeep(), 0, 0, 0),
            new Config.Setting("gfx", "Graphics", new String[]{"Fast", "Keep"}, 0, 0, 0),
            new Config.Setting("fps", "FPS Limit", new String[]{"Unlimited", "Keep"}, 0, 0, 0),
            new Config.Setting("vsync", "VSync", offKeep(), 0, 0, 0)
         )
      )
   );
   private static final Set<String> DEFAULT_ON = Set.of(
      "hud_fps",
      "hud_coords",
      "hud_armor",
      "hud_effects",
      "hud_keys",
      "christmas",
      "hud_watermark",
      "hud_arraylist",
      "hud_notify",
      "nametags",
      "jumpcircles",
      "dmgnum",
      "mainmenu",
      "killfx",
      "cosmetics",
      "waypoints",
      "friends",
      "pvpsafe",
      "configs",
      "alerts",
      "seeinblocks",
      "crit",
      "dmgtracker",
      "wheelbind",
      "totempops",
      "crosshairhp",
      "combattimer",
      "hudscale",
      "alts"
   );
   private static final Map<String, Boolean> ON = new HashMap<>();
   private static final Map<String, Integer> VAL = new HashMap<>();
   public static final Map<String, double[]> HUD_POS = new HashMap<>();
   public static final Map<String, Float> HUD_SCALE = new HashMap<>();
   private static int theme = 0;
   private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("quarry_client.json");
   public static final String VERSION = "0.9";

   private static String[] onOff() {
      return new String[]{"Off", "On"};
   }

   private static String[] colors() {
      return new String[]{"Theme", "White", "Red", "Green"};
   }

   private static String[] espColors() {
      int n = THEME_NAMES.length;
      String[] out = new String[n + 4];
      out[0] = "Theme";
      System.arraycopy(THEME_NAMES, 0, out, 1, n);
      out[n + 1] = "White";
      out[n + 2] = "Rainbow";
      out[n + 3] = "Health";
      return out;
   }

   private static String[] offKeep() {
      return new String[]{"Disable", "Keep"};
   }

   private static String[] hideKeep() {
      return new String[]{"Hide", "Keep"};
   }

   public static boolean get(String id) {
      return ON.getOrDefault(id, DEFAULT_ON.contains(id));
   }

   public static void toggle(String id) {
      ON.put(id, !get(id));
      save();
   }

   public static int setting(String feature, String key) {
      List<Config.Setting> list = SETTINGS.get(feature);
      if (list == null) {
         return 0;
      } else {
         for (Config.Setting s : list) {
            if (s.key().equals(key)) {
               int v = VAL.getOrDefault(feature + "." + key, s.def());
               if (s.choices() != null) {
                  return Math.max(0, Math.min(s.choices().length - 1, v));
               }

               return Math.max(s.min(), Math.min(s.max(), v));
            }
         }

         return 0;
      }
   }

   public static void setSettingQuiet(String feature, String key, int v) {
      VAL.put(feature + "." + key, v);
   }

   public static void setSetting(String feature, String key, int v) {
      setSettingQuiet(feature, key, v);
      save();
   }

   public static int accent() {
      return THEME_COLORS[theme];
   }

   public static int accent2() {
      return THEME_COLORS2[theme];
   }

   public static int theme() {
      return theme;
   }

   public static void setTheme(int t) {
      theme = Math.max(0, Math.min(THEME_COLORS.length - 1, t));
      save();
   }

   public static Path file() {
      return FILE;
   }

   public static void load() {
      try {
         if (!Files.exists(FILE)) {
            return;
         }

         JsonObject o = (JsonObject)new Gson().fromJson(Files.readString(FILE), JsonObject.class);

         for (String[] f : FEATURES) {
            if (o.has(f[1])) {
               ON.put(f[1], o.get(f[1]).getAsBoolean());
            }
         }

         for (Entry<String, List<Config.Setting>> e : SETTINGS.entrySet()) {
            for (Config.Setting s : e.getValue()) {
               String k = "s_" + e.getKey() + "." + s.key();
               if (o.has(k)) {
                  VAL.put(e.getKey() + "." + s.key(), o.get(k).getAsInt());
               }
            }
         }

         HUD_POS.clear();
         HUD_SCALE.clear();

         for (Entry<String, JsonElement> en : o.entrySet()) {
            if (en.getKey().startsWith("scale.")) {
               HUD_SCALE.put(en.getKey().substring(6), (float)en.getValue().getAsDouble());
            }
         }

         for (Entry<String, JsonElement> enx : o.entrySet()) {
            String k = enx.getKey();
            if (k.startsWith("pos.") && k.endsWith(".x")) {
               String id = k.substring(4, k.length() - 2);
               String ky = "pos." + id + ".y";
               if (o.has(ky)) {
                  HUD_POS.put(id, new double[]{enx.getValue().getAsDouble(), o.get(ky).getAsDouble()});
               }
            }
         }

         if (o.has("theme")) {
            theme = Math.max(0, Math.min(THEME_COLORS.length - 1, o.get("theme").getAsInt()));
         }
      } catch (Exception var6) {
      }
   }

   public static void save() {
      try {
         JsonObject o = new JsonObject();

         for (String[] f : FEATURES) {
            o.addProperty(f[1], get(f[1]));
         }

         for (Entry<String, List<Config.Setting>> e : SETTINGS.entrySet()) {
            for (Config.Setting s : e.getValue()) {
               o.addProperty("s_" + e.getKey() + "." + s.key(), setting(e.getKey(), s.key()));
            }
         }

         o.addProperty("theme", theme);

         for (Entry<String, Float> e : HUD_SCALE.entrySet()) {
            o.addProperty("scale." + e.getKey(), e.getValue());
         }

         for (Entry<String, double[]> e : HUD_POS.entrySet()) {
            o.addProperty("pos." + e.getKey() + ".x", e.getValue()[0]);
            o.addProperty("pos." + e.getKey() + ".y", e.getValue()[1]);
         }

         Files.writeString(FILE, new Gson().toJson(o));
      } catch (Exception var5) {
      }
   }

   @Environment(EnvType.CLIENT)
   public static record Setting(String key, String label, String[] choices, int min, int max, int def) {
   }
}
