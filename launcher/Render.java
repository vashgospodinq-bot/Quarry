package quarry.client;
import java.awt.image.*;
import java.io.*;
import javax.imageio.ImageIO;
public class Render {
    public static void main(String[] args) throws Exception {
        PlanetKernel p=new PlanetKernel();
        int[] pixels=new int[p.W*p.H];
        var img=new BufferedImage(p.W,p.H,BufferedImage.TYPE_INT_ARGB);
        p.frame(pixels,42);
        img.setRGB(0,0,p.W,p.H,pixels,0,p.W);
        ImageIO.write(img,"png",new File("out/orbit.png"));
        var logo=ImageIO.read(new File("../src/main/resources/assets/quarry_client/textures/gui/quarry_mark.png"));
        var raw=new ByteArrayOutputStream();
        ImageIO.write(logo,"png",raw);
        try(var f=new DataOutputStream(new FileOutputStream("out/logo.ico"))){
            f.write(new byte[]{0,0,1,0,1,0,(byte)logo.getWidth(),(byte)logo.getHeight(),0,0,1,0,32,0});
            f.writeInt(Integer.reverseBytes(raw.size()));f.writeInt(Integer.reverseBytes(22));raw.writeTo(f);
        }
    }
}
