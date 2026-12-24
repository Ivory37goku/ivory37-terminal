package com.ivry37;

import android.app.*;
import android.content.*;
import android.os.Bundle;
import android.webkit.*;
import android.widget.Toast;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import java.nio.file.*;
import org.json.*;

public final class Easy extends LockedScreen {
    private WebView web;
    private static final String[] KIT={
        "python -VV && python -Im pip --version",
        "python -Im pip freeze",
        "python -Im pip install --no-index --find-links ./wheels -r requirements.txt",
        "python -Im pip wheel -r requirements.txt --wheel-dir ./wheels",
        "python -m jupyterlab --ip=127.0.0.1 --no-browser --allow-root",
        "python -m IPython",
        "du -h --max-depth=1 . | sort -hr | head",
        "dpkg --audit",
        "apt --simulate --fix-broken install",
        "dpkg --configure -a",
        "apt update",
        "getent hosts pypi.org",
        "curl --head --max-time 10 https://pypi.org/simple/",
        "tmux new-session -A -s ivory",
        "htop",
        "sqlite3 :memory:",
        "ffmpeg -hide_banner -formats",
        "git status --short --branch",
        "git diff --stat",
        "find . -maxdepth 2 -type f -iname \"*.zip\" -ls",
        "php -S 127.0.0.1:8080",
        "java -version; node --version; npm --version"
    };
    private File root;
    private SharedPreferences prefs;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private volatile Process probe;
    private static final String[] DEB={"ffmpeg","openjdk-17-jdk-headless","php-cli","sqlite3","git","openssh-client","nodejs","npm","build-essential","python3-venv","python3-tk","unzip","htop","jq","curl","wget","nano","tmux","python3-pip"};
    private static final String[] PIP={"requests","beautifulsoup4","Pillow","PyYAML","opencv-python-headless","Flask","numpy","pandas","httpx","rich","openpyxl","tqdm","aiohttp","fastapi","uvicorn","matplotlib","scipy","python-dotenv","scikit-learn","python-dateutil","XlsxWriter","reportlab","pypdf","pytest","click","pydantic","paramiko","Jinja2","Django","SQLAlchemy","lxml","plotly","jupyterlab","ipykernel","black","ruff","ipython","transformers","onnxruntime","pygame","python-docx","seaborn"};
    public void onCreate(Bundle b){
        super.onCreate(b);
        if(!Launcher.ready(this)){finish();return;}
        root=Launcher.current(this);prefs=getSharedPreferences("easy",0);
        web=new WebView(this);web.setBackgroundColor(Ui.BG);
        WebSettings s=web.getSettings();s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setBlockNetworkLoads(true);s.setJavaScriptEnabled(true);
        web.setWebViewClient(new WebViewClient(){
            public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest r){return true;}
            public void onPageFinished(WebView w,String url){route(getIntent());}
        });
        web.addJavascriptInterface(new Bridge(),"Ivory");
        setContentView(web);web.loadUrl("file:///android_asset/easy.html");
    }
    private void route(Intent i){
        if(i.getData()!=null && "content".equals(i.getData().getScheme())){
            android.net.Uri shared=i.getData();i.setData(null);
            confirm("Importar desde otra aplicación","Se copiará el script o se extraerá el ZIP en el proyecto. No se ejecutará.",()->importUri(shared));
        }else if("results".equals(i.getAction()))js("page('results')");
        else if(i.hasExtra("file"))js("selectFile("+JSONObject.quote(i.getStringExtra("file"))+")");
    }
    protected void onResume(){
        super.onResume();
        if(web!=null)js("if(typeof refreshEasy==='function')refreshEasy()");
    }
    protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);route(i);}
    private void js(String script){runOnUiThread(()->{if(web!=null&&!isFinishing())web.evaluateJavascript(script,null);});}
    private void toast(String msg){runOnUiThread(()->Toast.makeText(this,msg,Toast.LENGTH_LONG).show());}
    private void failure(Exception e){js("failure("+JSONObject.quote(e.getMessage()==null?"Operación no disponible":e.getMessage())+")");}
    private File file(String name)throws IOException{
        File f=new File(root,name);
        TextFile.inside(root,f);
        if(!f.isFile() || !name.toLowerCase(Locale.ROOT).endsWith(".py") || name.matches("(?s).*\\p{Cntrl}.*"))throw new IOException("Selecciona un archivo Python válido.");
        return f;
    }
    private void terminal(String cmd){
        Intent i=new Intent(this,Main.class).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT|Intent.FLAG_ACTIVITY_SINGLE_TOP);
        if(cmd!=null)i.putExtra("command",cmd);
        startActivity(i);
    }
    private void confirm(String title,String message,Runnable next){
        runOnUiThread(()->{
            if(isDestroyed()||isFinishing())return;
            new AlertDialog.Builder(this).setTitle(title).setMessage(message).setNegativeButton("Cancelar",null)
                .setPositiveButton("Continuar",(d,w)->next.run()).show();
        });
    }
    private String read(InputStream in,int max)throws IOException{
        try(InputStream source=in;ByteArrayOutputStream buf=new ByteArrayOutputStream()){
            byte[] data=new byte[8192];int n;
            while((n=source.read(data))>0){
                if(buf.size()+n>max)throw new IOException("Archivo demasiado grande");
                buf.write(data,0,n);
            }
            return buf.toString("UTF-8");
        }
    }
    private void inspect(String path)throws Exception{
        List<String> args=new ArrayList<>(Arrays.asList("-I","-c",read(getAssets().open("inspect_project.py"),65536)));
        if(!path.isEmpty())args.add(file(path).getAbsolutePath());
        Process p=RunService.command(this,root,root,args).start();
        probe=p;
        try{
            p.getOutputStream().close();
            Thread timeout=new Thread(()->{
                try{if(!p.waitFor(45,TimeUnit.SECONDS))p.destroyForcibly();}catch(Exception ignored){}
            });
            timeout.start();
            String out=read(p.getInputStream(),524288);
            int i=out.lastIndexOf("IVORY_RESULT=");
            if(i<0)throw new IOException("Comprueba la instalación de Python en Doctor. "+out.substring(0,Math.min(out.length(),250)));
            JSONObject data=new JSONObject(out.substring(i+13));
            if(path.isEmpty() && data.has("packages"))prefs.edit().putString("inventory",data.getJSONArray("packages").toString())
                .putString("inventoryPath",data.optString("prefix")).apply();
            js("analysisDone("+JSONObject.quote(path)+","+data.toString()+")");
        }finally{if(p.isAlive())p.destroyForcibly();probe=null;}
    }
    private void exportProject(android.net.Uri uri)throws Exception{
        JSONObject meta=new JSONObject().put("format",1).put("version","1.28")
            .put("stars",new JSONArray(prefs.getString("stars:"+root,"[]")))
            .put("large",prefs.getBoolean("large",false)).put("expert",prefs.getBoolean("expert",false))
            .put("inventory",new JSONArray(prefs.getString("inventory","[]"))).put("inventoryPath",prefs.getString("inventoryPath",""));
        File temp=File.createTempFile("portable-", ".zip",getCacheDir());
        try{
            try(OutputStream out=new FileOutputStream(temp)){new ProjectZip().pack(root,out,meta.toString().getBytes("UTF-8"));}
            try(OutputStream out=getContentResolver().openOutputStream(uri,"wt")){
                if(out==null)throw new IOException("No se pudo guardar");
                Files.copy(temp.toPath(),out);
            }
            toast("Copia portátil guardada");
        }finally{temp.delete();}
    }
    private void offerSettings(File dir)throws Exception{
        File manifest=new File(dir,ProjectZip.MANIFEST);
        if(!manifest.isFile() || manifest.length()>262144)return;
        JSONObject data=new JSONObject(read(new FileInputStream(manifest),262144));
        if(data.optInt("format")!=1)return;
        JSONArray links=data.optJSONArray("stars");
        JSONArray stars=new JSONArray(prefs.getString("stars:"+root,"[]"));
        if(links!=null)for(int i=0;i<Math.min(150,links.length());i++){
            File f=new File(dir,links.optString(i,""));
            TextFile.inside(dir,f);
            if(f.isFile() && f.getName().endsWith(".py"))stars.put(root.toPath().relativize(f.toPath()).toString());
        }
        confirm("¿Restaurar preferencias?","Ya se importaron los archivos. También puedes recuperar favoritos, tamaño de texto y modo inicial. El inventario queda como referencia en "+ProjectZip.MANIFEST+". No se instalarán paquetes.",()->{
            prefs.edit().putString("stars:"+root,stars.toString()).putBoolean("large",data.optBoolean("large"))
                .putBoolean("expert",data.optBoolean("expert")).apply();
            js("page('scripts')");
        });
    }
    private void scripts()throws Exception{
        ProjectSearch search=new ProjectSearch();
        search.scan(root,".py",false);
        JSONArray files=new JSONArray();
        for(ProjectSearch.Hit hit:search.results){
            if(!hit.file.getName().toLowerCase(Locale.ROOT).endsWith(".py"))continue;
            String name=root.toPath().relativize(hit.file.toPath()).toString();
            File dir=hit.file.getParentFile();
            files.put(new JSONObject().put("name",name).put("time",hit.file.lastModified()).put("bytes",hit.file.length())
                .put("requirements",new File(dir,"requirements.txt").isFile()).put("project",new File(dir,"pyproject.toml").isFile()));
        }
        js("filesDone("+files+","+search.limited+")");
    }
    public final class Bridge {
        @JavascriptInterface public String environments(){
            try{
                PythonChoice v=new PythonChoice(getFilesDir());
                return new JSONObject().put("active",v.current()).put("options",new JSONArray(v.options())).toString();
            }catch(Exception e){return "{}";}
        }
        @JavascriptInterface public String state(){
            try{
                File base=new File(getFilesDir(),"ivory/noble");
                android.content.Intent power=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
                return new JSONObject().put("root",root.getPath()).put("free",Ui.size(root.getUsableSpace()))
                    .put("ubuntu",new File(base,"usr/bin/bash").canExecute()).put("python",new File(base,"usr/bin/python3").canExecute())
                    .put("pip",new File(base,"opt/ivory-python/.ready").exists()).put("temp",power==null?0:power.getIntExtra("temperature",0))
                    .put("expert",prefs.getBoolean("expert",false)).put("large",prefs.getBoolean("large",false))
                    .put("last",prefs.getString("last:"+root,"")).put("history",new JSONArray(prefs.getString("history","[]")))
                    .put("pipList",new JSONArray(Arrays.asList(PIP))).put("aptList",new JSONArray(Arrays.asList(DEB)))
                    .put("stars",new JSONArray(prefs.getString("stars:"+root,"[]"))).toString();
            }catch(Exception e){return "{}";}
        }
        @JavascriptInterface public void set(String key,String value){
            if(key.equals("expert")||key.equals("large"))prefs.edit().putBoolean(key,"true".equals(value)).apply();
            if(key.equals("stars") && value.length()<65536)try{prefs.edit().putString("stars:"+root,new JSONArray(value).toString()).apply();}catch(Exception ignored){}
        }
        @JavascriptInterface public void load(){worker.execute(()->{try{scripts();}catch(Exception e){failure(e);}});}
        @JavascriptInterface public void analyze(String name){worker.execute(()->{try{inspect(name);}catch(Exception e){failure(e);}});}
        @JavascriptInterface public String output(int seen){try{return RunService.snapshot(seen);}catch(Exception e){return "{}";}}
        @JavascriptInterface public void command(String action,String name,String value){
            runOnUiThread(()->{
                try{
                    if(action.equals("kit")){terminal(KIT[Integer.parseInt(value)]);return;}
                    if(action.equals("copyText")){
                        if(value.length()>262144)throw new IOException("Texto demasiado largo");
                        getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("Laboratorio",value));
                        toast("Texto copiado");return;
                    }
                    if(action.equals("venv")){
                        new PythonChoice(getFilesDir()).select(value);
                        prefs.edit().remove("inventory").apply();
                        js("page('doctor')");
                        toast("Guardado para las próximas ejecuciones y terminales nuevas.");
                        return;
                    }
                    if(action.equals("files")){Extras.open(Easy.this);return;}
                    if(action.equals("assistant")){AssistantPanel.show(Easy.this);return;}
                    if(action.equals("term")){
                        startActivity(new Intent(Easy.this,Main.class)
                            .addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT | Intent.FLAG_ACTIVITY_SINGLE_TOP));
                        return;
                    }
                    if(action.equals("exit")){finish();return;}
                    if(action.equals("awake")){if(value.equals("true"))getWindow().addFlags(128);else getWindow().clearFlags(128);return;}
                    if(action.equals("stop")){
                        if(RunService.running)confirm("Detener tarea","El programa puede perder su progreso.",()->startService(new Intent(Easy.this,RunService.class).setAction("stop")));
                        return;
                    }
                    if(action.equals("portable")){
                        confirm("Copia portátil sin cifrar","Incluye todo el proyecto, archivos ocultos, papelera, favoritos, ajustes básicos y último inventario de Doctor. Revisa si hay claves o datos privados y elige una ubicación fuera del proyecto.",()->
                            startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/zip")
                            .addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,"Ivory37-"+System.currentTimeMillis()+".zip"),83));
                        return;
                    }
                    if(action.equals("share")){
                        String text;
                        synchronized(RunService.output){text=RunService.output.toString();}
                        confirm("Compartir la salida","Comprueba que no contenga claves o datos personales.",()->startActivity(Intent.createChooser(
                            new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,text),"Compartir registro")));
                        return;
                    }
                    if(action.equals("import")){
                        startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE),82);return;
                    }
                    if(action.equals("setup")){
                        confirm("Preparar Ubuntu y herramientas","Abre la terminal de instalación. Si ya hay una sesión activa, usa ubuntu --tools desde Bash.",()->startActivity(new Intent(Easy.this,Main.class).putExtra("tools",true)));return;
                    }
                    if(action.equals("clipboard")){
                        String text;
                        synchronized(RunService.output){text=RunService.output.toString();}
                        getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("Salida de Ivory37",text));
                        toast("Salida copiada");return;
                    }
                    if(action.equals("diagnose")){
                        if(RunService.running){toast("Hay otra ejecución activa");return;}
                        RunService.launch(Easy.this,"Comprobar dependencias",null,new ArrayList<>(Arrays.asList("-I","-m","pip","check")));
                        js("started()");return;
                    }
                    if(action.equals("apt")||action.equals("pip")){
                        boolean apt=action.equals("apt");
                        List<String> catalog=Arrays.asList(apt?DEB:PIP);
                        ArrayList<String> chosen=new ArrayList<>();
                        JSONArray items=new JSONArray(value);
                        for(int i=0;i<items.length();i++){
                            String pkg=items.getString(i);
                            if(!catalog.contains(pkg))throw new IOException("Paquete fuera del catálogo");
                            if(!chosen.contains(pkg))chosen.add(pkg);
                        }
                        if(chosen.isEmpty())return;
                        String packages=String.join(" ",chosen);
                        if(apt){terminal("apt install "+packages);return;}
                        confirm("Instalar con pip",packages+"\n\nPuede descargar y ejecutar código de terceros. Se instalará en el entorno de Ivory37. La compatibilidad con ARM64 depende del paquete.",()->{
                            if(RunService.running){toast("Espera a que termine el programa");return;}
                            ArrayList<String> args=new ArrayList<>(Arrays.asList("-I","-m","pip","install","--no-input"));
                            args.addAll(chosen);
                            RunService.launch(Easy.this,"Instalar · "+packages,null,args);js("started()");
                        });return;
                    }
                    File f=file(name);
                    if(action.equals("edit")){
                        startActivity(new Intent(Easy.this,Studio.class).putExtra("file",f.getAbsolutePath()).putExtra("line",Integer.parseInt(value)));return;
                    }
                    if(action.equals("pin")){Quick.choose(Easy.this,f);return;}
                    if(action.equals("verify")){
                        terminal("python -I -m pip check && python -I -m pip list --outdated");return;
                    }
                    if(action.equals("console")){terminal(TextFile.command(f));return;}
                    if(action.equals("requirements")){
                        File req=new File(f.getParentFile(),"requirements.txt");TextFile.inside(root,req);
                        if(req.isFile())terminal("python -Im pip install -r '"+req.getPath().replace("'","'\\''")+"'");
                        return;
                    }
                    if(action.equals("run") || action.equals("profile")){
                        if(RunService.running){toast("Hay otra tarea en marcha");js("page('results')");return;}
                        ArrayList<String> args=new ArrayList<>(Arrays.asList("-u",f.getAbsolutePath()));
                        boolean profile=action.equals("profile");
                        if(profile)args.addAll(1,Arrays.asList("-m","cProfile","-s","cumulative"));
                        if(!value.isEmpty())args.addAll(Arrays.asList(value.split("\n")));
                        confirm((profile?"Medir rendimiento · ":"Ejecutar ")+f.getName(),name+"\n\nEl script puede leer y modificar archivos con tus permisos. Ejecuta solo proyectos de confianza. Si requiere teclado, usa Terminal.",()->{
                            prefs.edit().putString("last:"+root,name).apply();
                            RunService.launch(Easy.this,f.getName(),f.getPath(),args);js("started()");
                        });
                    }
                }catch(Exception e){failure(e);}
            });
        }
    }
    protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if((request!=82 && request!=83) || result!=RESULT_OK || data==null || data.getData()==null || !"content".equals(data.getData().getScheme()))return;
        android.net.Uri uri=data.getData();
        if(request==83){worker.execute(()->{try{exportProject(uri);}catch(Exception e){failure(e);}});return;}
        importUri(uri);
    }
    private void importUri(android.net.Uri uri){
        worker.execute(()->{
            try{
                String name=null;
                try(android.database.Cursor c=getContentResolver().query(uri,new String[]{"_display_name"},null,null,null)){
                    if(c!=null&&c.moveToFirst())name=c.getString(0);
                }
                if(name==null || !TextFile.validName(name))throw new IOException("Nombre no válido");
                try(InputStream in=getContentResolver().openInputStream(uri)){
                    if(in==null)throw new IOException("No se pudo leer");
                    if(name.toLowerCase(Locale.ROOT).endsWith(".zip")){
                        File dir=new ProjectZip().restore(root,in);
                        js("imported("+JSONObject.quote(dir.getName())+",true)");
                        try{offerSettings(dir);}catch(Exception invalid){toast("Proyecto importado sin preferencias");}
                    }else{
                        if(!ScriptFolder.validName(name))throw new IOException("Elige un archivo .py o .zip");
                        ByteArrayOutputStream text=new ByteArrayOutputStream();
                        byte[] block=new byte[8192];int n;
                        while((n=in.read(block))>0){
                            if(text.size()+n>TextFile.LIMIT)throw new IOException("Máximo 256 KiB por script");
                            text.write(block,0,n);
                        }
                        File dest=new File(root,name);
                        if(dest.exists())dest=new File(root,System.currentTimeMillis()+"-"+name);
                        Files.write(dest.toPath(),text.toByteArray(),StandardOpenOption.CREATE_NEW);
                        js("imported("+JSONObject.quote(dest.getName())+",false)");
                    }
                }
            }catch(Exception e){failure(e);}
        });
    }
    public void onBackPressed(){web.evaluateJavascript("goBack()",v->{if(!"true".equals(v))finish();});}
    protected void onDestroy(){
        worker.shutdownNow();Process p=probe;if(p!=null)p.destroyForcibly();
        if(web!=null){web.destroy();web=null;}super.onDestroy();
    }
}
