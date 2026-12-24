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

public final class Extras extends LockedScreen {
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
        section("Herramientas");
        button("Modo fácil · scripts y diagnóstico",()->startActivity(new Intent(this,Easy.class)));
        button("Asistente IA",()->AssistantPanel.show(this));
        button("Tarea Python programada",this::jobs);
        if(android.os.Build.VERSION.SDK_INT>=28)button("Bloqueo biométrico",()->{
            if(!gate().exists())authenticate(true);
            else new AlertDialog.Builder(this).setTitle("¿Desactivar bloqueo?").setPositiveButton("Desactivar",(d,w)->gate().delete()).setNegativeButton("Mantener",null).show();
        });
        section("Proyecto");
        button("Recientes",()->links(false));
        button("Favoritos",()->links(true));
        button("Buscar archivos y contenido",this::searchProject);
        button("Papelera",this::trash);
        button("Explorar, editar y ejecutar archivos",()->{folder=root;page=0;list();});
        button("Clonar de GitHub o GitLab",this::cloneProject);
        section("Copias de seguridad");
        label("Elige Drive en el selector de Android para guardar o abrir una copia en la nube.",13,Ui.MUTED);
        label("El ZIP incluye los archivos ocultos y la papelera. La copia privada se pierde al desinstalar. No incluye Ubuntu ni sus paquetes. Guárdalo fuera del proyecto.",13,Ui.MUTED);
        button("Guardar copia ZIP · hasta 256 MiB",()->request(EXPORT));
        button("Restaurar ZIP en una carpeta nueva",()->request(IMPORT));
        autoBackup();
        section("Soporte");
        button("Comprobar firma de APK descargada",()->request(43));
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
    private String verifyUpdate(Uri uri)throws Exception{
        File apk=File.createTempFile("update-",".apk",getCacheDir());
        try{
            try(InputStream in=getContentResolver().openInputStream(uri);OutputStream out=new FileOutputStream(apk)){
                if(in==null)throw new IOException("No se pudo leer la APK");
                byte[] buffer=new byte[65536];
                int n,total=0;
                while((n=in.read(buffer))>0){
                    if((total+=n)>314572800)throw new IOException("APK de más de 300 MiB");
                    out.write(buffer,0,n);
                }
            }
            android.content.pm.PackageManager pm=getPackageManager();
            android.content.pm.PackageInfo candidate=pm.getPackageArchiveInfo(apk.getPath(),android.content.pm.PackageManager.GET_SIGNATURES);
            android.content.pm.PackageInfo installed=pm.getPackageInfo(getPackageName(),android.content.pm.PackageManager.GET_SIGNATURES);
            if(candidate==null || !getPackageName().equals(candidate.packageName))return "No es una APK válida de Ivory37";
            if(candidate.signatures==null || candidate.signatures.length==0 || !Arrays.equals(installed.signatures,candidate.signatures))
                return "Firma distinta o desconocida. Conserva tu instalación.";
            return "Firma coincidente · "+candidate.versionName+(candidate.versionCode>installed.versionCode?
                " · Versión más reciente. Abre el mismo archivo en Android para instalar.":" · No es más reciente.");
        }finally{apk.delete();}
    }
    private void autoBackup(){
        SharedPreferences options=getSharedPreferences("project-backups",MODE_PRIVATE);
        CheckBox enable=new CheckBox(this);
        enable.setText("Copia privada diaria al abrir Archivos · hasta 256 MiB");
        enable.setTextColor(Ui.TEXT);
        String id=root.getAbsolutePath();
        enable.setChecked(options.getBoolean(id,false));
        box.addView(enable);
        File backup=new File(getFilesDir(),"project-"+java.util.UUID.nameUUIDFromBytes(id.getBytes(java.nio.charset.StandardCharsets.UTF_8))+".zip");
        Runnable create=()->run(()->{
            File tmp=File.createTempFile("backup-",".tmp",getFilesDir());
            try{
                try(OutputStream out=new FileOutputStream(tmp)){new ProjectZip().pack(root,out);}
                Files.move(tmp.toPath(),backup.toPath(),StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);
                return "Copia diaria guardada";
            }finally{tmp.delete();}
        },s->status.setText(s));
        enable.setOnCheckedChangeListener((v,on)->{
            options.edit().putBoolean(id,on).apply();
            if(on && !busy)create.run();
        });
        if(enable.isChecked() && (!backup.exists() || System.currentTimeMillis()-backup.lastModified()>86400000L))create.run();
        button("Restaurar copia privada en carpeta nueva",()->run(()->{
            if(!backup.exists())throw new IOException("No hay copia privada");
            try(InputStream in=new FileInputStream(backup)){return "Restaurado en "+new ProjectZip().restore(root,in);}
        },s->status.setText(s)));
    }
    private void request(int code){
        Intent i=new Intent(code==EXPORT?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE).setType(code==43?"application/vnd.android.package-archive":"application/zip");
        if(code==EXPORT)i.putExtra(Intent.EXTRA_TITLE,"Proyecto-"+System.currentTimeMillis()+".zip");
        try{startActivityForResult(i,code);}catch(ActivityNotFoundException e){status.setText("Selector de documentos no disponible");}
    }
    protected void onActivityResult(int code,int result,Intent data){
        super.onActivityResult(code,result,data);
        if(result!=RESULT_OK || data==null || data.getData()==null || (code!=EXPORT && code!=IMPORT && code!=43))return;
        Uri uri=data.getData();
        if(!"content".equals(uri.getScheme()))return;
        run(()->{
            if(code==43)return verifyUpdate(uri);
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
    private SharedPreferences shortcuts(){return getSharedPreferences("project-links",MODE_PRIVATE);}
    private String linkKey(boolean favorites){return (favorites?"fav:":"recent:")+root.getPath();}
    private void links(boolean favorites){
        String key=linkKey(favorites);
        ArrayList<File> files=new ArrayList<>();
        try{
            org.json.JSONArray paths=new org.json.JSONArray(shortcuts().getString(key,"[]"));
            for(int i=0;i<paths.length();i++){
                File file=new File(paths.getString(i));
                try{TextFile.inside(root,file);if(file.isFile())files.add(file);}catch(IOException ignored){}
            }
        }catch(Exception ignored){}
        String[] names=new String[files.size()];
        for(int i=0;i<names.length;i++)names[i]=root.toPath().relativize(files.get(i).toPath()).toString();
        AlertDialog.Builder b=new AlertDialog.Builder(this).setTitle(favorites?"Favoritos":"Archivos recientes");
        if(files.isEmpty())b.setMessage(favorites?"Añade archivos desde el explorador.":"Abre un archivo en CodeMirror.");
        else b.setItems(names,(d,i)->studio(files.get(i)));
        b.setNegativeButton("Cerrar",null);
        if(!favorites)b.setNeutralButton("Vaciar lista",(d,w)->shortcuts().edit().remove(key).apply());
        b.show();
    }
    static boolean link(Activity a,File root,File file,boolean favorite){
        SharedPreferences store=a.getSharedPreferences("project-links",MODE_PRIVATE);
        String key=(favorite?"fav:":"recent:")+root.getPath();
        try{
            org.json.JSONArray previous=new org.json.JSONArray(store.getString(key,"[]"));
            ArrayList<String> items=new ArrayList<>();
            for(int i=0;i<previous.length();i++)items.add(previous.getString(i));
            boolean present=items.remove(file.getPath());
            boolean add=!favorite || !present;
            if(add)items.add(0,file.getPath());
            if(!favorite && items.size()>25)items.remove(items.size()-1);
            store.edit().putString(key,new org.json.JSONArray(items).toString()).apply();
            return add;
        }catch(Exception e){return false;}
    }
    private void templates(){
        String[] names={"Python · programa","Python · argumentos","Python · pruebas","Python · JSON","HTML · página móvil","Bash · script","Markdown · documentación","JavaScript · módulo"};
        String[] files={"main.py","cli.py","test_demo.py","datos.py","index.html","script.sh","README.md","main.mjs"};
        String[] content={
            "def main():\n    print('Hola desde Ivory37')\n\n\nif __name__ == '__main__':\n    main()\n",
            "import argparse\n\nparser = argparse.ArgumentParser()\nparser.add_argument('--nombre', default='Ivory37')\nargs = parser.parse_args()\nprint(f'Hola, {args.nombre}')\n",
            "import unittest\n\n\nclass Prueba(unittest.TestCase):\n    def test_suma(self):\n        self.assertEqual(2 + 3, 5)\n\n\nif __name__ == '__main__':\n    unittest.main()\n",
            "import json\n\ndatos = {'proyecto': 'Ivory37', 'tareas': []}\nprint(json.dumps(datos, ensure_ascii=False, indent=2))\n",
            "<!doctype html>\n<html lang='es'>\n<meta charset='utf-8'>\n<meta name='viewport' content='width=device-width, initial-scale=1'>\n<title>Mi proyecto</title>\n<style>body{background:#101b30;color:#8efadf;font:18px system-ui;padding:8vw}</style>\n<h1>Mi proyecto</h1>\n</html>\n",
            "#!/usr/bin/env bash\nset -euo pipefail\nprintf '%s\\n' 'Hola desde Bash'\n",
            "# Mi proyecto\n\n## Instalación\n\n## Uso\n\n## Pruebas\n",
            "export function saludar(nombre) {\n  return 'Hola, ' + nombre\n}\n\nconsole.log(saludar('Ivory37'))\n"
        };
        new AlertDialog.Builder(this).setTitle("Crear desde plantilla").setItems(names,(d,i)->{
            EditText input=new EditText(this);input.setSingleLine();input.setText(files[i]);
            new AlertDialog.Builder(this).setTitle("Nombre del archivo").setView(input)
                .setNegativeButton("Cancelar",null).setPositiveButton("Crear",(dialog,w)->{
                    String name=input.getText().toString().trim();
                    run(()->{
                        if(!TextFile.validName(name))throw new IOException("Nombre no válido");
                        File file=new File(folder,name);TextFile.inside(root,file);
                        Files.write(file.toPath(),content[i].getBytes("UTF-8"),StandardOpenOption.CREATE_NEW);
                        return file.getPath();
                    },path->studio(new File(path)));
                }).show();
        }).show();
    }
    private void searchProject(){
        EditText query=new EditText(this);
        query.setHint("Nombre o texto literal");query.setSingleLine();
        new AlertDialog.Builder(this).setTitle("Buscar en el proyecto")
            .setMessage("Texto UTF-8 de hasta 256 KiB por archivo. Máximo 150 resultados.")
            .setView(query).setNegativeButton("Cancelar",null)
            .setPositiveButton("Contenido",(d,w)->find(query.getText().toString(),true))
            .setNeutralButton("Nombre",(d,w)->find(query.getText().toString(),false)).show();
    }
    private void find(String q,boolean content){
        ProjectSearch search=new ProjectSearch();
        run(()->{search.scan(root,q,content);return "";},s->{
            String[] labels=new String[search.results.size()];
            for(int i=0;i<labels.length;i++)labels[i]=search.results.get(i).label;
            AlertDialog.Builder b=new AlertDialog.Builder(this).setTitle(labels.length+" resultados"+(search.limited?" · parciales":""));
            if(labels.length==0)b.setMessage("No hay coincidencias.");
            else b.setItems(labels,(d,i)->{
                ProjectSearch.Hit hit=search.results.get(i);
                startActivity(new Intent(this,Studio.class).putExtra("file",hit.file.getPath()).putExtra("line",hit.line));
            });
            b.setNegativeButton("Cerrar",null).setNeutralButton("Otra búsqueda",(d,w)->searchProject()).show();
        });
    }
    private void list(){
        ArrayList<File> items=new ArrayList<>();
        run(()->{
            if(!folder.getCanonicalFile().toPath().startsWith(root.getCanonicalFile().toPath()))throw new IOException("Fuera del proyecto");
            File[] files=folder.listFiles();
            if(files==null)throw new IOException("Carpeta no disponible");
            for(File f:files)if(!f.getName().equals(".ivory-papelera") && !Files.isSymbolicLink(f.toPath()) && (f.isDirectory() || f.isFile()))items.add(f);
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
            if(clipboard!=null)button((moveFile?"Mover aquí · ":"Copiar aquí · ")+clipboard.getName(),this::pasteFile);
            button("+  Carpeta nueva",()->nameFile(null));
            button("+  Desde plantilla",this::templates);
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
    private File clipboard;
    private boolean moveFile;
    private void chooseFile(File source,boolean move){
        clipboard=source;moveFile=move;
        list();
    }
    private void pasteFile(){
        File source=clipboard;
        File dest=new File(folder,source.getName());
        boolean move=moveFile;
        run(()->{
            TextFile.inside(root,source);
            TextFile.inside(root,dest);
            if(!source.isFile() || dest.exists())throw new IOException("Elige otra carpeta o cambia el nombre");
            if(move)Files.move(source.toPath(),dest.toPath());
            else Files.copy(source.toPath(),dest.toPath(),LinkOption.NOFOLLOW_LINKS);
            return "";
        },s->{clipboard=null;list();});
    }
    private void nameFile(File source){
        EditText input=new EditText(this);
        input.setSingleLine(true);
        if(source!=null)input.setText(source.getName());
        new AlertDialog.Builder(this).setTitle(source==null?"Nueva carpeta":"Renombrar").setView(input)
            .setNegativeButton("Cancelar",null).setPositiveButton("Guardar",(d,w)->{
                String name=input.getText().toString();
                run(()->{
                    if(!TextFile.validName(name))throw new IOException("Nombre no válido");
                    File dest=new File(folder,name);
                    TextFile.inside(root,dest);
                    if(source==null)Files.createDirectory(dest.toPath());
                    else{TextFile.inside(root,source);Files.move(source.toPath(),dest.toPath());}
                    return "";
                },s->list());
            }).show();
    }
    private void compress(File source){
        run(()->{
            TextFile.inside(root,source);
            if(!source.isFile() || source.length()>268435456)throw new IOException("Máximo 256 MiB");
            File dest=new File(folder,source.getName()+".zip");
            TextFile.inside(root,dest);
            Path tmp=Files.createTempFile(folder.toPath(),".ivory-",".tmp");
            try{
                try(java.util.zip.ZipOutputStream out=new java.util.zip.ZipOutputStream(Files.newOutputStream(tmp))){
                    out.putNextEntry(new java.util.zip.ZipEntry(source.getName()));
                    Files.copy(source.toPath(),out);
                    out.closeEntry();
                }
                Files.move(tmp,dest.toPath());
            }finally{Files.deleteIfExists(tmp);}
            return "";
        },s->list());
    }
    private void cloneProject(){
        EditText input=new EditText(this);
        input.setHint("https://gitlab.com/grupo/proyecto");
        input.setSingleLine(true);
        new AlertDialog.Builder(this).setTitle("Clonar en la carpeta de la terminal").setView(input)
            .setPositiveButton("Preparar",(d,w)->{
                String url=input.getText().toString().trim();
                if(!url.matches("https://(github|gitlab)[.]com/([a-zA-Z0-9_-][a-zA-Z0-9_.-]*/)+[a-zA-Z0-9_-][a-zA-Z0-9_.-]*")){
                    status.setText("Usa una URL HTTPS de GitHub o GitLab sin credenciales.");return;
                }
                execute("git clone -- '"+url+"'");
            }).setNegativeButton("Cancelar",null).show();
    }
    private void trash(){
        File dir=new File(root,".ivory-papelera");
        File[] items=dir.listFiles();
        if(items==null || items.length==0){status.setText("Papelera vacía");return;}
        String[] names=new String[items.length];
        for(int i=0;i<items.length;i++)names[i]=items[i].getName().replaceFirst("^[0-9]+-","");
        new AlertDialog.Builder(this).setTitle("Restaurar en la raíz del proyecto").setItems(names,(d,i)->run(()->{
            TextFile.inside(root,dir);TextFile.inside(root,items[i]);
            File dest=new File(root,names[i]);TextFile.inside(root,dest);
            Files.move(items[i].toPath(),dest.toPath());
            return "Restaurado · "+names[i];
        },s->status.setText(s))).show();
    }
    private void schedule(File file){
        new AlertDialog.Builder(this).setTitle("Programar "+file.getName())
            .setMessage("Ejecuta una copia una sola vez en Python aislado (-I), con los permisos de la app. Sin entrada interactiva. Límite de 2 minutos. Reemplaza la tarea anterior. Android puede retrasarla.")
            .setPositiveButton("En 15 min",(d,w)->run(()->ScheduledPython.plan(this,root,file,15),s->status.setText(s)))
            .setNeutralButton("En 1 hora",(d,w)->run(()->ScheduledPython.plan(this,root,file,60),s->status.setText(s)))
            .setNegativeButton("Cancelar",null).show();
    }
    private void jobs(){
        android.app.job.JobScheduler scheduler=getSystemService(android.app.job.JobScheduler.class);
        android.app.job.JobInfo job=scheduler.getPendingJob(ScheduledPython.ID);
        String result=getSharedPreferences("quick",0).getString("result","Sin ejecuciones");
        AlertDialog.Builder b=new AlertDialog.Builder(this).setTitle("Tarea Python")
            .setMessage((job==null?"Sin tarea pendiente":"Pendiente · "+job.getExtras().getString("name"))+"\nÚltima · "+result)
            .setNegativeButton("Cerrar",null);
        if(job!=null)b.setPositiveButton("Cancelar tarea",(d,w)->{
            scheduler.cancel(ScheduledPython.ID);
            new File(getFilesDir(),job.getExtras().getString("snapshot")).delete();
        });
        b.show();
    }
    private void actions(File file){
        ArrayList<String> names=new ArrayList<>();
        ArrayList<Runnable> tasks=new ArrayList<>();
        String command=TextFile.command(file);
        if(command!=null){names.add("Ejecutar en la terminal");tasks.add(()->execute(command));}
        names.add("CodeMirror · editar y recuperar");tasks.add(()->studio(file));
        if(command!=null){names.add("Acceso directo · widget");tasks.add(()->Quick.choose(this,file));}
        if(file.getName().endsWith(".py")){
            names.add("Depurar con pdb");tasks.add(()->execute("python -m pdb "+command.substring(7)));
            names.add("Programar ejecución");tasks.add(()->schedule(file));
        }
        if(file.getName().equals("requirements.txt")){
            names.add("Instalar dependencias");tasks.add(()->execute("python -Im pip install -r '"+file.getPath().replace("'","'\\''")+"'"));
        }
        names.add("Añadir o quitar favorito");tasks.add(()->status.setText(link(this,root,file,true)?"Añadido a favoritos":"Quitado de favoritos"));
        names.add("Editor sencillo");tasks.add(()->edit(file));
        names.add("Vista previa");tasks.add(()->preview(file,false));
        names.add("Copiar ruta");tasks.add(()->{
            getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("Ruta",file.getPath()));
            status.setText("Ruta copiada");
        });
        names.add("Copiar a…");tasks.add(()->chooseFile(file,false));
        names.add("Mover a…");tasks.add(()->chooseFile(file,true));
        names.add("Renombrar");tasks.add(()->nameFile(file));
        names.add("Comprimir en ZIP");tasks.add(()->compress(file));
        names.add("Enviar a la papelera");tasks.add(()->delete(file));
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
                run(()->TextFile.create(root,folder,text).getPath(),path->studio(new File(path)));
            }).show();
    }
    private void delete(File file){
        new AlertDialog.Builder(this).setTitle("¿Borrar "+file.getName()+"?")
            .setMessage("Podrás restaurarlo desde Papelera.")
            .setNegativeButton("Cancelar",null).setPositiveButton("Borrar",(d,w)->run(()->{
                TextFile.inside(root,file);
                if(!Files.isRegularFile(file.toPath(),LinkOption.NOFOLLOW_LINKS))throw new IOException("No hay archivo disponible");
                File bin=new File(root,".ivory-papelera");
                TextFile.inside(root,bin);
                Files.createDirectories(bin.toPath());
                Files.move(file.toPath(),new File(bin,System.currentTimeMillis()+"-"+file.getName()).toPath());
                return "";
            },done->list())).show();
    }
    private void studio(File file){startActivity(new Intent(this,Studio.class).putExtra("file",file.getPath()));}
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
            if(file.getName().toLowerCase(Locale.ROOT).endsWith(".py")){
                LinearLayout suggestions=new LinearLayout(this);
                box.addView(suggestions);
                new PythonEditor(editor,suggestions);
            }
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
