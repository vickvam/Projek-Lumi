package id.lumitube.app;
public final class Version {
    public static int code(String tag){
        if(!tag.matches("v[0-9]{1,4}[.][0-9]{1,2}[.][0-9]{1,2}")) throw new IllegalArgumentException();
        String[] parts=tag.substring(1).split("[.]");
        return Integer.parseInt(parts[0])*10000+Integer.parseInt(parts[1])*100+Integer.parseInt(parts[2]);
    }
}
