package com.ivry37;
import android.app.*;
import android.content.*;
import android.os.*;
import java.lang.Process;
import java.util.*;
import java.io.*;
import java.util.concurrent.TimeUnit;
import org.json.*;

public final class RunService extends Service {
    static final int NOTICE=128;
    static volatile boolean running,stopping;
    static volatile String title="",result="";
    static volatile long start,duration;
    static volatile int revision;
    static final StringBuilder output=new StringBuilder();
    private volatile Process child;
    private static volatile boolean interactive;
    static ProcessBuilder command(Context c,File root,File work,List<String> args)throws IOException{
        TextFile.inside(root,work);
        String p=c.getFilesDir()+"/usr";
        ArrayList<String> cmd=new ArrayList<>(Arrays.asList(p+"/bin/bash",p+"/bin/ubuntu","--python"));
        cmd.addAll(args);
        ProcessBuilder b=new ProcessBuilder(cmd).directory(work).redirectErrorStream(true);
        Map<String,String> env=b.environment();
        env.put("PREFIX",p);env.put("PATH",p+"/bin:/system/bin");env.put("TMPDIR",p+"/tmp");
        env.put("HOME",c.getFilesDir()+"/home");env.put("IVORY_SESSION_DIR",root.getPath());
        return b;
    }
    static void launch(Activity a,String label,String file,ArrayList<String> args){
        if(running)return;
        a.startForegroundService(new Intent(a,RunService.class).putExtra("title",label)
            .putExtra("file",file).putStringArrayListExtra("args",args));
    }
    static String snapshot(int seen)throws JSONException{
        JSONObject o=new JSONObject().put("title",title).put("running",running).put("result",result)
            .put("duration",running?SystemClock.elapsedRealtime()-start:duration).put("interactive",interactive);
        synchronized(output){if(seen!=-2 && revision!=seen)o.put("output",output.toString()).put("revision",revision);}
        return o.toString();
    }
    static void append(String s){
        synchronized(output){
            output.append(s);
            if(output.length()>49152)output.delete(0,output.length()-40960);
            revision++;
        }
    }
    private Notification notice(boolean done){
        Intent i=new Intent(this,Easy.class).setAction("results").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent open=PendingIntent.getActivity(this,123,i,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        Notification.Builder b=new Notification.Builder(this,SessionService.CHANNEL).setContentTitle(title)
            .setSmallIcon(R.drawable.ic_session).setContentIntent(open).setOnlyAlertOnce(true)
            .setVisibility(Notification.VISIBILITY_PRIVATE).setOngoing(!done).setAutoCancel(done)
            .setContentText(done?result+" · "+duration/1000+" s":"Ejecución en curso")
            .setUsesChronometer(!done).addAction(R.drawable.ic_session,done?"Ver resultado":"Volver",open);
        if(!done)b.addAction(R.drawable.ic_session,"Detener",PendingIntent.getService(this,124,
            new Intent(this,RunService.class).setAction("stop"),PendingIntent.FLAG_IMMUTABLE));
        if(!done)b.addAction(R.drawable.ic_session,"Salir",PendingIntent.getService(this,125,
            new Intent(this,SessionService.class).setAction("com.ivry37.EXIT"),PendingIntent.FLAG_IMMUTABLE));
        return b.build();
    }
    public IBinder onBind(Intent intent){return null;}
    private void stopChild(){
        stopping=true;
        Process p=child;
        if(p!=null)new Thread(()->{
            p.destroy();
            try{if(!p.waitFor(1500,TimeUnit.MILLISECONDS))p.destroyForcibly();}catch(Exception ignored){}
        }).start();
    }
    public int onStartCommand(Intent intent,int flags,int id){
        if(intent==null || "stop".equals(intent.getAction())){
            if(running)stopChild();else stopSelf();
            return START_NOT_STICKY;
        }
        if(running)return START_NOT_STICKY;
        running=true;stopping=false;start=SystemClock.elapsedRealtime();result="";
        title=intent.getStringExtra("title");
        String path=intent.getStringExtra("file");
        interactive=path!=null;
        synchronized(output){output.setLength(0);revision++;}
        SessionService.channel(this);
        startForeground(NOTICE,notice(false));
        new Thread(()->{
            int code=-1;
            try{
                File root=Launcher.current(this),work=root;
                ArrayList<String> args=intent.getStringArrayListExtra("args");
                if(path!=null){
                    File file=new File(path);TextFile.inside(root,file);
                    if(!file.isFile())throw new IOException("No se encontró el script");
                    work=file.getParentFile();
                }
                ProcessBuilder builder=command(this,root,work,args);
                if(stopping)throw new IOException("Cancelado");
                child=builder.start();
                child.getOutputStream().close();
                if(stopping)stopChild();
                try(InputStreamReader in=new InputStreamReader(child.getInputStream(),"UTF-8")){
                    char[] buf=new char[4096];int n;
                    while((n=in.read(buf))>0)append(new String(buf,0,n));
                }
                code=child.waitFor();
            }catch(Exception e){append("\n"+e.getMessage());}
            final int exit=code;
            new Handler(Looper.getMainLooper()).post(()->{
                duration=SystemClock.elapsedRealtime()-start;
                result=stopping?"Detenido":exit==0?"Finalizado":"Error · "+exit;
                child=null;running=false;
                try{
                    SharedPreferences prefs=getSharedPreferences("easy",0);
                    JSONArray old=new JSONArray(prefs.getString("history","[]")),next=new JSONArray();
                    next.put(new JSONObject().put("title",title).put("result",result).put("ms",duration).put("time",System.currentTimeMillis()));
                    for(int i=0;i<Math.min(49,old.length());i++)next.put(old.get(i));
                    prefs.edit().putString("history",next.toString()).apply();
                }catch(Exception ignored){}
                stopForeground(STOP_FOREGROUND_REMOVE);
                try{getSystemService(NotificationManager.class).notify(NOTICE,notice(true));}catch(Exception ignored){}
                stopSelf();
            });
        },"easy-runner").start();
        return START_NOT_STICKY;
    }
    public void onDestroy(){if(running)stopChild();super.onDestroy();}
}
