package quarry.client;

/** Private SystemSRC package boundary. No Minecraft names cross remapping here. */
public interface SystemSource {
    interface Game {
        boolean flag(String name);
        double value(String name);
        void act(String name,double value);
        void message(String text);
        boolean key(int key);
    }
    interface Port {
        void add(String id,String label,String category);
        void option(String id,String key,String kind,double initial,double min,double max,double step,String[] labels);
    }
    void register(Port port,Game game);
    void set(String id,String key,double value);
    void enable(String id,boolean enabled);
    void tick();
    double zoom();
    float animation(String id,boolean enabled);
    float hover(String id,boolean hovered);
    float progress(boolean zooming);
    String description(String id);
}
