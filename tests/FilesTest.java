package com.ivry37;
import java.io.*;
import java.nio.file.*;
public class FilesTest {
    interface Task {void run()throws IOException;}
    static void rejects(Task task){
        try{task.run();}catch(IOException expected){return;}
        throw new AssertionError("Se esperaba un error");
    }
    public static void main(String[] args)throws Exception{
        assert "1.23".equals(Versions.fromApk("Termux-Ivory37-1.23.apk"));
        assert Versions.fromApk("ivory37-terminal-1.22.1-x64.exe")==null;
        assert Versions.fromApk("Termux-Ivory37-1.23.apk.sig")==null;
        assert Versions.compare("1.22","1.22.0")==0;
        assert Versions.compare("1.9","1.22")<0 && Versions.compare("2.0","1.22")>0 && Versions.compare("1.22.1","1.22")>0;

        File base=Files.createDirectory(Paths.get(args[0],"editor")).toFile();
        File root=Files.createDirectory(base.toPath().resolve("mis scripts")).toFile();
        File script=TextFile.create(root,root,"niño's.py");
        assert TextFile.command(script).equals("python '"+root.getPath()+"/niño'\\''s.py'");
        assert TextFile.command(new File("a.txt"))==null;
        TextFile open=TextFile.open(root,script);
        open.save(root,"print('á')\r\n");
        open.save(root,"print('é')\r\n");
        assert new String(Files.readAllBytes(script.toPath()),"UTF-8").equals("print('é')\r\n");
        assert root.list().length==1;
        rejects(()->TextFile.create(root,root,"niño's.py"));
        for(String bad:new String[]{"","..","a/b","-x"," a","a\nb"})rejects(()->TextFile.create(root,root,bad));
        Files.write(script.toPath(),"externo".getBytes("UTF-8"));
        rejects(()->open.save(root,"perdido"));
        assert new String(Files.readAllBytes(script.toPath()),"UTF-8").equals("externo");
        File binary=new File(root,"binario");
        Files.write(binary.toPath(),new byte[]{(byte)0xff,0});
        rejects(()->TextFile.open(root,binary));
        Files.write(binary.toPath(),new byte[TextFile.LIMIT+1]);
        rejects(()->TextFile.open(root,binary));
        File secret=new File(base,"secreto");
        Files.write(secret.toPath(),new byte[]{65});
        rejects(()->TextFile.open(root,secret));
        File link=new File(root,"enlace");
        Files.createSymbolicLink(link.toPath(),secret.toPath());
        rejects(()->TextFile.open(root,link));
        System.out.println("Editor y versiones comprobados");
    }
}
