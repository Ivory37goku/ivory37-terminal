package com.ivry37;

import android.app.*;
import android.content.*;
import android.graphics.BitmapFactory;
import android.os.*;
import java.util.HashSet;

public final class SessionService extends Service {
    static final String CHANNEL="terminal_active";
    private static final int NOTICE=37;
    private final HashSet<String> sessions=new HashSet<>();
    private final IBinder binder=new Binder();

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

    private void refresh(){
        if(sessions.isEmpty()){
            stopForeground(STOP_FOREGROUND_REMOVE);
            return;
        }
        Intent open=Intent.makeMainActivity(new ComponentName(this,Launcher.class))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        PendingIntent back=PendingIntent.getActivity(this,NOTICE,open,
            PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        String title=sessions.contains("full")?"Terminal completa activa":"Consola básica activa";
        Notification.Builder b=new Notification.Builder(this,CHANNEL)
            .setSmallIcon(R.drawable.ic_session)
            .setLargeIcon(BitmapFactory.decodeResource(getResources(),R.drawable.logo))
            .setColor(0xff00bda6).setContentTitle(title)
            .setContentText("Toca para volver a tu sesión")
            .setContentIntent(back).setCategory(Notification.CATEGORY_SERVICE)
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setOngoing(true).setOnlyAlertOnce(true).setShowWhen(false);
        if(Build.VERSION.SDK_INT>=31)b.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE);
        startForeground(NOTICE,b.build());
    }
    public void onCreate(){super.onCreate();channel(this);}
    public IBinder onBind(Intent intent){
        sessions.add(intent.getAction());
        refresh();
        return binder;
    }
    public boolean onUnbind(Intent intent){
        sessions.remove(intent.getAction());
        refresh();
        return true;
    }
    public void onRebind(Intent intent){
        sessions.add(intent.getAction());
        refresh();
    }
    public void onDestroy(){
        stopForeground(STOP_FOREGROUND_REMOVE);
        super.onDestroy();
    }
}
