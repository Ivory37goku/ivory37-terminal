package com.ivry37;
import android.app.Activity;
import android.os.*;
import android.webkit.*;
import java.io.*;
import java.util.concurrent.atomic.AtomicBoolean;

public class Main extends Activity {

    static native int lockOwner(int index);
    private volatile SessionService session;
    private boolean bound;
    private int cols,rows;
    private boolean tools, asking;
    private String command;
    private final android.content.ServiceConnection connection=new android.content.ServiceConnection(){
        public void onServiceConnected(android.content.ComponentName name,IBinder binder){
            if(stopped || isFinishing())return;
            session=((SessionService.Local)binder).owner();
            attach();
        }
        public void onServiceDisconnected(android.content.ComponentName name){
            session=null;
            fail("Android cerró la sesión.");
        }
    };
    private void attach(){
        if(session!=null && begun.get() && !stopped && !isFinishing())
            session.attach(this,cols,rows,tools);
    }
    @Override protected void onNewIntent(android.content.Intent intent){
        super.onNewIntent(intent);
        if(intent.hasExtra("command")){command=intent.getStringExtra("command");offer();}
    }
    // The person starts it when the prompt is visible: Ubuntu may still be opening.
    private void offer(){
        if(command==null || !begun.get())return;
        show("offer("+org.json.JSONObject.quote(command)+")");
        command=null;
    }
    @Override public void onBackPressed(){
        // A second press leaves even if the page never answers.
        if(web==null || !begun.get() || asking){asking=false;leave();return;}
        asking=true;
        web.evaluateJavascript("goBack()",closed->{
            if(!asking)return;
            asking=false;
            if(!stopped && !isFinishing() && !"true".equals(closed))leave();
        });
    }
    private void leave(){
        if(session==null || !session.active){finish();return;}
        boolean busy=session.busy();
        android.app.AlertDialog.Builder menu=new android.app.AlertDialog.Builder(this)
            .setTitle(busy?"Instalación en curso":"Sesión activa")
            .setMessage(busy?"La sesión seguirá trabajando en segundo plano.":"Puedes volver a la sesión desde la notificación. Cerrar detiene sus procesos.")
            .setPositiveButton("Segundo plano",(d,w)->moveTaskToBack(true))
            .setNegativeButton("Continuar aquí",null);
        if(!busy)menu.setNeutralButton("Cerrar sesión",(d,w)->{
            if(session!=null && !session.busy()){session.end(this);finish();}
        });
        menu.show();
    }
    static native long start(int cols,int rows,boolean tools);
    static native void resize(int fd,int cols,int rows);
    static native int reap(int pid);
    WebView web;
    volatile boolean stopped;
    AtomicBoolean begun=new AtomicBoolean();

    public void onCreate(Bundle state){
        super.onCreate(state);
        setResult(RESULT_OK);
        // A recreated screen must not repeat an installation or a script.
        tools=state==null && getIntent().getBooleanExtra("tools",false);
        command=state==null?getIntent().getStringExtra("command"):null;
        if(!Launcher.ready(this)){finish();return;}
        try {
            bound=bindService(new android.content.Intent(this,SessionService.class).setAction("view"),connection,BIND_AUTO_CREATE);
            if(!bound)throw new IOException("No se pudo conectar al servicio de terminal.");
            initTerminal();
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
        if(isFinishing() || !Launcher.hasStoragePermission(this)){finish();return;}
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
        if(stopped)return;
        runOnUiThread(()->{if(!stopped && !isFinishing() && web!=null)web.evaluateJavascript(js,null);});
    }
    public final class Bridge {
        @JavascriptInterface public void keyboard(){
            runOnUiThread(()->{
                if(stopped || isFinishing())return;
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
                // One plain line only fills the prompt. Anything else needs a review.
                if(text.codePoints().noneMatch(c->Character.isISOControl(c) || Character.getType(c)==Character.FORMAT
                        || Character.getType(c)==Character.LINE_SEPARATOR || Character.getType(c)==Character.PARAGRAPH_SEPARATOR)){
                    show("insertText("+org.json.JSONObject.quote(text)+")");
                    return;
                }
                new android.app.AlertDialog.Builder(Main.this).setTitle("Pegar en la terminal")
                    .setMessage("Los saltos de línea pueden ejecutar comandos.\n\n"+text)
                    .setNegativeButton("Cancelar",null)
                    .setPositiveButton("Pegar",(dialog,which)->show("insertText("+org.json.JSONObject.quote(text)+")")).show();
            });
        }
        @JavascriptInterface public void extras(){runOnUiThread(()->{if(!stopped)Extras.open(Main.this);});}
        @JavascriptInterface public void begin(int c,int r){runOnUiThread(()->{
            if(!begun.compareAndSet(false,true))return;
            cols=c;rows=r;attach();offer();
        });}
        @JavascriptInterface public void restart(){runOnUiThread(()->{
            if(!stopped && !isFinishing() && (session==null || !session.active))recreate();
        });}
        @JavascriptInterface public void tick(){runOnUiThread(()->{
            if(!stopped)web.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP);
        });}
        @JavascriptInterface public void awake(boolean on){runOnUiThread(()->{
            int flag=android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON;
            if(on)getWindow().addFlags(flag);else getWindow().clearFlags(flag);
        });}
        @JavascriptInterface public void bars(String color,boolean light){runOnUiThread(()->{
            if(stopped)return;
            int value;
            try{value=android.graphics.Color.parseColor(color);}catch(IllegalArgumentException e){return;}
            getWindow().setStatusBarColor(value);
            getWindow().setNavigationBarColor(value);
            web.setBackgroundColor(value);
            getWindow().getDecorView().setSystemUiVisibility(light?
                android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR:0);
        });}
        @JavascriptInterface public void open(String url){runOnUiThread(()->{
            if(stopped || isFinishing())return;
            android.net.Uri uri=android.net.Uri.parse(url);
            String scheme=uri.getScheme();
            if(!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme))return;
            new android.app.AlertDialog.Builder(Main.this).setTitle("Abrir en el navegador").setMessage(url)
                .setNegativeButton("Cancelar",null).setPositiveButton("Abrir",(d,w)->{
                    try{startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,uri));}
                    catch(android.content.ActivityNotFoundException e){
                        android.widget.Toast.makeText(Main.this,"No se encontró un navegador",android.widget.Toast.LENGTH_SHORT).show();
                    }
                }).show();
        });}
        @JavascriptInterface public void size(int c,int r){runOnUiThread(()->{
            cols=c;rows=r;
            if(session!=null)session.size(Main.this,c,r);
        });}
        @JavascriptInterface public void ack(int seq){runOnUiThread(()->{
            if(session!=null)session.ack(Main.this,seq);
        });}
        @JavascriptInterface public void send(String data){
            SessionService owner=session;
            if(owner!=null && !stopped)owner.send(Main.this,data);
        }
    }
    public void onDestroy(){
        stopped=true;
        if(session!=null)session.detach(this);
        session=null;
        if(bound)unbindService(connection);
        if(web!=null){
            android.view.ViewGroup parent=(android.view.ViewGroup)web.getParent();
            if(parent!=null)parent.removeView(web);
            web.destroy();
        }
        super.onDestroy();
    }
}
