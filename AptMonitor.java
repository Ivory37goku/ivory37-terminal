package com.ivry37;

import java.io.*;
import java.util.concurrent.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;

final class AptMonitor {
    private static final String[] STAGES={"APT","dpkg","Índices","Descargas"};
    private final SessionService owner;
    private final File root;
    private final ScheduledExecutorService worker=Executors.newSingleThreadScheduledExecutor();
    private volatile int pid=0;
    private int idle=0, quietChecks=0;
    private boolean running;
    private volatile boolean preparing;
    private String previous;
    private volatile long startingUntil;
    private int abandoned;
    void markStarting(){startingUntil=System.nanoTime()+TimeUnit.SECONDS.toNanos(15);}
    private boolean starting(){return startingUntil!=0 && startingUntil-System.nanoTime()>0;}
    private String readState(){
        File state=new File(root.getParentFile(),"tools-state");
        if(!Files.isRegularFile(state.toPath(),LinkOption.NOFOLLOW_LINKS))return "";
        try(FileInputStream in=new FileInputStream(state)){
            byte[] buf=new byte[48];
            int n=in.read(buf);
            if(n<=0)return "";
            String line=new String(buf,0,n,StandardCharsets.US_ASCII).trim();
            return line.matches("[0-9]+ (running|ok|error)") ? line : "";
        }catch(IOException ignored){return "";}
    }
    AptMonitor(SessionService activity){
        owner=activity;
        root=new File(activity.getFilesDir(),"ivory/noble");
        previous=readState();
        preparing=previous.endsWith(" running");
    }
    void start(){worker.execute(this::tick);}
    void stop(){worker.shutdownNow();}
    private int nextDelaySeconds(){
        if(running || preparing || starting())quietChecks=0;
        else if(quietChecks<5)quietChecks++;
        return quietChecks>=5 ? 12 : 3;
    }
    private void tick(){
        poll();
        try{
            worker.schedule(this::tick,nextDelaySeconds(),TimeUnit.SECONDS);
        }catch(RejectedExecutionException stopped){
            if(!worker.isShutdown())throw stopped;
        }
    }
    boolean busy(){
        if(pid>0 || preparing || starting())return true;
        // A manual command may have acquired a lock since the last idle poll.
        try{
            for(int i=0;i<=STAGES.length;i++)if(Main.lockOwner(i)>0)return true;
        }catch(LinkageError unavailable){
            android.util.Log.w("Ivory","No se pudo comprobar APT",unavailable);
        }
        return false;
    }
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
            int tools=Main.lockOwner(4);
            String state=readState();
            if(tools>0){
                preparing=true;abandoned=0;startingUntil=0;
            }
            if(!state.isEmpty() && !state.equals(previous) && (tools<=0 || state.endsWith(" running"))){
                startingUntil=0;abandoned=0;
                previous=state;
                preparing=state.endsWith(" running");
                if(!preparing){
                    running=false;pid=0;idle=0;
                    boolean ok=state.endsWith(" ok");
                    owner.aptState(ok?"Herramientas verificadas":"La preparación no terminó",
                        ok?"Paquetes configurados en Ubuntu":"Revisa el error en la terminal",true,ok?"ok":"error");
                    return;
                }
            }
            int current=0,stage=0;
            boolean uncertain=false;
            for(int i=0;i<STAGES.length;i++){
                int value=Main.lockOwner(i);
                if(value<0)uncertain=true;
                if(value>0){current=value;stage=i;}
            }
            if(current>0){
                pid=current;running=true;idle=0;abandoned=0;
                owner.aptState(STAGES[stage]+" en curso · PID "+pid,lastAction(),false);
            }else if(preparing && tools==0 && !uncertain && !starting() && ++abandoned>=3){
                pid=0;running=false;preparing=false;idle=0;abandoned=0;
                owner.aptState("Preparación interrumpida","Reabre Instalar herramientas que faltan para recuperar",true,"error");
            }else if(preparing || starting()){
                pid=0;idle=0;
                owner.aptState("Preparando herramientas","Verificando la instalación de Ubuntu…",false);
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
