package com.ivry37;

import android.app.*;
import android.system.*;
import android.widget.Toast;
import java.io.*;
import java.util.*;
import java.util.function.BooleanSupplier;

/** One snapshot on request, never a polling loop in the background. */
final class Processes {
    static final class Job {
        final int pid;
        final String name,start;
        final long rss,ticks;
        Job(int pid)throws Exception{
            this.pid=pid;
            String base="/proc/"+pid;
            if(pid<=1 || pid==android.os.Process.myPid() || Os.stat(base).st_uid!=android.os.Process.myUid())
                throw new IOException();
            try(BufferedReader in=new BufferedReader(new FileReader(base+"/stat"))){
                String line=in.readLine();
                int end=line.lastIndexOf(')');
                name=line.substring(line.indexOf('(')+1,end);
                String[] fields=line.substring(end+2).split(" ");
                start=fields[19];
                rss=Long.parseLong(fields[21])*Os.sysconf(OsConstants._SC_PAGESIZE);
                ticks=Long.parseLong(fields[11])+Long.parseLong(fields[12]);
            }
            try(FileInputStream in=new FileInputStream(base+"/cmdline")){
                byte[] arg=new byte[128];int n=in.read(arg);
                if(n<=0 || new String(arg,0,n,"UTF-8").startsWith("com.ivry37"))throw new IOException();
            }
        }
        public String toString(){
            return name+"  ·  "+pid+"\n"+Ui.size(rss)+" RAM   ·   "+ticks/Math.max(1,Os.sysconf(OsConstants._SC_CLK_TCK))+" s CPU";
        }
    }
    static void show(Activity a,BooleanSupplier busy){
        new Thread(()->{
            List<Job> jobs=new ArrayList<>();
            String[] ids=new File("/proc").list();
            if(ids!=null)for(String id:ids){
                if(!Character.isDigit(id.charAt(0)))continue;
                try{jobs.add(new Job(Integer.parseInt(id)));}catch(Exception gone){}
            }
            jobs.sort((x,y)->Long.compare(y.rss,x.rss));
            String[] rows=new String[jobs.size()];
            for(int i=0;i<rows.length;i++)rows[i]=jobs.get(i).toString();
            ActivityManager.MemoryInfo info=new ActivityManager.MemoryInfo();
            a.getSystemService(ActivityManager.class).getMemoryInfo(info);
            String title="Procesos · "+rows.length+"\nLibre · "+Ui.size(info.availMem)+" RAM · "+Ui.size(a.getFilesDir().getUsableSpace())+" disco";
            a.runOnUiThread(()->{
                if(a.isFinishing() || a.isDestroyed())return;
                new AlertDialog.Builder(a).setTitle(title).setItems(rows,(d,i)->{
                    Job j=jobs.get(i);
                    new AlertDialog.Builder(a).setTitle("¿Detener "+j.name+" ("+j.pid+")?")
                        .setMessage("Puedes perder el trabajo sin guardar.")
                        .setNegativeButton("Cancelar",null).setPositiveButton("Detener",(dialog,w)->{
                            try{
                                if(busy.getAsBoolean()){Toast.makeText(a,"Espera a que termine APT",Toast.LENGTH_SHORT).show();return;}
                                if(!new Job(j.pid).start.equals(j.start))throw new IOException();
                                Os.kill(j.pid,OsConstants.SIGTERM);
                                Toast.makeText(a,"Se solicitó el cierre",Toast.LENGTH_SHORT).show();
                            }catch(Exception e){Toast.makeText(a,"Proceso no disponible",Toast.LENGTH_SHORT).show();}
                        }).show();
                }).setPositiveButton("Actualizar",(d,i)->show(a,busy)).setNegativeButton("Cerrar",null).show();
            });
        },"process-snapshot").start();
    }
}
