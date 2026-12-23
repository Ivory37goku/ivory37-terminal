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
    private int dp(int value){return Ui.dp(this,value);}
    private Runnable back;
    private EditText editor;
    private TextFile editing;
    private TextView label(String text,int size,int color){
        TextView t=Ui.text(this,text,size,color);
        t.setPadding(0,dp(6),0,dp(6));
        box.addView(t);return t;
    }
    private void button(String text,Runnable action){
        Button b=Ui.button(this,text,()->{if(!busy)action.run();});
        b.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        box.addView(b,Ui.below(this,-2,7));
    }
    public void onCreate(Bundle state){
        super.onCreate(state);
        if(!Launcher.hasStoragePermission(this)){finish();return;}
        root=folder=Launcher.current(this);
        ScrollView scroll=new ScrollView(this);
        scroll.setBackgroundColor(Ui.BG);
        box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16),dp(16),dp(16),dp(22));scroll.addView(box);setContentView(scroll);
        home();
    }
    private void home(){
        box.removeAllViews();
        back=this::finish;editor=null;editing=null;
        label("Archivos y soporte",23,Ui.ACCENT);
        label(root.getPath(),13,Ui.MUTED).setTextIsSelectable(true);
        status=label("",13,Ui.WARN);
        section("Proyecto");
        button("Explorar, editar y ejecutar archivos",()->{folder=root;page=0;list();});
        section("Copias de seguridad");
        label("El ZIP incluye todo el proyecto, también los archivos ocultos. No incluye Ubuntu ni sus paquetes. Guárdalo fuera del proyecto.",13,Ui.MUTED);
        button("Guardar copia ZIP · hasta 256 MiB",()->request(EXPORT));
        button("Restaurar ZIP en una carpeta nueva",()->request(IMPORT));
        section("Soporte");
        button("Último error de instalación",()->log(true));
        button("Registro de Ubuntu",()->log(false));
        button("Buscar actualizaciones en GitHub",this::checkUpdate);
        SharedPreferences prefs=getSharedPreferences("updates",MODE_PRIVATE);
        CheckBox auto=new CheckBox(this);
        auto.setText("Consultar GitHub al abrir la app, una vez al día");
        auto.setTextColor(Ui.TEXT);auto.setPadding(dp(6),dp(12),0,dp(12));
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
                runOnUiThread(()->{
                    if(isDestroyed())return;
                    busy=false;status.setText("No se completó · "+e.getMessage());
                    if(editing!=null)Toast.makeText(this,e.getMessage(),Toast.LENGTH_LONG).show();
                });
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
                String published=latest().split("\n")[0];
                if(Versions.compare(published,installed(a))<=0)return;
                a.runOnUiThread(()->{
                    if(!a.isDestroyed() && !a.isFinishing())Toast.makeText(a,
                        "Disponible la versión "+published+" · Abre Archivos y copias",Toast.LENGTH_LONG).show();
                });
            }catch(Exception ignored){}
        },"version-check").start();
    }
    static String installed(Activity a){
        try{return a.getPackageManager().getPackageInfo(a.getPackageName(),0).versionName;}
        catch(android.content.pm.PackageManager.NameNotFoundException e){return "0";}
    }
    /** Version of the published APK and its download address, one per line. */
    private static String latest()throws Exception{
            HttpURLConnection con=(HttpURLConnection)new URL("https://api.github.com/repos/"+REPO+"/releases/latest").openConnection();
            con.setRequestProperty("User-Agent","Ivory37-Android");
            con.setConnectTimeout(8000);con.setReadTimeout(8000);
            try(BufferedReader br=new BufferedReader(new InputStreamReader(con.getInputStream(),"UTF-8"))){
                StringBuilder data=new StringBuilder();String line;
                while((line=br.readLine())!=null && data.length()<262144)data.append(line);
                org.json.JSONArray assets=new JSONObject(data.toString()).getJSONArray("assets");
                for(int i=0;i<assets.length();i++){
                    JSONObject item=assets.getJSONObject(i);
                    String version=Versions.fromApk(item.getString("name")),url=item.getString("browser_download_url");
                    if(version!=null && url.startsWith("https://github.com/"+REPO+"/releases/download/"))return version+"\n"+url;
                }
                throw new IOException("La última publicación no incluye una APK");
            }finally{con.disconnect();}
    }
    private void checkUpdate(){
        run(Extras::latest,result->{
            String[] found=result.split("\n");
            String version=installed(this);
            boolean newer=Versions.compare(found[0],version)>0;
            AlertDialog.Builder box=new AlertDialog.Builder(this)
                .setTitle(newer?"Hay una versión nueva":"No hay versiones nuevas")
                .setMessage("Instalada · "+version+"\nPublicada en GitHub · "+found[0]+
                    (newer?"\n\nGuarda tu trabajo y espera a que termine APT antes de actualizar.":""))
                .setNegativeButton("Cerrar",null)
                .setNeutralButton("Ver publicación",(d,w)->browse("https://github.com/"+REPO+"/releases/latest"));
            if(newer)box.setPositiveButton("Descargar APK",(d,w)->browse(found[1]));
            box.show();
        });
    }
    private void browse(String url){
        try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}
        catch(ActivityNotFoundException e){status.setText("No se encontró un navegador.");}
    }
    private void section(String title){
        TextView t=label(title,14,Ui.TEXT);
        t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        t.setPadding(0,dp(16),0,0);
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
            editor=null;editing=null;
            boolean top=folder.equals(root);
            back=top?this::home:()->{folder=folder.getParentFile();page=0;list();};
            label(top?"Proyecto":folder.getName(),23,Ui.ACCENT);
            label(path,13,Ui.MUTED);
            status=label(items.isEmpty()?"La carpeta está vacía. Crea tu primer archivo.":"",13,Ui.WARN);
            button("+  Archivo nuevo",this::create);
            button(top?"‹  Archivos y soporte":"‹  Carpeta superior",()->back.run());
            section(items.size()+(items.size()==1?" elemento":" elementos"));
            if(page>0)button("‹  Anteriores",()->{page--;list();});
            for(int i=page*40;i<Math.min(items.size(),page*40+40);i++){
                File file=items.get(i);
                boolean dir=file.isDirectory();
                button(dir?"▸  "+file.getName():file.getName()+"  ·  "+Ui.size(file.length()),()->{
                    if(dir){folder=file;page=0;list();}else actions(file);
                });
            }
            if(items.size()>(page+1)*40)button("Siguientes  ›",()->{page++;list();});
            top();
        });
    }
    private void top(){box.post(()->((ScrollView)box.getParent()).scrollTo(0,0));}
    private void actions(File file){
        ArrayList<String> names=new ArrayList<>();
        ArrayList<Runnable> tasks=new ArrayList<>();
        String command=TextFile.command(file);
        if(command!=null){names.add("Ejecutar en la terminal");tasks.add(()->execute(command));}
        names.add("Editar");tasks.add(()->edit(file));
        names.add("Vista previa");tasks.add(()->preview(file,false));
        names.add("Copiar ruta");tasks.add(()->{
            getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("Ruta",file.getPath()));
            status.setText("Ruta copiada");
        });
        names.add("Borrar");tasks.add(()->delete(file));
        new AlertDialog.Builder(this).setTitle(file.getName())
            .setItems(names.toArray(new String[0]),(d,i)->tasks.get(i).run()).show();
    }
    private void execute(String command){
        startActivity(new Intent(this,Main.class).putExtra("command",command)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP));
    }
    private void create(){
        EditText name=new EditText(this);
        name.setSingleLine(true);name.setHint("script.py");
        new AlertDialog.Builder(this).setTitle("Archivo nuevo").setView(name)
            .setNegativeButton("Cancelar",null).setPositiveButton("Crear",(d,w)->{
                String text=name.getText().toString().trim();
                run(()->TextFile.create(root,folder,text).getPath(),path->edit(new File(path)));
            }).show();
    }
    private void delete(File file){
        new AlertDialog.Builder(this).setTitle("¿Borrar "+file.getName()+"?")
            .setMessage("Se borrará del almacenamiento y no podrás recuperarlo.")
            .setNegativeButton("Cancelar",null).setPositiveButton("Borrar",(d,w)->run(()->{
                TextFile.inside(root,file);
                if(!Files.isRegularFile(file.toPath(),LinkOption.NOFOLLOW_LINKS))throw new IOException("No hay archivo disponible");
                Files.delete(file.toPath());
                return "";
            },done->list())).show();
    }
    private void edit(File file){
        TextFile[] opened=new TextFile[1];
        run(()->{opened[0]=TextFile.open(root,file);return opened[0].text;},text->{
            box.removeAllViews();
            editing=opened[0];
            back=()->{
                if(!changed()){list();return;}
                new AlertDialog.Builder(this).setTitle("Hay cambios sin guardar")
                    .setNegativeButton("Seguir editando",null).setNeutralButton("Descartar",(d,w)->list())
                    .setPositiveButton("Guardar",(d,w)->save(this::list)).show();
            };
            label(file.getName(),20,Ui.ACCENT);
            status=label("",13,Ui.WARN);
            LinearLayout bar=new LinearLayout(this);
            String command=TextFile.command(file);
            bar.addView(Ui.button(this,"Volver",()->{if(!busy)back.run();}),new LinearLayout.LayoutParams(0,-2,1));
            LinearLayout.LayoutParams next=new LinearLayout.LayoutParams(0,-2,1);
            next.leftMargin=dp(7);
            if(command!=null)bar.addView(Ui.button(this,"Ejecutar",()->{
                if(busy)return;
                if(changed())save(()->execute(command));else execute(command);
            }),next);
            bar.addView(Ui.primary(this,"Guardar",()->{if(!busy)save(()->{});}),next);
            box.addView(bar);
            editor=new EditText(this);
            editor.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE|
                android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
            editor.setTypeface(android.graphics.Typeface.MONOSPACE);
            editor.setTextSize(14);editor.setTextColor(Ui.TEXT);
            editor.setGravity(Gravity.TOP|Gravity.START);
            editor.setMinLines(14);
            editor.setPadding(dp(12),dp(12),dp(12),dp(12));
            editor.setBackground(Ui.shape(this,Ui.PANEL,Ui.LINE,12));
            editor.setContentDescription("Contenido de "+file.getName());
            editor.setText(text);
            box.addView(editor,Ui.below(this,-2,10));
            top();
        });
    }
    private boolean changed(){return editing!=null && editor!=null && !editing.text.contentEquals(editor.getText());}
    private void save(Runnable then){
        TextFile file=editing;
        String text=editor.getText().toString();
        run(()->{file.save(root,text);return "Guardado";},msg->{
            status.setText(msg);
            Toast.makeText(this,msg,Toast.LENGTH_SHORT).show();
            then.run();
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
    @Override public void onBackPressed(){if(!busy)back.run();}
    protected void onDestroy(){worker.shutdown();super.onDestroy();}
}
