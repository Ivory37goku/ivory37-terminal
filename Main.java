package com.ivry37;
import android.app.Activity;
import android.os.*;
import android.webkit.*;
import android.system.Os;
import android.util.Base64;
import java.io.*;
import java.util.zip.*;
import java.nio.file.Files;
import java.util.concurrent.atomic.AtomicBoolean;

public class Main extends Activity {

    static native int lockOwner(int index);
    private AptMonitor monitor;
    void aptState(String title,String detail,boolean done){
        aptState(title,detail,done,"neutral");
    }
    void aptState(String title,String detail,boolean done,String result){
        runOnUiThread(()->{
            if(stopped||isFinishing())return;
            show("aptStatus("+org.json.JSONObject.quote(title)+","+org.json.JSONObject.quote(detail)+","+done+","+org.json.JSONObject.quote(result)+")");
            if(done){
                android.app.NotificationManager nm=getSystemService(android.app.NotificationManager.class);
                if(!nm.areNotificationsEnabled())return;
                android.content.Intent open=android.content.Intent.makeMainActivity(new android.content.ComponentName(this,Launcher.class))
                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK|android.content.Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
                android.app.PendingIntent intent=android.app.PendingIntent.getActivity(this,38,open,android.app.PendingIntent.FLAG_IMMUTABLE|android.app.PendingIntent.FLAG_UPDATE_CURRENT);
                try{
                    nm.notify(38,new android.app.Notification.Builder(this,SessionService.CHANNEL)
                        .setSmallIcon(R.drawable.ic_session).setContentTitle(title).setContentText(detail)
                        .setContentIntent(intent).setAutoCancel(true).setTimeoutAfter(300000).build());
                }catch(SecurityException ignored){}
            }else getSystemService(android.app.NotificationManager.class).cancel(38);
        });
    }
    @Override public void onBackPressed(){
        if(monitor!=null && monitor.busy()){
            new android.app.AlertDialog.Builder(this).setTitle("APT sigue ocupado")
                .setMessage("Cerrar la terminal puede interrumpir la instalación. Puedes dejarla en segundo plano.")
                .setPositiveButton("Segundo plano",(d,w)->moveTaskToBack(true))
                .setNegativeButton("Continuar aquí",null).show();
        }else super.onBackPressed();
    }
    static native long start(int cols,int rows,boolean tools);
    static native void resize(int fd,int cols,int rows);
    static native int reap(int pid);
    private final SessionService.Link notice=new SessionService.Link();
    WebView web;
    volatile int fd=-1;
    volatile OutputStream output;
    volatile InputStream input;
    volatile boolean stopped;
    AtomicBoolean begun=new AtomicBoolean();

