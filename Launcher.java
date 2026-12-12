package com.ivry37;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.graphics.Typeface;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;

public class Launcher extends Activity {
    private final SessionService.Link notice=new SessionService.Link();
    private TextView log;
    private ScrollView scroll;
    private EditText command;
    private Button full;
    private volatile boolean closed;
    private volatile Process shell;
    private final ExecutorService writes=Executors.newSingleThreadExecutor();
    private boolean starting;
    private int dp(int size){return Math.round(size*getResources().getDisplayMetrics().density);}
    private void append(String s){
        runOnUiThread(()->{
            if(closed)return;
            if(log.length()>64000)log.setText(log.getText().subSequence(log.length()-32000,log.length()));
            log.append(s);
            scroll.post(()->scroll.fullScroll(View.FOCUS_DOWN));
        });
    }
    private void openTerminal(boolean tools){
        if(!ready(this)){verifyAccess();return;}
        try{
            startActivityForResult(new Intent(this,Main.class).putExtra("tools",tools),37);
        }catch(Exception e){append(e+"\n");basic();}
    }
    protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request==83){
            if(result==RESULT_OK && data!=null && data.getData()!=null)choose(data.getData());
            return;
        }
        if(request!=37)return;
        if(result!=RESULT_OK)append((data==null?"La terminal se interrumpió.":data.getStringExtra("error"))+"\n");
    }
    private static final String SCRIPTS="/storage/emulated/0/Download/QPython/scripts3";
    private Button setup;
    private android.app.AlertDialog dialog;
    private boolean preparing, showSteps;
    private static final boolean MODERN=android.os.Build.VERSION.SDK_INT>=30;
    private static boolean granted(Activity a){
        return MODERN ? android.os.Environment.isExternalStorageManager() :
            a.checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)==0;
    }
    static boolean ready(Activity a){
        return granted(a) && ScriptFolder.check(new File(SCRIPTS));
    }
    protected void onResume(){
        super.onResume();
        verifyAccess();
    }
    private void verifyAccess(){
        if(closed || isFinishing())return;
        if(!ready(this)){
            showSteps=true;
            if(dialog!=null)dialog.dismiss();
            boolean permission=granted(this);
            String message=permission?
                "No se puede crear, leer o escribir en esta carpeta. Comprueba el espacio libre y que scripts3 sea una carpeta del perfil principal.\n\n"+SCRIPTS:
                (MODERN?"Pulsa Abrir ajustes, activa Acceso a todos los archivos para Termux 工V龱尺ㄚ㇌7 y vuelve aquí. Esto permite a la app y a tus scripts leer y modificar archivos de todo el almacenamiento compartido.":
                "Autoriza el permiso de almacenamiento. Si Android abre los ajustes, entra en Permisos y activa Almacenamiento.")+
                "\n\nAl volver comprobaremos automáticamente la carpeta\n"+SCRIPTS+"\n\nSolo ejecuta scripts de confianza.";
            dialog=new android.app.AlertDialog.Builder(this).setCancelable(false)
                .setTitle(permission?"Comprueba la carpeta":"1 de 2 · Acceso obligatorio")
                .setMessage(message)
                .setPositiveButton(permission?"Reintentar":MODERN?"Abrir ajustes":"Autorizar",(d,w)->{
                    if(permission)verifyAccess();else requestStorage();
                })
                .setNegativeButton("Salir",(d,w)->finish()).show();
            return;
        }
        if(dialog!=null && dialog.isShowing() && !showSteps)return;
        if(dialog!=null)dialog.dismiss();
        if(!preparing){
            preparing=true;
            prepareConsole();
        }
        if(showSteps && full.isEnabled())guide();
    }
    private void requestStorage(){
        String key="storageAsked";
        if(!MODERN && (!getPreferences(0).getBoolean(key,false) ||
            shouldShowRequestPermissionRationale(android.Manifest.permission.WRITE_EXTERNAL_STORAGE))){
            getPreferences(0).edit().putBoolean(key,true).apply();
            requestPermissions(new String[]{android.Manifest.permission.WRITE_EXTERNAL_STORAGE},81);
            return;
        }
        android.net.Uri uri=android.net.Uri.parse("package:"+getPackageName());
        String details=android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS;
        Intent[] options=MODERN ? new Intent[]{
            new Intent(android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,uri),
            new Intent(android.provider.Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION),
            new Intent(details,uri)} : new Intent[]{new Intent(details,uri)};
        for(Intent i:options){
            try{startActivity(i);return;}
            catch(android.content.ActivityNotFoundException | SecurityException ignored){}
        }
        Toast.makeText(this,"Abre los permisos de la app en Ajustes de Android",Toast.LENGTH_LONG).show();
        verifyAccess();
    }
    public void onRequestPermissionsResult(int code,String[] permissions,int[] results){
        super.onRequestPermissionsResult(code,permissions,results);
        if(code==81)verifyAccess();
    }
    private File selection(){return new File(getFilesDir(),"ivory/selected-script");}
    private File selected(){
        try{
            String path=new String(java.nio.file.Files.readAllBytes(selection().toPath()),StandardCharsets.UTF_8).trim();
            if(!path.isEmpty())return new File(path);
        }catch(IOException ignored){}
        return null;
    }
    private void pick(){
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");
        try{startActivityForResult(i,83);}
        catch(android.content.ActivityNotFoundException e){Toast.makeText(this,"No se encontró el selector de archivos",Toast.LENGTH_LONG).show();}
    }
    private void choose(android.net.Uri uri){
        if(!"content".equals(uri.getScheme()) || !ready(this)){verifyAccess();return;}
        new Thread(()->{
            try{
                String name=null;
                try(android.database.Cursor c=getContentResolver().query(uri,new String[]{android.provider.OpenableColumns.DISPLAY_NAME},null,null,null)){
                    if(c!=null && c.moveToFirst())name=c.getString(0);
                }
                if(!ScriptFolder.validName(name))throw new IOException("Selecciona un archivo .py con nombre válido.");
                File direct=null;
                if("com.android.externalstorage.documents".equals(uri.getAuthority()) &&
                   android.provider.DocumentsContract.isDocumentUri(this,uri)){
                    String id=android.provider.DocumentsContract.getDocumentId(uri);
                    if(id.startsWith("primary:")){
                        File f=new File("/storage/emulated/0",id.substring(8)).getCanonicalFile();
                        if(f.getPath().startsWith("/storage/emulated/0/") && f.getName().equals(name) &&
                           !f.getPath().matches("(?s).*[:\\p{Cntrl}].*") && f.isFile() && f.canRead())direct=f;
                    }
                }
                final File file=direct;
                final String label=name;
                runOnUiThread(()->{
                    if(closed || isFinishing())return;
                    if(dialog!=null)dialog.dismiss();
                    dialog=new android.app.AlertDialog.Builder(this).setTitle(label)
                        .setMessage(file!=null?"Bash y Ubuntu abrirán esta carpeta con sus archivos auxiliares.\n\n"+file.getParent():
                            "Android permite importar una copia privada de este archivo. Si el script necesita otros archivos, elige el original desde Almacenamiento interno para usar su carpeta completa.")
                        .setNegativeButton("Cancelar",null)
                        .setNeutralButton(file==null?null:"Copiar",(d,w)->saveScript(null,label,uri))
                        .setPositiveButton(file!=null?"Usar carpeta":"Importar",(d,w)->saveScript(file,label,uri)).show();
                });
            }catch(Exception e){selectionError(e);}
        }).start();
    }
    private void selectionError(Exception e){
        runOnUiThread(()->{if(!closed)Toast.makeText(this,"Archivo · "+e.getMessage(),Toast.LENGTH_LONG).show();});
    }
    private void saveScript(File file,String name,android.net.Uri uri){
        new Thread(()->{
            try{
                File chosen=file;
                if(chosen==null){
                    File dir=java.nio.file.Files.createTempDirectory(selection().getParentFile().toPath(),"import-").toFile();
                    chosen=new File(dir,name);
                    try(InputStream in=getContentResolver().openInputStream(uri)){
                        if(in==null)throw new IOException("No se pudo leer el archivo.");
                        java.nio.file.Files.copy(in,chosen.toPath());
                    }
                }
                try(InputStream in=new FileInputStream(chosen)){in.read();}
                File tmp=File.createTempFile("selection-", ".tmp",selection().getParentFile());
                java.nio.file.Files.write(tmp.toPath(),(chosen.getAbsolutePath()+"\n").getBytes(StandardCharsets.UTF_8));
                android.system.Os.rename(tmp.getPath(),selection().getPath());
                runOnUiThread(()->{if(!closed && !isFinishing())guide();});
            }catch(Exception e){selectionError(e);}
        }).start();
    }
    private void guide(){
        if(!ready(this)){verifyAccess();return;}
        getPreferences(0).edit().putBoolean("guide115",true).apply();
        showSteps=false;
        if(dialog!=null)dialog.dismiss();
        File file=selected();
        File dir=file==null?ScriptFolder.preferred(new File(SCRIPTS)):file.getParentFile();
        String[] files=dir.list((parent,name)->ScriptFolder.validName(name) && new File(parent,name).isFile());
        String info=file==null?"":file.canRead()?"Seleccionado · "+file.getName()+"\n":"El archivo seleccionado ya no está disponible.\n";
        if(files==null || files.length==0)info+="No se ven scripts aquí. Pulsa Elegir .py para localizar el original.";
        else{
            java.util.Arrays.sort(files);
            info+="Scripts visibles · "+files.length;
            for(int i=0;i<Math.min(4,files.length);i++)info+="\n"+files[i];
        }
        android.app.AlertDialog.Builder builder=new android.app.AlertDialog.Builder(this)
            .setTitle("2 de 2 · Scripts de Python")
            .setMessage(dir+"\n\n"+info+"\n\nInstalar prepara las herramientas que falten con internet. Si ya las tienes, pulsa Terminal. Escribe ubuntu para comprobar la lectura del archivo elegido y python nombre.py para ejecutarlo.")
            .setNegativeButton("Elegir .py",(d,w)->pick());
        if(file!=null){
            Button reset=new Button(this);
            reset.setText("Volver a QPython");
            reset.setOnClickListener(v->{if(selection().delete())guide();});
            builder.setView(reset);
        }
        if(setup.isEnabled())builder.setPositiveButton("Instalar",(d,w)->openTerminal(true));
        if(full.isEnabled())builder.setNeutralButton("Terminal",(d,w)->openTerminal(false));
        dialog=builder.show();
    }
    public void onCreate(Bundle b){
        super.onCreate(b);
        SessionService.channel(this);
        getWindow().setStatusBarColor(0xff090d18);
        LinearLayout box=new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackgroundColor(0xff090d18);
        box.setPadding(dp(14),dp(16),dp(14),dp(8));
        TextView title=new TextView(this);
        title.setText(getApplicationInfo().loadLabel(getPackageManager()));
        title.setTextSize(19);
        title.setTextColor(0xff5dffdb);
        LinearLayout banner=new LinearLayout(this);
        banner.setGravity(Gravity.CENTER_VERTICAL);
        ImageView logo=new ImageView(this);
        logo.setImageDrawable(getApplicationInfo().loadIcon(getPackageManager()));
        banner.addView(logo,dp(42),dp(42));
        title.setPadding(dp(12),0,0,0);
        LinearLayout branding=new LinearLayout(this);
        branding.setOrientation(LinearLayout.VERTICAL);
        branding.addView(title);
        TextView author=new TextView(this);
        author.setText("Creador · 工V龱尺ㄚ㇌7  ·  1.15");
        author.setTextSize(12);
        author.setTextColor(0xffa6b1cc);
        author.setPadding(dp(12),0,0,0);
        branding.addView(author);
        banner.addView(branding,new LinearLayout.LayoutParams(0,-2,1));
        ImageButton notifications=new ImageButton(this);
        notifications.setImageResource(R.drawable.ic_session);
        notifications.setColorFilter(0xff75efee);
        notifications.setBackgroundColor(0xff101c31);
        notifications.setContentDescription("Ajustes de notificación de la terminal");
        notifications.setOnClickListener(v->{
            android.app.NotificationManager nm=getSystemService(android.app.NotificationManager.class);
            Intent settings=new Intent(nm.areNotificationsEnabled()?
                android.provider.Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS:
                android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS);
            settings.putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,getPackageName());
            settings.putExtra(android.provider.Settings.EXTRA_CHANNEL_ID,SessionService.CHANNEL);
            try{startActivity(settings);}catch(android.content.ActivityNotFoundException ex){
                startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    android.net.Uri.parse("package:"+getPackageName())));
            }
        });
        banner.addView(notifications,dp(44),dp(44));
        box.addView(banner);
        full=new Button(this);
        full.setText("Abrir terminal completa");
        full.setAllCaps(false);
        full.setTypeface(Typeface.DEFAULT_BOLD);
        full.setTextColor(0xff072229);
        android.graphics.drawable.GradientDrawable surface=new android.graphics.drawable.GradientDrawable(
            android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,new int[]{0xff64f5cd,0xff78d9ff});
        surface.setCornerRadius(dp(12));
        full.setBackground(surface);
        full.setAlpha(0.45f);
        full.setEnabled(false);
        full.setOnClickListener(v->openTerminal(false));
        LinearLayout.LayoutParams openParams=new LinearLayout.LayoutParams(-1,dp(50));
        openParams.setMargins(0,dp(14),0,dp(16));
        box.addView(full,openParams);
        setup=new Button(this);
        setup.setText("Instalar herramientas que faltan");
        setup.setAllCaps(false);
        setup.setEnabled(false);
        setup.setOnClickListener(v->openTerminal(true));
        box.addView(setup);
        Button help=new Button(this);
        help.setText("Guía y carpeta");
        help.setAllCaps(false);
        help.setOnClickListener(v->guide());
        box.addView(help);
        TextView info=new TextView(this);
        info.setText("Git, Python, pip, Node.js, npm, curl, wget, nano y compiladores. Puede consumir datos móviles y espacio.");
        info.setTextSize(12);
        info.setTextColor(0xffa6b1cc);
        info.setPadding(0,0,0,dp(12));
        box.addView(info);
        TextView subtitle=new TextView(this);
        subtitle.setText("CONSOLA BÁSICA");
        subtitle.setTextColor(0xffb7a3ff);
        subtitle.setTextSize(12);
        subtitle.setLetterSpacing(0.12f);
        subtitle.setPadding(0,0,0,dp(9));
        box.addView(subtitle);
        scroll=new ScrollView(this);
        log=new TextView(this);
        log.setTypeface(Typeface.MONOSPACE);
        log.setTextColor(0xffd0e7ff);
        log.setTextIsSelectable(true);
        scroll.addView(log);
        box.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        command=new EditText(this);
        command.setSingleLine(true);
        command.setHint("Escribe un comando y pulsa Intro");
        command.setEnabled(false);
        command.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        command.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEND);
        command.setOnEditorActionListener((v,id,event)->{
            if(event!=null && event.getAction()!=KeyEvent.ACTION_DOWN)return true;
            String line=v.getText().toString();
            v.setText("");
            append("$ "+line+"\n");
            writes.execute(()->{
                try{
                    OutputStream out=shell.getOutputStream();
                    out.write((line+"\n").getBytes(StandardCharsets.UTF_8));
                    out.flush();
                }catch(Exception e){append(e+"\n");}
            });
            return true;
        });
        LinearLayout input=new LinearLayout(this);
        input.addView(command,new LinearLayout.LayoutParams(0,-2,1));
        Button enter=new Button(this);
        enter.setText("↵");
        enter.setTextSize(20);
        enter.setTextColor(0xff5dffdb);
        enter.setContentDescription("Enviar comando");
        enter.setOnClickListener(v->{
            if(command.isEnabled())command.onEditorAction(android.view.inputmethod.EditorInfo.IME_ACTION_SEND);
        });
        input.addView(enter,dp(58),dp(52));
        box.addView(input);
        setContentView(box);
        showSteps=!getPreferences(0).getBoolean("guide115",false);
    }
    private void prepareConsole(){
        append("Preparando Bash…\n");
        new Thread(()->{
            try{
                Bootstrap.install(getFilesDir(),getAssets());
                try {
                    append("Verificando Ubuntu 24.04 ARM64…\n");
                    Bootstrap.offline(getFilesDir(),getAssets());
                    Bootstrap.network(this);
                    runOnUiThread(()->setup.setEnabled(true));
                    append("Ubuntu disponible sin descarga. Escribe ubuntu en la terminal completa.\n");
                } catch(Exception error){append("Ubuntu: "+error+"\n");}
                runOnUiThread(()->{
                    if(closed)return;
                    full.setEnabled(true);
                    full.setAlpha(1f);
                    if(!ready(this)){verifyAccess();return;}
                    if(showSteps)guide();
                    basic();
                });
            }catch(Throwable e){append("Instalación: "+e+"\n");basic();}
        }).start();
    }
    private synchronized void basic(){
        if(starting || closed)return;
        starting=true;
        new Thread(()->{
            File home=new File(getFilesDir(),"home");
            home.mkdirs();
            File prefix=new File(getFilesDir(),"usr");
            File binary=new File(prefix,"bin/bash");
            String[] options=binary.canExecute() ? new String[]{binary.getAbsolutePath(),"/system/bin/sh"} : new String[]{"/system/bin/sh"};
            for(String exe:options){
                if(closed)return;
                try{
                    boolean bash=exe.endsWith("bash");
                    ProcessBuilder pb=new ProcessBuilder(exe).directory(home).redirectErrorStream(true);
                    pb.environment().put("HOME",home.getAbsolutePath());
                    if(bash){
                        String p=prefix.getAbsolutePath();
                        pb.environment().put("PREFIX",p);
                        pb.environment().put("BASH_ENV",p+"/etc/profile.d/ivory-scripts.sh");
                        pb.environment().put("TMPDIR",p+"/tmp");
                        pb.environment().put("PATH",p+"/bin:/system/bin");
                        pb.environment().put("SHELL",exe);
                        pb.environment().put("TERM","dumb");
                    }
                    Process child=pb.start();
                    shell=child;
                    if(closed){child.destroy();return;}
                    append("Consola básica · "+(bash?"Bash":"Android sh")+"\nAbre la terminal completa y pulsa ⋯ para ver las herramientas de Ubuntu.\n");
                    runOnUiThread(()->command.setEnabled(true));
                    notice.open(this,"basic");
                    Reader in=new InputStreamReader(child.getInputStream(),StandardCharsets.UTF_8);
                    char[] buf=new char[4096];
                    int n;
                    while((n=in.read(buf))!=-1)append(new String(buf,0,n));
                    if(child.waitFor()==0)break;
                }catch(Exception e){append(e+"\n");}
            }
            notice.close(this);
            runOnUiThread(()->command.setEnabled(false));
            append("Consola cerrada.\n");
        }).start();
    }
    protected void onDestroy(){
        closed=true;
        if(dialog!=null)dialog.dismiss();
        notice.close(this);
        if(shell!=null)shell.destroy();
        writes.shutdownNow();
        super.onDestroy();
    }
}
