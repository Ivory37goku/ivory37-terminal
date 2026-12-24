package com.ivry37;
import java.io.*;
import java.util.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;

final class PythonChoice {
    static final String DEFAULT="/opt/ivory-python";
    private final File guest,choice;
    PythonChoice(File files){
        guest=new File(files,"ivory/noble");
        choice=new File(guest,"root/.ivory37-venv");
    }
    boolean valid(String path){
        if(!path.matches("/(root|home|opt)/[\\p{L}\\p{N}_./+ -]+") || (path+"/").contains("/../"))return false;
        File dir=new File(guest,path.substring(1)),bin=new File(dir,"bin/python3");
        return new File(dir,"pyvenv.cfg").isFile() && (bin.canExecute()||Files.isSymbolicLink(bin.toPath()));
    }
    String current(){
        if(choice.isFile() && !Files.isSymbolicLink(choice.toPath()) && choice.length()<4096){
            try(BufferedReader r=Files.newBufferedReader(choice.toPath(),StandardCharsets.UTF_8)){
                String path=r.readLine();
                if(path!=null && valid(path))return path;
            }catch(IOException ignored){}
        }
        return DEFAULT;
    }
    Set<String> options(){
        Set<String> paths=new LinkedHashSet<>();
        paths.add(DEFAULT);paths.add(current());
        for(String base:new String[]{"/root/.venvs","/root","/opt","/home","/root/.virtualenvs"}){
            File dir=new File(guest,base.substring(1));
            String[] files=dir.list();
            if(files==null)continue;
            for(String file:files){
                String path=base+"/"+file;
                if(valid(path))paths.add(path);
                if(paths.size()>=100)return paths;
            }
        }
        return paths;
    }
    void select(String path)throws IOException{
        if(DEFAULT.equals(path)){Files.deleteIfExists(choice.toPath());return;}
        if(!valid(path))throw new IOException("Entorno no disponible. Abre Ubuntu y actívalo una vez.");
        Path tmp=Files.createTempFile(choice.getParentFile().toPath(),".ivory37-venv-",".tmp");
        try{
            Files.write(tmp,(path+"\n").getBytes(StandardCharsets.UTF_8));
            Files.move(tmp,choice.toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
        }finally{Files.deleteIfExists(tmp);}
    }
}
