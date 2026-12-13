package com.ivry37;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.net.*;
import org.json.JSONObject;

public final class Extras extends Activity {
    private static final String REPO="Ivory37goku/ivory37-terminal";
    private static final int EXPORT=41,IMPORT=42;
    private LinearLayout box;
    private TextView status;
    private File root,folder;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private boolean busy;
    private int page;
    static void open(Activity a){a.startActivity(new Intent(a,Extras.class));}
    private int dp(int value){return Math.round(value*getResources().getDisplayMetrics().density);}
    private TextView label(String text,int size,int color){
        TextView t=new TextView(this);
        t.setText(text);t.setTextColor(color);t.setTextSize(size);t.setPadding(0,dp(8),0,dp(8));
        box.addView(t);return t;
    }
    private void button(String text,Runnable action){
        Button b=new Button(this);
        b.setAllCaps(false);b.setText(text);b.setTextColor(0xffcbecff);
        b.setBackgroundColor(0xff192640);b.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        b.setOnClickListener(v->{if(!busy)action.run();});
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(5);
        box.addView(b,lp);
    }
    public void onCreate(Bundle state){
        super.onCreate(state);
        if(!Launcher.hasStoragePermission(this)){finish();return;}
        root=folder=Launcher.current(this);
        ScrollView scroll=new ScrollView(this);
        scroll.setBackgroundColor(0xff080d18);
        box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16),dp(16),dp(16),dp(22));scroll.addView(box);setContentView(scroll);
        home();
    }
    private void home(){
        box.removeAllViews();
        label("Archivos y soporte",23,0xff65f5d6);
        label("Proyecto configurado · "+root,13,0xffc7d4ee).setTextIsSelectable(true);
        status=label("Las copias incluyen el proyecto completo, también archivos ocultos. Guarda el ZIP fuera del proyecto. No incluye Ubuntu ni paquetes.",13,0xffb3c2de);
        button("Explorar el proyecto",()->{folder=root;page=0;list();});
        button("Guardar copia ZIP · hasta 256 MiB",()->request(EXPORT));
        button("Restaurar ZIP en una carpeta nueva",()->request(IMPORT));
        button("Último error de instalación",()->log(true));
        button("Registro de Ubuntu",()->log(false));
        button("Buscar actualizaciones en GitHub",this::checkUpdate);
        SharedPreferences prefs=getSharedPreferences("updates",MODE_PRIVATE);
        CheckBox auto=new CheckBox(this);
        auto.setText("Consultar GitHub al abrir la app, una vez al día");
        auto.setTextColor(0xffcbecff);
        auto.setChecked(prefs.getBoolean("enabled",false));
        auto.setOnCheckedChangeListener((v,checked)->prefs.edit().putBoolean("enabled",checked).apply());
        box.addView(auto);
        button("Volver",this::finish);
    }
    private void run(Callable<String> task,java.util.function.Consumer<String> done){
        busy=true;status.setText("Procesando…");
        worker.execute(()->{
            try{
                String msg=task.call();
                runOnUiThread(()->{if(!isDestroyed()){busy=false;status.setText("");done.accept(msg);}});
            }catch(Exception e){
                runOnUiThread(()->{if(!isDestroyed()){busy=false;status.setText("No se completó · "+e.getMessage());}});
            }
        });
    }
    static void automatic(Activity a){
        SharedPreferences prefs=a.getSharedPreferences("updates",MODE_PRIVATE);
        long now=System.currentTimeMillis();
        if(!prefs.getBoolean("enabled",false) || now-prefs.getLong("last",0)<86400000L)return;
        prefs.edit().putLong("last",now).apply();
        new Thread(()->{
            try{
                String tag=latest();
                String version=a.getPackageManager().getPackageInfo(a.getPackageName(),0).versionName;
                if(!tag.matches("v[0-9]+[.][0-9]+") || tag.equals("v"+version))return;
                String[] other=tag.substring(1).split("[.]"),local=version.split("[.]");
                int major=Integer.compare(Integer.parseInt(other[0]),Integer.parseInt(local[0]));
                if(major<0 || (major==0 && Integer.parseInt(other[1])<=Integer.parseInt(local[1])))return;
                a.runOnUiThread(()->{
                    if(!a.isDestroyed() && !a.isFinishing())Toast.makeText(a,
                        "Disponible "+tag+" · Abre Archivos, copias y soporte",Toast.LENGTH_LONG).show();
                });
            }catch(Exception ignored){}
        },"version-check").start();
    }
    private static String latest()throws Exception{
            HttpURLConnection con=(HttpURLConnection)new URL("https://api.github.com/repos/"+REPO+"/releases/latest").openConnection();
            con.setRequestProperty("User-Agent","Ivory37-Android");
            con.setConnectTimeout(8000);con.setReadTimeout(8000);
            try(BufferedReader br=new BufferedReader(new InputStreamReader(con.getInputStream(),"UTF-8"))){
                StringBuilder data=new StringBuilder();String line;
                while((line=br.readLine())!=null && data.length()<262144)data.append(line);
                return new JSONObject(data.toString()).getString("tag_name");
            }finally{con.disconnect();}
    }
    private void checkUpdate(){
        run(Extras::latest,tag->{
            String version="1.21";
            try{version=getPackageManager().getPackageInfo(getPackageName(),0).versionName;}catch(Exception ignored){}
            new AlertDialog.Builder(this).setTitle("Versiones")
                .setMessage("Instalada · v"+version+"\nPublicada en GitHub · "+tag+"\n\nEspera a que termine APT antes de actualizar.")
                .setPositiveButton("Ver publicación",(d,w)->{
                    try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/"+REPO+"/releases/latest")));}
                    catch(ActivityNotFoundException e){status.setText("No se encontró un navegador.");}
                }).setNegativeButton("Cerrar",null).show();
        });
    }
    private void request(int code){
        Intent i=new Intent(code==EXPORT?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE).setType("application/zip");
        if(code==EXPORT)i.putExtra(Intent.EXTRA_TITLE,"Proyecto-"+System.currentTimeMillis()+".zip");
        try{startActivityForResult(i,code);}catch(ActivityNotFoundException e){status.setText("Selector de documentos no disponible");}
    }
    protected void onActivityResult(int code,int result,Intent data){
        super.onActivityResult(code,result,data);
        if(result!=RESULT_OK || data==null || data.getData()==null || (code!=EXPORT && code!=IMPORT))return;
        Uri uri=data.getData();
        if(!"content".equals(uri.getScheme()))return;
        run(()->{
            if(code==EXPORT){
                File tmp=File.createTempFile("project-", ".zip",getCacheDir());
                try{
                    try(OutputStream out=new FileOutputStream(tmp)){new ProjectZip().pack(root,out);}
                    try(OutputStream out=getContentResolver().openOutputStream(uri,"wt")){
                        if(out==null)throw new IOException("No se puede guardar");
                        Files.copy(tmp.toPath(),out);
                    }
                }finally{tmp.delete();}
                return "Copia guardada";
            }
            try(InputStream in=getContentResolver().openInputStream(uri)){
                if(in==null)throw new IOException("No se puede leer");
                return "Restaurado en "+new ProjectZip().restore(root,in);
            }
        },msg->status.setText(msg));
    }
    private void list(){
        ArrayList<File> items=new ArrayList<>();
        run(()->{
            if(!folder.getCanonicalFile().toPath().startsWith(root.getCanonicalFile().toPath()))throw new IOException("Fuera del proyecto");
            File[] files=folder.listFiles();
            if(files==null)throw new IOException("Carpeta no disponible");
            for(File f:files)if(!Files.isSymbolicLink(f.toPath()) && (f.isDirectory() || f.isFile()))items.add(f);
            items.sort(Comparator.comparing((File f)->!f.isDirectory()).thenComparing(File::getName,String.CASE_INSENSITIVE_ORDER));
            return folder.getPath();
        },path->{
            box.removeAllViews();
            label("Proyecto · "+items.size()+" elementos",19,0xff65f5d6);
            status=label(path,13,0xffc7d4ee);
            button("‹ Archivos y soporte",this::home);
            if(!folder.equals(root))button("↑ Carpeta superior",()->{folder=folder.getParentFile();page=0;list();});
            if(page>0)button("Anterior",()->{page--;list();});
            for(int i=page*40;i<Math.min(items.size(),page*40+40);i++){
                File file=items.get(i);
                boolean dir=file.isDirectory();
                button((dir?"▸  ":"    ")+file.getName(),()->{
                    if(dir){folder=file;page=0;list();}else preview(file,false);
                });
            }
            if(items.size()>(page+1)*40)button("Siguiente",()->{page++;list();});
            box.post(()->((ScrollView)box.getParent()).scrollTo(0,0));
        });
    }
    private void log(boolean error){
        preview(new File(getFilesDir(),"home/ivory-ubuntu"+(error?"-error":"")+".log"),true);
    }
    private void preview(File f,boolean log){
        run(()->{
            if(!Files.isRegularFile(f.toPath(),LinkOption.NOFOLLOW_LINKS))throw new IOException("No hay archivo disponible");
            if(!log && !f.getCanonicalFile().toPath().startsWith(root.getCanonicalFile().toPath()))throw new IOException("Fuera del proyecto");
            try(RandomAccessFile r=new RandomAccessFile(f,"r")){
                int n=(int)Math.min(r.length(),16384);
                if(log)r.seek(r.length()-n);
                byte[] b=new byte[n];r.readFully(b);
                String s=new String(b,"UTF-8");
                if(s.indexOf(0)>=0)throw new IOException("Vista previa solo para texto");
                return (r.length()>n?"Vista parcial · 16 KiB\n":"")+s;
            }
        },text->{
            AlertDialog.Builder a=new AlertDialog.Builder(this).setTitle(f.getName()).setMessage(text).setNegativeButton("Cerrar",null);
            if(log)a.setPositiveButton("Revisar y compartir",(d,w)->{
                EditText edit=new EditText(this);edit.setText(text);edit.setMaxLines(10);
                new AlertDialog.Builder(this).setTitle("Borra datos privados antes de enviar").setView(edit)
                  .setNegativeButton("Cancelar",null).setPositiveButton("Compartir",(d2,w2)->startActivity(Intent.createChooser(
                    new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,edit.getText().toString()),"Compartir registro"))).show();
            });
            a.show();
        });
    }
    @Override public void onBackPressed(){if(!busy)super.onBackPressed();}
    protected void onDestroy(){worker.shutdown();super.onDestroy();}
}
