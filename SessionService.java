package com.ivry37;

import android.app.*;
import android.content.*;
import android.graphics.drawable.Icon;
import android.os.*;
import java.util.HashSet;
import java.io.*;
import java.util.concurrent.*;
import android.util.Base64;

public final class SessionService extends Service {
    static final String CHANNEL="terminal_active";
    private static final int NOTICE=37;
    private final HashSet<String> sessions=new HashSet<>();
    final class Local extends Binder {
        SessionService owner(){return SessionService.this;}
    }
    private final Local binder=new Local();

    static void channel(Context context){
        NotificationChannel c=new NotificationChannel(CHANNEL,"Termux 工V龱尺ㄚ㇌7 · Sesión activa",NotificationManager.IMPORTANCE_LOW);
        c.setDescription("Permite volver a la sesión en curso.");
        c.setShowBadge(false);
        c.setSound(null,null);
        c.enableVibration(false);
        context.getSystemService(NotificationManager.class).createNotificationChannel(c);
    }

    // Different actions keep one binding per session, including across processes.
    static final class Link implements ServiceConnection {
        private Activity owner;
        void open(Activity activity,String name){
            activity.runOnUiThread(()->{
                if(owner!=null || activity.isFinishing() || activity.isDestroyed())return;
                Intent i=new Intent(activity,SessionService.class).setAction(name);
                if(activity.bindService(i,this,Context.BIND_AUTO_CREATE))owner=activity;
            });
        }
        void close(Activity activity){
            activity.runOnUiThread(()->{
                if(owner!=null){owner.unbindService(this);owner=null;}
            });
        }
        public void onServiceConnected(ComponentName name,IBinder service){}
        public void onServiceDisconnected(ComponentName name){}
    }

