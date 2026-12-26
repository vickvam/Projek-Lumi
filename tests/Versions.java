import id.lumitube.app.Version;
public class Versions {
    public static void main(String[] args){
        if(Version.code("v1.0.0")!=10000 || Version.code("v1.10.2")<=Version.code("v1.9.99"))throw new AssertionError();
        for(String v:new String[]{"v1.2","v1.1.2-alpha","v1.100.0","../v2.0.0","v9.x.9"}){
            try{Version.code(v);throw new AssertionError();}catch(IllegalArgumentException expected){}
        }
        System.out.println("Version OK");
    }
}
