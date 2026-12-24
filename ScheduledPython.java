package com.ivry37;
import android.app.job.*;
import android.content.*;
import android.os.PersistableBundle;
import java.io.*;
import java.util.concurrent.TimeUnit;
import java.nio.file.*;

public final class ScheduledPython extends JobService {
    static final int ID=3726;
    private volatile Process child;
    private volatile boolean stopped;
    static String plan(Extras a,File root,File file,int minutes)throws Exception{
        TextFile code=TextFile.open(root,file);
        File snapshot=File.createTempFile("job-", ".py",a.getFilesDir());
        Files.write(snapshot.toPath(),code.text.getBytes("UTF-8"));
        PersistableBundle data=new PersistableBundle();
        data.putString("snapshot",snapshot.getName());
        data.putString("root",root.getPath());
        data.putString("name",file.getName());
        long wait=minutes*60000L;
        JobInfo job=new JobInfo.Builder(ID,new ComponentName(a,ScheduledPython.class))
            .setExtras(data).setMinimumLatency(wait).build();
        if(a.getSystemService(JobScheduler.class).schedule(job)!=JobScheduler.RESULT_SUCCESS){
            snapshot.delete();throw new IOException("Android rechazó la tarea");
        }
        for(File f:a.getFilesDir().listFiles())if(f.getName().matches("job-[0-9]+[.]py")&&!f.equals(snapshot))f.delete();
        return "Programado · "+file.getName()+" en "+minutes+" min o más";
    }
    public boolean onStartJob(JobParameters args){
        stopped=false;
        new Thread(()->{
            File script=new File(getFilesDir(),args.getExtras().getString("snapshot"));
            String result;
            try{
                File root=new File(args.getExtras().getString("root"));
                String p=getFilesDir()+"/usr";
                ProcessBuilder b=new ProcessBuilder(p+"/bin/bash",p+"/bin/ubuntu","--python","-I","-");
                b.directory(root).redirectInput(script).redirectOutput(new File("/dev/null")).redirectErrorStream(true);
                b.environment().put("PREFIX",p);b.environment().put("PATH",p+"/bin:/system/bin");
                b.environment().put("TMPDIR",p+"/tmp");b.environment().put("HOME",getFilesDir()+"/home");
                b.environment().put("IVORY_SESSION_DIR",root.getPath());
                child=b.start();
                if(stopped || !child.waitFor(120,TimeUnit.SECONDS)){child.destroyForcibly();result="Interrumpido";}
                else result="Estado "+child.exitValue();
            }catch(Exception e){result="No se pudo iniciar el script";}
            finally{script.delete();}
            getSharedPreferences("quick",0).edit().putString("result",args.getExtras().getString("name")+" · "+result).apply();
            if(!stopped)jobFinished(args,false);
        },"scheduled-python").start();
        return true;
    }
    public boolean onStopJob(JobParameters args){
        stopped=true;Process p=child;if(p!=null)p.destroyForcibly();return false;
    }
}
