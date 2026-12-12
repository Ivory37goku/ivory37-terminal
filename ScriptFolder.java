package com.ivry37;

import java.io.File;
import java.io.IOException;

final class ScriptFolder {
    static boolean validName(String s){
        return s!=null && s.endsWith(".py") && s.length()>3 && !s.startsWith("-") &&
            !s.matches("(?s).*[/\\\\:\\p{Cntrl}].*");
    }
    static File preferred(File dir){
        File nested=new File(dir,"scripts3");
        java.io.FilenameFilter py=(parent,name)->validName(name) && !name.startsWith(".") && new File(parent,name).isFile();
        String[] first=dir.list(py), second=nested.list(py);
        return first!=null && first.length==0 && second!=null && second.length>0?nested:dir;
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
