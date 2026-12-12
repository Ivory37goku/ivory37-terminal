package com.ivry37;

import java.io.File;
import java.io.IOException;

final class ScriptFolder {
    static boolean check(File folder){
        try{
            if(!folder.isDirectory() && !folder.mkdirs() && !folder.isDirectory())return false;
            if(!folder.canExecute() || folder.list()==null)return false;
            File probe=File.createTempFile(".ivory-access-", ".tmp",folder);
            return probe.delete();
        }catch(IOException | SecurityException ex){return false;}
    }
}
