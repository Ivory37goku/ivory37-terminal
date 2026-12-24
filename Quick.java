package com.ivry37;
import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.widget.*;
import java.io.File;
public final class Quick extends AppWidgetProvider {
    static void choose(Activity a,File file){
        a.getSharedPreferences("quick",0).edit().putString("file",file.getPath()).apply();
        AppWidgetManager manager=a.getSystemService(AppWidgetManager.class);
        ComponentName component=new ComponentName(a,Quick.class);
        new Quick().onUpdate(a,manager,manager.getAppWidgetIds(component));
        if(manager.isRequestPinAppWidgetSupported())manager.requestPinAppWidget(component,null,null);
        else Toast.makeText(a,"Añade el widget Ivory37 desde la pantalla de inicio",1).show();
    }
    public void onUpdate(Context c,AppWidgetManager manager,int[] ids){
        String path=c.getSharedPreferences("quick",0).getString("file","");
        File file=new File(path);
        String cmd=TextFile.command(file);
        Intent open=cmd==null?new Intent(c,Launcher.class):new Intent(c,Main.class).putExtra("command",cmd);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
        RemoteViews view=new RemoteViews(c.getPackageName(),R.layout.quick);
        view.setTextViewText(R.id.quick,"▶ "+(cmd==null?"Ivory37":file.getName()));
        view.setOnClickPendingIntent(R.id.quick,PendingIntent.getActivity(c,77,open,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));
        manager.updateAppWidget(ids,view);
    }
}
