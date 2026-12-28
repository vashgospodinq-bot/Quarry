package quarry.client;

/** Shared presentation presets. IDs 0..2 remain compatible with existing profiles. */
final class Look {
    static final String[] NAMES={"OLD","NEW","Minimalism","Liquid","Obsidian","Frost","OLED","Iris"};
    static int id(){return Config.setting("hudscale","edition");}
    static boolean compact(){return id()>=2;}
    static boolean glass(){return Config.get("liquidui")||id()==3;}
    static int surface(int original){
        return switch(id()){
            case 3 -> 0xb2141730;
            case 4 -> 0xfa0e0918;
            case 5 -> 0xe321364e;
            case 6 -> 0xff000000;
            case 7 -> 0xed121226;
            default -> original;
        };
    }
    static int accent(int original){
        return switch(id()){
            case 4 -> 0xffac68ff;
            case 5 -> 0xff84dafa;
            case 6 -> 0xffdadbe2;
            case 7 -> Iris.hue(0);
            default -> original;
        };
    }
}
