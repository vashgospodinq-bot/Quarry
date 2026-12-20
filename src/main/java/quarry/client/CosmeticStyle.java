package quarry.client;

final class CosmeticStyle {
   static final String[] KEYS = {"capeTint", "hatTint", "faceTint", "wingTint", "petTint", "wearTint","mascotTint","wristTint"};
   static final String[] COLORS = {"Original", "Lilac", "Rose", "Ice", "Mint", "Sun", "Pearl", "Prism"};
   private static final int[] RGB = {0, 0xB185FF, 0xFF79AC, 0x68CDFF, 0x64FFD1, 0xFFBC50, 0xF5F7FF};

   static Config.Setting tint(int slot, String label) {
      return new Config.Setting(KEYS[slot], label, COLORS, 0, 0, 0);
   }

   static int color(int slot, int original) {
      return resolve(Config.setting("cosmetics", KEYS[slot]),original);
   }

   static int resolve(int index,int original){
      if (index == 0) return original;
      if (index == RGB.length) return Fx.hsv((System.nanoTime() % 6500000000L) / 6500000000F, .62F, 1F);
      return RGB[index];
   }
}
