package com.ivry37;

import java.io.*;
import java.util.concurrent.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;

final class AptMonitor {
    private static final String[] STAGES={"APT","dpkg","Índices","Descargas"};
    private final Main owner;
    private final File root;
    private final ScheduledExecutorService worker=Executors.newSingleThreadScheduledExecutor();
    private volatile int pid=0;
    private int idle=0;
    private boolean running;
    AptMonitor(Main activity){
        owner=activity;
        root=new File(activity.getFilesDir(),"ivory/noble");
    }
    void start(){worker.scheduleWithFixedDelay(this::poll,0,3,TimeUnit.SECONDS);}
    void stop(){worker.shutdownNow();}
    boolean busy(){return pid>0;}
    private String lastAction(){
        try{
            File log=new File(root,"var/log/dpkg.log");
            if(!Files.isRegularFile(log.toPath(),LinkOption.NOFOLLOW_LINKS)
                    || !log.getCanonicalPath().startsWith(root.getCanonicalPath()+"/"))return "";
            try(RandomAccessFile f=new RandomAccessFile(log,"r")){
                long size=f.length();
                byte[] bytes=new byte[(int)Math.min(2048,size)];
                f.seek(size-bytes.length);
                f.readFully(bytes);
                String[] lines=new String(bytes,StandardCharsets.UTF_8).split("\n");
                for(int i=lines.length-1;i>=0;i--){
                    String[] fields=lines[i].split(" ");
                    if(fields.length<5 || !fields[2].equals("status") || !fields[4].matches("[a-zA-Z0-9+.:_-]+"))continue;
                    long age=Math.max(0,(System.currentTimeMillis()-log.lastModified())/1000);
                    if(age>3600)return "";
                    return "Último cambio · "+fields[4].split(":")[0]+" · "+(age<60?age+" s":age/60+" min");
                }
            }
        }catch(IOException|SecurityException ignored){}
        return "";
    }
    private void poll(){
        try{
            int current=0,stage=0;
            boolean uncertain=false;
            for(int i=0;i<STAGES.length;i++){
                int value=Main.lockOwner(i);
                if(value<0)uncertain=true;
                if(value>0){current=value;stage=i;}
            }
            if(current>0){
                pid=current;running=true;idle=0;
                owner.aptState(STAGES[stage]+" en curso · PID "+pid,lastAction(),false);
            }else if(running && uncertain){
                idle=0;
                owner.aptState("No se pudo consultar APT","Revisa la terminal",false);
            }else if(running && ++idle>=3){
                pid=0;running=false;
                owner.aptState("APT ha liberado los bloqueos","Revisa el resultado en la terminal",true);
            }
        }catch(RuntimeException|LinkageError problem){
            android.util.Log.w("Ivory","No se pudo comprobar APT",problem);
        }
    }
}
