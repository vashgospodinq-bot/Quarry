package quarry.client;

import net.minecraft.client.MinecraftClient;
import java.nio.file.*;
import java.io.IOException;
import java.util.*;

final class SessionHealth {
    private static Path marker;
    private static int frames;
    private static boolean written;
    static void start(){
        marker=Config.file().resolveSibling("quarry_beta").resolve("boot-count");
        try{
            int previous=Files.isRegularFile(marker)?Integer.parseInt(Files.readString(marker).strip()):0;
            if(previous>=2){BetaSystem.safe=true;BetaSystem.welcome=true;}
            BetaSystem.write(marker,Integer.toString(Math.min(2,previous+1)));
            written=true;
        }catch(IOException|NumberFormatException e){written=false;}
    }
    static void stable(){
        if(written&&++frames>=200)clean();
    }
    static void clean(){
        if(!written)return;
        try{Files.deleteIfExists(marker);}catch(IOException ignored){}
        written=false;
    }
    /** No raw reports in chat. Extract only the exception type and first matching Quarry frames. */
    static String diagnose(MinecraftClient mc) throws IOException {
        Path root=mc.runDirectory.toPath().resolve("crash-reports");
        if(!Files.isDirectory(root))return "В этой установке нет отчётов о сбое";
        try(var list=Files.list(root)){
            var report=list.filter(p->Files.isRegularFile(p,LinkOption.NOFOLLOW_LINKS)&&p.getFileName().toString().matches("crash-[0-9_.-]+-client[.]txt"))
                .max(Comparator.comparing(p->p.getFileName().toString()));
            if(report.isEmpty())return "Нет отчётов клиента";
            List<String> frames=new ArrayList<>();
            String exception="";
            try(var reader=Files.newBufferedReader(report.get())){
                for(int i=0;i<650;i++){
                    String row=reader.readLine();if(row==null)break;
                    String name=row.strip().replaceFirst("^Caused by: ","").split(":",2)[0];
                    if(name.matches("[a-zA-Z0-9._$]+(Exception|Error)"))exception=name;
                    if(frames.size()<4&&name.matches("at quarry[.]client[.][a-zA-Z0-9._$]+[(].*"))
                        frames.add(name.substring(3,name.indexOf('(')));
                }
            }
            return report.get().getFileName()+" · "+exception+" · "+(frames.isEmpty()?"В стеке не найден Quarry":String.join(" ← ",frames));
        }
    }
}
