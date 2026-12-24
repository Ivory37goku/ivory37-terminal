package com.ivry37;
import android.app.*;
import android.content.*;
import android.os.Bundle;
import android.webkit.*;
import java.io.*;
import org.json.JSONObject;

public final class Studio extends LockedScreen {
    private WebView web;
    private File root;
    private TextFile doc;
    private SharedPreferences drafts;
    private String key;
    public void onCreate(Bundle state){
        super.onCreate(state);
        try{
            root=Launcher.current(this);
            doc=TextFile.open(root,new File(getIntent().getStringExtra("file")));
            key=doc.file.getCanonicalPath();
            Extras.link(this,root,doc.file,false);
            drafts=getSharedPreferences("studio",MODE_PRIVATE);
            web=new WebView(this);
            WebSettings s=web.getSettings();
            s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setBlockNetworkLoads(true);s.setJavaScriptEnabled(true);
            web.setWebViewClient(new WebViewClient(){
                public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest r){return true;}
            });
            web.addJavascriptInterface(new Bridge(),"Studio");
            setContentView(web);
            web.loadUrl("file:///android_asset/editor.html");
        }catch(Exception e){android.widget.Toast.makeText(this,e.getMessage(),1).show();finish();}
    }
    private void js(String s){runOnUiThread(()->{if(web!=null)web.evaluateJavascript(s,null);});}
    public final class Bridge {
        @JavascriptInterface public String open(){
            try{return new JSONObject().put("line",getIntent().getIntExtra("line",0)).put("size",drafts.getInt("size",14)).put("dark",drafts.getBoolean("dark",false)).put("text",doc.text).put("name",doc.file.getName())
                .put("run",TextFile.command(doc.file)!=null).put("recover",drafts.contains(key)||drafts.contains("old"+key)).toString();}
            catch(Exception e){return "{}";}
        }
        @JavascriptInterface public void draft(String text){
            if(text.length()<=TextFile.LIMIT && !text.equals(doc.text))drafts.edit().putString(key,text).apply();
        }
        @JavascriptInterface public void recover(){runOnUiThread(()->{
            String source=drafts.contains(key)?key:"old"+key;
            new AlertDialog.Builder(Studio.this).setTitle(source.equals(key)?"¿Abrir borrador?":"¿Recuperar copia anterior?")
                .setMessage("Se sustituye el texto del editor. Guarda para modificar el archivo.")
                .setNegativeButton("Cancelar",null).setPositiveButton("Recuperar",(d,w)->js("restore("+JSONObject.quote(drafts.getString(source,doc.text))+")")).show();
        });}
        @JavascriptInterface public void preferences(boolean dark,int size){
            drafts.edit().putBoolean("dark",dark).putInt("size",Math.min(26,Math.max(10,size))).apply();
        }
        @JavascriptInterface public void history(){
            File[] files=new Revisions(getFilesDir(),key).list();
            String[] titles=new String[files.length];
            for(int i=0;i<files.length;i++)titles[i]=android.text.format.DateUtils.formatDateTime(Studio.this,files[i].lastModified(),17)+" · "+Ui.size(files[i].length());
            runOnUiThread(()->{
                if(isDestroyed() || isFinishing())return;
                AlertDialog.Builder b=new AlertDialog.Builder(Studio.this).setTitle("Versiones anteriores · "+files.length);
                if(files.length==0)b.setMessage("Al guardar un cambio se conserva el contenido anterior.");
                else b.setItems(titles,(d,i)->{
                    try{
                        String value=new String(java.nio.file.Files.readAllBytes(files[i].toPath()),"UTF-8");
                        new AlertDialog.Builder(Studio.this).setTitle("Vista previa · "+titles[i])
                            .setMessage(value.substring(0,Math.min(1500,value.length())))
                            .setPositiveButton("Cargar en editor",(dialog,w)->js("restore("+JSONObject.quote(value)+")"))
                            .setNegativeButton("Cancelar",null).show();
                    }catch(IOException e){js("statusText('Versión no disponible')");}
                });
                b.setNegativeButton("Cerrar",null).show();
            });
        }
        @JavascriptInterface public void save(String text,boolean run){
            try{
                if(!text.equals(doc.text)){
                    String old=doc.text;
                    new Revisions(getFilesDir(),key).add(old);
                    doc.save(root,text);
                    drafts.edit().putString("old"+key,old).remove(key).apply();
                }else drafts.edit().remove(key).apply();
                js("document.getElementById('recover').hidden=false;statusText('Guardado')");
                String cmd=TextFile.command(doc.file);
                if(run && cmd!=null)runOnUiThread(()->startActivity(new Intent(Studio.this,Main.class)
                    .putExtra("command",cmd).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP)));
            }catch(Exception e){js("statusText("+JSONObject.quote(e.getMessage())+")");}
        }
    }
    protected void onPause(){if(web!=null)js("if(window.flush)flush()");super.onPause();}
    public void onBackPressed(){if(web==null)finish();else web.evaluateJavascript("if(window.flush)flush()",v->finish());}
    protected void onDestroy(){if(web!=null){web.destroy();web=null;}super.onDestroy();}
}