    // 0 = hidden, 1 = basic console, 2 = full terminal. Binding another
    // view must not decode the logo or publish the same notification again.
    private int noticeMode;
    private void refresh(){
        if(exiting)return;
        int next=active?2:sessions.isEmpty()?0:1;
        if(next==noticeMode)return;
        if(next==0){
            stopForeground(STOP_FOREGROUND_REMOVE);
            noticeMode=0;
            return;
        }
        Intent open=active?new Intent(this,Main.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP):
            Intent.makeMainActivity(new ComponentName(this,Launcher.class))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        PendingIntent back=PendingIntent.getActivity(this,active?39:NOTICE,open,
            PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        String title=active?"Terminal completa activa":"Consola básica activa";
        Notification.Builder b=new Notification.Builder(this,CHANNEL)
            .setSmallIcon(R.drawable.ic_session)
            .setLargeIcon(Icon.createWithResource(this,R.drawable.logo))
            .setColor(0xff00bda6).setContentTitle(title)
            .setContentText(forceUntil==0?"Toca para volver a tu sesión":"Instalación en curso. Pulsa Salir otra vez para cortarla.")
            .addAction(new Notification.Action.Builder(Icon.createWithResource(this,R.drawable.ic_session),"Salir",
                PendingIntent.getService(this,40,new Intent(this,SessionService.class).setAction(EXIT),
                    PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT)).build())
            .addAction(new Notification.Action.Builder(Icon.createWithResource(this,R.drawable.ic_session),"Volver",back).build())
            .setContentIntent(back).setCategory(Notification.CATEGORY_SERVICE)
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setOngoing(true).setOnlyAlertOnce(true).setShowWhen(false);
        if(Build.VERSION.SDK_INT>=31)b.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE);
        if(active)b.addAction(new Notification.Action.Builder(Icon.createWithResource(this,R.drawable.ic_session),"Detener",
            PendingIntent.getService(this,41,new Intent(this,SessionService.class).setAction("interrupt"),PendingIntent.FLAG_IMMUTABLE)).build());
        startForeground(NOTICE,b.build());
        noticeMode=next;
    }
    private static final String EXIT="com.ivry37.EXIT";
    private boolean exiting;
    private long forceUntil;
    // Interrupting dpkg can damage Ubuntu, so an installation needs a second press.
    private void requestExit(){
        if(exiting)return;
        if(busy() && SystemClock.elapsedRealtime()>=forceUntil){
            long until=forceUntil=SystemClock.elapsedRealtime()+10000;
            noticeMode=0;
            refresh();
            ui.postDelayed(()->{
                if(exiting || forceUntil!=until)return;
                forceUntil=0;noticeMode=0;
                refresh();
            },10000);
            return;
        }
        exit();
    }
    private synchronized void exit(){
        exiting=true;
        getSharedPreferences("tabs",MODE_PRIVATE).edit().clear().apply();
        for(Tab t:tabs)t.dispose();
        // Close the screens first: Android could otherwise reopen one when its process ends.
        for(ActivityManager.AppTask task:getSystemService(ActivityManager.class).getAppTasks()){
            try{task.finishAndRemoveTask();}catch(RuntimeException ignored){}
        }
        if(monitor!=null){monitor.stop();monitor=null;}
        active=false;
        signalAll(1); // SIGHUP lets shells save their history

        stopForeground(STOP_FOREGROUND_REMOVE);
        getSystemService(NotificationManager.class).cancel(38);
        noticeMode=0;
        stopSelf();
        // A plain thread: onDestroy may clear the handler before the time is up.
        new Thread(()->{
            SystemClock.sleep(800);
            signalAll(9);
            android.os.Process.killProcess(android.os.Process.myPid());
        },"exit").start();
    }
    /** Every process of this app's own user, except this one. The interface only gets the final signal. */
    private void signalAll(int signal){
        String[] names=new File("/proc").list();
        if(names==null)return;
        for(String name:names){
            if(!name.matches("[0-9]+"))continue;
            int pid=Integer.parseInt(name);
            try{
                if(pid==android.os.Process.myPid() || android.system.Os.stat("/proc/"+name).st_uid!=android.os.Process.myUid())continue;
                if(signal!=9 && isInterface(name))continue;
                android.system.Os.kill(pid,signal);
            }catch(android.system.ErrnoException gone){}
        }
    }
    private boolean isInterface(String pid){
        try(FileInputStream in=new FileInputStream("/proc/"+pid+"/cmdline")){
            byte[] data=new byte[256];
            int n=in.read(data);
            return n>0 && new String(data,0,n,java.nio.charset.StandardCharsets.UTF_8).split("\0")[0].split(":")[0].equals(getPackageName());
        }catch(IOException e){return true;}
    }
    public void onCreate(){
        super.onCreate();
        channel(this);
        SharedPreferences saved=getSharedPreferences("tabs",MODE_PRIVATE);
        int count=Math.min(4,saved.getInt("count",1));
        while(tabs.size()<count)tabs.add(new Tab());
        current=tabs.get(Math.max(0,Math.min(tabs.size()-1,saved.getInt("current",0))));
    }
    public IBinder onBind(Intent intent){
        if(!"view".equals(intent.getAction()))sessions.add(intent.getAction());
        refresh();
        return binder;
    }
    public boolean onUnbind(Intent intent){
        sessions.remove(intent.getAction());
        refresh();
        return true;
    }
    public void onRebind(Intent intent){
        if(!"view".equals(intent.getAction()))sessions.add(intent.getAction());
        refresh();
    }
    void aptState(String title,String detail,boolean done){
        aptState(title,detail,done,"neutral");
    }
    void aptState(String title,String detail,boolean done,String result){
        final AptMonitor source=monitor;
        if(source==null || Thread.currentThread().isInterrupted())return;
        String status="aptStatus("+org.json.JSONObject.quote(title)+","+org.json.JSONObject.quote(detail)+","+done+","+org.json.JSONObject.quote(result)+")";
        if(status.equals(lastStatus))return;
        ui.post(()->{
            if(!active || monitor!=source || status.equals(lastStatus))return;
            lastStatus=status;
            if(current.readyView!=null)current.readyView.show(status);
            if(done && "error".equals(result))logFailure(title+" · "+detail);
            if(done){
                android.app.NotificationManager nm=getSystemService(android.app.NotificationManager.class);
                if(!nm.areNotificationsEnabled())return;
                Intent open=new Intent(this,Main.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
                android.app.PendingIntent intent=android.app.PendingIntent.getActivity(this,38,open,android.app.PendingIntent.FLAG_IMMUTABLE|android.app.PendingIntent.FLAG_UPDATE_CURRENT);
                try{
                    nm.notify(38,new android.app.Notification.Builder(this,SessionService.CHANNEL)
                        .setSmallIcon(R.drawable.ic_session).setContentTitle(title).setContentText(detail)
                        .setContentIntent(intent).setAutoCancel(true).setTimeoutAfter(300000).build());
                }catch(SecurityException ignored){}
                resultPosted=true;
            }else if(resultPosted){
                getSystemService(NotificationManager.class).cancel(38);
                resultPosted=false;
            }
        });
    }
    // The Activity can be destroyed while the child is still using its PTY.
    // Keep a rolling history and only one unacknowledged frame in WebView.
    private final Handler ui=new Handler(Looper.getMainLooper());
    private volatile AptMonitor monitor;
    private volatile String lastStatus;
    private boolean resultPosted;
    volatile boolean active;
    @Override public int onStartCommand(Intent intent,int flags,int id){
        if(intent!=null && EXIT.equals(intent.getAction())){requestExit();return START_NOT_STICKY;}
        if(intent!=null && "interrupt".equals(intent.getAction()) && active){
            if(busy())android.widget.Toast.makeText(this,"Espera a que termine APT",android.widget.Toast.LENGTH_SHORT).show();
            else current.interrupt();
        }
        if(!active)stopSelf(id);
        return START_NOT_STICKY;
    }
    boolean busy(){return monitor!=null && monitor.busy();}

    private final java.util.ArrayList<Tab> tabs=new java.util.ArrayList<>();
    private volatile Tab current=new Tab();
    { tabs.add(current); }
    private int sequence;
    void attach(Main a,int c,int r,boolean tools){
        current.attach(a,c,r,tools);
        displayTabs(a);
    }
    void detach(Main a){current.detach(a);}
    void size(Main a,int c,int r){current.size(a,c,r);}
    void send(Main a,String text){current.send(a,text);}
    void ack(Main a,int seq){current.ack(a,seq);}
    void end(Main a){
        if(tabs.size()==1)current.end(a);
        else change(a,-2);
    }
    void mirror(Main a,int index,long offset){
        if(a!=current.view || index<0 || index>=tabs.size())return;
        Tab other=tabs.get(index);
        if(other==current)return;
        synchronized(other){
            long end=other.written;
            if(offset==end)return;
            boolean reset=offset<0 || offset>end || end-offset>32768;
            int n=(int)(reset?Math.min(end,32768):end-offset);
            int start=(int)((end-n)%other.history.length);
            int first=Math.min(n,other.history.length-start);
            byte[] copy=new byte[n];
            System.arraycopy(other.history,start,copy,0,first);
            System.arraycopy(other.history,0,copy,first,n-first);
            a.show("mirrorFeed("+index+","+end+","+reset+",'"+Base64.encodeToString(copy,Base64.NO_WRAP)+"')");
        }
    }
    private void displayTabs(Main a){
        getSharedPreferences("tabs",MODE_PRIVATE).edit().putInt("count",tabs.size())
            .putInt("current",tabs.indexOf(current)).apply();
        a.show("renderTabs("+tabs.size()+","+tabs.indexOf(current)+")");
    }
    void change(Main a,int n){
        if(exiting || current.view!=a || n < -2 || n>=tabs.size())return;
        if(n==-1 && tabs.size()>=4)return;
        if(n==-2 && tabs.size()==1)return;
        if(n==-2 && busy()){
            android.widget.Toast.makeText(this,"Espera a que termine APT",android.widget.Toast.LENGTH_SHORT).show();
            return;
        }
        if(n>=0 && current==tabs.get(n) && current.active)return;
        Tab old=current;
        int c=old.cols,r=old.rows;
        old.detach(a);
        if(n==-2){
            int index=tabs.indexOf(old);
            a.show("dropped("+index+")");
            tabs.remove(old);
            old.dispose();
            n=Math.min(index,tabs.size()-1);
        }else if(n==-1){
            n=tabs.size();
            tabs.add(new Tab());
        }
        current=tabs.get(n);
        a.show("resetTab()");
        attach(a,c,r,false);
        reconcile();
    }
    private void reconcile(){
        for(Tab t:tabs)if(t.active)return;
        active=false;
        if(monitor!=null){monitor.stop();monitor=null;}
        refresh();
        stopSelf();
    }
    private final class Tab {
        private volatile Main view;
        private Main readyView;
        private boolean active;
        private boolean destroyed, toolsSession;
        private final byte[] history=new byte[256*1024];
        private long written,cursor;
        private boolean queued,inFlight,ended;
        private int generation, exitCode;
        private int cols,rows,fd=-1;
        private InputStream input;
        private volatile OutputStream output;
        private final ThreadPoolExecutor writer=new ThreadPoolExecutor(1,1,0,TimeUnit.MILLISECONDS,new ArrayBlockingQueue<Runnable>(128));

        synchronized void attach(Main activity,int c,int r,boolean tools){
            if(destroyed || exiting || view==activity)return;
            if(view!=null && !view.isFinishing())view.finish();
            view=activity;
            readyView=null;
            inFlight=false;
            if(!active){
                cols=c;rows=r;
                try{
                    System.loadLibrary("pty");
                    active=true;
                    toolsSession=tools;
                    written=0;
                    ended=false;
                    if(!SessionService.this.active){
                        SessionService.this.active=true;
                        lastStatus=null;
                        startService(new Intent(SessionService.this,SessionService.class));
                        refresh();
                        try{
                            System.loadLibrary("aptcheck");
                            monitor=new AptMonitor(SessionService.this);
                            if(tools)monitor.markStarting();
                            monitor.start();
                        }catch(LinkageError err){android.util.Log.w("Ivory","Monitor no disponible",err);}
                    }
                    final int id=++generation;
                    new Thread(()->readSession(id,tools),"pty-reader").start();
                }catch(Throwable failure){
                    release();
                    activity.fail(failure.toString());
                    return;
                }
            }else{
                size(activity,c,r);
                if(tools && !toolsSession)android.widget.Toast.makeText(SessionService.this,
                    "Sesión recuperada. Para instalar, vuelve a Bash y escribe ubuntu --tools.",android.widget.Toast.LENGTH_LONG).show();
            }
            cursor=0; // deliver() marks truncated scrollback on reconnection.
            if(fd>=0)ready(generation);
        }
        private synchronized void ready(int id){
            if(id!=generation || view==null || !active || readyView==view)return;
            readyView=view;
            view.show("ready()");
            if(lastStatus!=null)view.show(lastStatus);
            schedule();
        }
        synchronized void detach(Main activity){
            if(view==activity){view=null;readyView=null;inFlight=false;}
        }
        synchronized void end(Main activity){
            if(view!=activity || busy())return;
            generation++;
            detach(activity);
            closePty();
            release();
        }
        synchronized void size(Main activity,int c,int r){
            if(view!=activity || (cols==c && rows==r))return;
            cols=c;rows=r;
            if(fd>=0)Main.resize(fd,c,r);
        }
        void interrupt(){write("\003");}
        void send(Main activity,String text){
            if(activity==view)write(text);
        }
        private void write(String text){
            OutputStream stream=output;
            if(stream==null || text.isEmpty())return;
            try{
                writer.execute(()->{
                    if(output!=stream)return;
                    try{stream.write(text.getBytes(java.nio.charset.StandardCharsets.UTF_8));}
                    catch(IOException ignored){}
                });
            }catch(RejectedExecutionException full){
                ui.post(()->android.widget.Toast.makeText(SessionService.this,"Entrada saturada. Revisa la línea antes de continuar.",android.widget.Toast.LENGTH_SHORT).show());
            }
        }
        private synchronized void record(int id,byte[] block,int count){
            if(id!=generation)return;
            int offset=(int)(written%history.length);
            int part=Math.min(count,history.length-offset);
            System.arraycopy(block,0,history,offset,part);
            System.arraycopy(block,part,history,0,count-part);
            written+=count;
            schedule();
        }
        private synchronized void schedule(){
            if(readyView==null || inFlight || queued || destroyed || (cursor==written && !ended))return;
            queued=true;
            ui.post(this::deliver);
        }
        private synchronized void deliver(){
            queued=false;
            if(readyView==null || destroyed || inFlight)return;
            boolean skipped=cursor<written-history.length;
            if(skipped)cursor=written-history.length;
            int len=(int)Math.min(65536,written-cursor);
            if(len==0){
                if(ended){view.show("ended("+exitCode+")");ended=false;}
                return;
            }
            int offset=(int)(cursor%history.length);
            len=Math.min(len,history.length-offset);
            String data=Base64.encodeToString(history,offset,len,Base64.NO_WRAP);
            cursor+=len;
            inFlight=true;
            if(skipped)view.show("term.writeln('\\r\\n[Salida anterior omitida]')");
            view.show("feed('"+data+"',"+(++sequence)+")");
        }
        synchronized void ack(Main activity,int seq){
            if(view!=activity || seq!=sequence || !inFlight)return;
            inFlight=false;
            schedule();
        }
        private void readSession(int id,boolean tools){
            int pid=0;
            String error=null;
            int status=0;
            try{
                InputStream source;
                synchronized(this){
                    if(id!=generation)return;
                    long session=Main.start(cols,rows,tools);
                    if(session<0)throw new IOException("PTY "+session);
                    pid=(int)(session>>32);
                    fd=(int)session;
                    ParcelFileDescriptor p=ParcelFileDescriptor.adoptFd(fd);
                    input=source=new ParcelFileDescriptor.AutoCloseInputStream(p);
                    output=new ParcelFileDescriptor.AutoCloseOutputStream(ParcelFileDescriptor.dup(p.getFileDescriptor()));
                    ui.post(()->ready(id));
                }
                byte[] buf=new byte[8192];
                int n;
                while((n=source.read(buf))>0)record(id,buf,n);
            }catch(Throwable e){
                // A Linux PTY commonly reports EIO when the slave closes.
                if(!(e instanceof IOException) || !(e.getCause() instanceof android.system.ErrnoException)
                    || ((android.system.ErrnoException)e.getCause()).errno!=android.system.OsConstants.EIO)error=e.toString();
            }finally{
                synchronized(this){if(id==generation)closePty();}
                if(pid>0){
                    int code=Main.reap(pid);
                    if(code<0)error="Error al esperar a Bash · errno "+(-code);
                    else if((code==126 || code==127) && !output(id))error="Bash no pudo iniciarse · estado "+code;
                    else status=code;
                }
                final String result=error;
                final int exit=status;
                ui.post(()->finished(id,result,exit));
            }
        }
        private synchronized boolean output(int id){return id==generation && written>0;}
        private synchronized void finished(int id,String error,int exit){
            if(destroyed || id!=generation)return;
            release();
            if(exit!=0 || error!=null)logFailure(error!=null?error:"Sesión finalizada · "+exit);
            if(error!=null && view!=null)view.fail(error);
            else{exitCode=exit;ended=true;schedule();}
        }
        private void closePty(){
            fd=-1;
            try{if(output!=null)output.close();}catch(IOException ignored){}
            try{if(input!=null)input.close();}catch(IOException ignored){}
            output=null;input=null;
            writer.getQueue().clear();
        }
        private void release(){
            active=false;
            reconcile();
        }

        synchronized void dispose(){
            destroyed=true; generation++; active=false;
            view=readyView=null;
            closePty();
            writer.shutdownNow();
        }
    }
    private void logFailure(String msg){
        android.content.SharedPreferences prefs=getSharedPreferences("failures",MODE_PRIVATE);
        String entries=new java.util.Date()+" · "+msg+"\n"+prefs.getString("log","");
        prefs.edit().putString("log",entries.substring(0,Math.min(entries.length(),4096))).apply();
    }
    public void onDestroy(){
        for(Tab t:tabs)t.dispose();
        active=false;
        if(monitor!=null)monitor.stop();
        ui.removeCallbacksAndMessages(null);
        if(noticeMode!=0)stopForeground(STOP_FOREGROUND_REMOVE);
        super.onDestroy();
    }
}
