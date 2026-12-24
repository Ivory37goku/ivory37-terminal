package com.ivry37;
import java.util.*;
import java.io.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;

final class Revisions {
    private final File dir;
    Revisions(File home,String key){
        dir=new File(home,"versions/"+UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8)));
    }
    File[] list(){
        File[] files=dir.listFiles(f->f.getName().endsWith(".txt") && f.isFile());
        if(files==null)return new File[0];
        Arrays.sort(files,(a,b)->b.getName().compareTo(a.getName()));
        return files;
    }
    void add(String text)throws IOException{
        Files.createDirectories(dir.toPath());
        Path tmp=Files.createTempFile(dir.toPath(),"version-",".tmp");
        try{
            Files.write(tmp,text.getBytes(StandardCharsets.UTF_8));
            Files.move(tmp,dir.toPath().resolve(System.currentTimeMillis()+"-"+UUID.randomUUID()+".txt"));
        }finally{Files.deleteIfExists(tmp);}
        File[] files=list();
        for(int i=10;i<files.length;i++)files[i].delete();
    }
}
