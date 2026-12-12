package com.ivry37;

import java.io.File;
import java.io.IOException;

final class ScriptFolder {
    static boolean validName(String s){
        return s!=null && s.endsWith(".py") && s.length()>3 && !s.startsWith("-") &&
            !s.matches("(?s).*[/\\\\:\\p{Cntrl}].*");
    }
    static File importFile(File dir,String name,java.io.InputStream in) throws IOException {
        if(!validName(name))throw new IOException("Nombre no válido");
        File target=new File(dir,name);
        try(java.io.OutputStream out=java.nio.file.Files.newOutputStream(target.toPath(),java.nio.file.StandardOpenOption.CREATE_NEW)){
            try{
                byte[] buffer=new byte[16384];
                int n;
                while((n=in.read(buffer))!=-1)out.write(buffer,0,n);
            }catch(IOException e){target.delete();throw e;}
        }
        return target;
    }
    static boolean check(File folder){
        try{
            if(!folder.isDirectory() && !folder.mkdirs() && !folder.isDirectory())return false;
            if(!folder.canExecute() || folder.list()==null)return false;
            File probe=File.createTempFile(".ivory-access-", ".tmp",folder);
            return probe.delete();
        }catch(IOException | SecurityException ex){return false;}
    }
}