    public void onCreate(Bundle state){
        super.onCreate(state);
        setResult(RESULT_OK);
        if(!Launcher.ready(this)){finish();return;}
        try {
            System.loadLibrary("pty");
            initTerminal();
            try{
                System.loadLibrary("aptcheck");
                monitor=new AptMonitor(this);
                monitor.start();
            }catch(LinkageError e){android.util.Log.w("Ivory","Monitor no disponible",e);}
        } catch(Throwable e){ fail(e.toString()); }
    }
    void fail(String error){
        runOnUiThread(()->{
            if(stopped || isFinishing())return;
            setResult(RESULT_FIRST_USER,new android.content.Intent().putExtra("error",error));
            finish();
        });
    }
    protected void onResume(){
        super.onResume();
        if(isFinishing() || !Launcher.ready(this)){finish();return;}
        new Thread(()->Bootstrap.network(this)).start();
    }
    void initTerminal(){
        getWindow().setStatusBarColor(0xff090d18);
        web=new WebView(this);
        web.setBackgroundColor(0xff090d18);
        setContentView(web);
        WebSettings settings=web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setBlockNetworkLoads(true);
        web.setWebViewClient(new WebViewClient(){
            @Override public boolean onRenderProcessGone(WebView view,RenderProcessGoneDetail detail){
                fail("Android cerró la vista de terminal.");
                return true;
            }
            public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest r){return true;}
        });
        web.addJavascriptInterface(new Bridge(),"Shell");
        web.postDelayed(()->{
            if(!begun.get())fail("WebView no pudo iniciar xterm.js. Comprueba Android System WebView.");
        },12000);
        web.loadUrl("file:///android_asset/index.html");
    }
    void show(String js){
        web.post(()->{if(!stopped)web.evaluateJavascript(js,null);});
    }
    public final class Bridge {
        @JavascriptInterface public void keyboard(){
            runOnUiThread(()->{
                web.requestFocus();
                android.view.inputmethod.InputMethodManager ime=getSystemService(android.view.inputmethod.InputMethodManager.class);
                ime.showSoftInput(web,0);
            });
        }
        @JavascriptInterface public void copy(String text){
            runOnUiThread(()->{
                if(stopped)return;
                getSystemService(android.content.ClipboardManager.class).setPrimaryClip(
                    android.content.ClipData.newPlainText("Terminal",text.substring(0,Math.min(50000,text.length()))));
                android.widget.Toast.makeText(Main.this,"Texto copiado",android.widget.Toast.LENGTH_SHORT).show();
            });
        }
        @JavascriptInterface public void paste(){
            runOnUiThread(()->{
                if(stopped || isFinishing())return;
                android.content.ClipData clip=getSystemService(android.content.ClipboardManager.class).getPrimaryClip();
                CharSequence raw=clip==null||clip.getItemCount()==0?null:clip.getItemAt(0).getText();
                if(raw==null || raw.length()==0 || raw.length()>16384){
                    android.widget.Toast.makeText(Main.this,"Usa texto de hasta 16 384 caracteres",android.widget.Toast.LENGTH_SHORT).show();
                    return;
                }
                String text=raw.toString();
                new android.app.AlertDialog.Builder(Main.this).setTitle("Pegar en la terminal")
                    .setMessage("Los saltos de línea pueden ejecutar comandos.\n\n"+text)
                    .setNegativeButton("Cancelar",null)
                    .setPositiveButton("Pegar",(dialog,which)->show("insertText("+org.json.JSONObject.quote(text)+")")).show();
            });
        }
        @JavascriptInterface public void begin(int c,int r){Main.this.begin(c,r);}
        @JavascriptInterface public void size(int c,int r){Main.this.size(c,r);}
        @JavascriptInterface public void send(String data){Main.this.send(data);}
    }
    void begin(int c,int r){
        if(!begun.compareAndSet(false,true))return;
        new Thread(()->{
            int pid=0;
            try{

                synchronized(this){
                    if(stopped)return;
                    long session=start(c,r,getIntent().getBooleanExtra("tools",false));
                    if(session<0)throw new IOException("PTY "+session);
                    pid=(int)(session>>32);
                    fd=(int)session;
                    ParcelFileDescriptor p=ParcelFileDescriptor.adoptFd(fd);
                    input=new ParcelFileDescriptor.AutoCloseInputStream(p);
                    output=new ParcelFileDescriptor.AutoCloseOutputStream(ParcelFileDescriptor.dup(p.getFileDescriptor()));
                }
                notice.open(this,"full");
                show("ready()");
                byte[] b=new byte[8192];
                int n;
                while((n=input.read(b))>0)
                    show("feed('"+Base64.encodeToString(b,0,n,Base64.NO_WRAP)+"')");
            } catch(Throwable e){
                if(pid==0 || !(e instanceof IOException))fail(e.toString());
            } finally{
                notice.close(this);
                shutdown();
                if(pid>0){
                    int status=reap(pid);
                    if(status!=0)fail("Bash terminó con estado "+status);
                }
                show("ended()");
            }
        }).start();
    }
    synchronized void size(int c,int r){if(fd>=0)resize(fd,c,r);}
    void send(String data){
        OutputStream out=output;
        if(out!=null)try{out.write(data.getBytes(java.nio.charset.StandardCharsets.UTF_8));}catch(IOException ignored){}
    }
    synchronized void shutdown(){
        fd=-1;
        try{if(output!=null)output.close();}catch(IOException ignored){}
        try{if(input!=null)input.close();}catch(IOException ignored){}
        output=null;
    }
    public void onDestroy(){stopped=true;if(monitor!=null)monitor.stop();notice.close(this);shutdown();if(web!=null){android.view.ViewGroup parent=(android.view.ViewGroup)web.getParent();if(parent!=null)parent.removeView(web);web.destroy();}super.onDestroy();}
}
