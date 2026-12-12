package com.ivry37;

import java.io.File;
import java.io.IOException;

final class ScriptFolder {
    static boolean validName(String s){
        return s!=null && s.endsWith(".py") && s.length()>3 && !s.startsWith("-") &&
            !s.matches("(?s).*[/\\\\:\\p{Cntrl}].*");
    }
    static boolean validPath(String path){
        if(!path.matches("/storage/(emulated/0|[A-Fa-f0-9]{4}-[A-Fa-f0-9]{4})/[^:\\p{Cntrl}]+"))return false;
        for(String part:path.substring(1).split("/",-1)){
            if(part.isEmpty() || part.equals(".") || part.equals(".."))return false;
        }
        return true;
    }
    static File resolve(String id) throws IOException {
        int sep=id.indexOf(':');
        if(sep>0){
            String volume=id.substring(0,sep);
            String base=volume.equals("primary")?"emulated/0":volume;
            String path="/storage/"+base+"/"+id.substring(sep+1);
            if(validPath(path) && new File(path).getCanonicalPath().equals(path))return new File(path);
        }
        throw new IOException("Elige una subcarpeta local válida.");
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
