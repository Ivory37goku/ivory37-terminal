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

public class Launcher extends LockedScreen {
    private final SessionService.Link notice=new SessionService.Link();
    private TextView log;
    private ScrollView scroll;
    private EditText command;
    private Button full;
    private volatile boolean closed;
    private volatile Process shell;
    private final ExecutorService writes=Executors.newSingleThreadExecutor();
    private boolean starting;
    private int dp(int size){return Ui.dp(this,size);}
    private void append(String s){
        runOnUiThread(()->{
            if(closed)return;
            if(log.length()>64000)log.setText(log.getText().subSequence(log.length()-32000,log.length()));
            log.append(s);
            scroll.post(()->scroll.fullScroll(View.FOCUS_DOWN));
        });
    }
    private android.net.Uri shared;
    private void openEasy(){
        Intent i=new Intent(this,Easy.class);
        if(shared!=null){i.setData(shared);shared=null;}
        startActivity(i);
    }
    private void openTerminal(boolean tools){
        autoOpen=false;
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
        autoOpen=false;
        if(ready(this))basic();
        if(result!=RESULT_OK)append((data==null?"La terminal se interrumpió.":data.getStringExtra("error"))+"\n");
    }
    private static final String SCRIPTS="/storage/emulated/0/qpython/scripts3";
    private Button setup;
    private TextView overview;
    private android.app.AlertDialog dialog;
    private boolean preparing, showSteps, resumed, autoOpen;
    private void enterIfReady(){
        if(resumed && autoOpen && !showSteps && full.isEnabled() && setup.isEnabled()
                && !closed && !isFinishing() && (dialog==null || !dialog.isShowing())){
            autoOpen=false;
            if(shared!=null){openEasy();return;}
            if(getSharedPreferences("easy",0).getBoolean("expert",false))openTerminal(false);
            else startActivity(new Intent(this,Easy.class));
        }
    }
    @Override protected void onPause(){
        resumed=false;
        super.onPause();
    }
    private static final boolean MODERN=android.os.Build.VERSION.SDK_INT>=30;
    static boolean hasStoragePermission(Activity a){
        return MODERN ? android.os.Environment.isExternalStorageManager() :
            a.checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)==0;
    }
    static boolean ready(Activity a){
        if(!hasStoragePermission(a))return false;
        File dir=current(a);
        return (dir.getPath().equals(SCRIPTS) || dir.isDirectory()) && ScriptFolder.check(dir);
    }
    protected void onResume(){
        super.onResume();
        resumed=true;
        verifyAccess();
        refreshOverview();
        enterIfReady();
    }
    private void verifyAccess(){
        if(closed || isFinishing())return;
        if(!ready(this)){
            showSteps=true;
            autoOpen=false;
            if(dialog!=null)dialog.dismiss();
            boolean permission=hasStoragePermission(this);
            String message=permission?
                "No se puede crear, leer o escribir en esta carpeta. Comprueba el espacio libre o elige otra carpeta local.\n\n"+current(this):
                (MODERN?"Pulsa Abrir ajustes, activa Acceso a todos los archivos para Termux 工V龱尺ㄚ㇌7 y vuelve aquí. Esto permite a la app y a tus scripts leer y modificar archivos de todo el almacenamiento compartido.":
                "Autoriza el permiso de almacenamiento. Si Android abre los ajustes, entra en Permisos y activa Almacenamiento.")+
                "\n\nAl volver comprobaremos automáticamente la carpeta\n"+current(this)+"\n\nSolo ejecuta scripts de confianza.";
            android.app.AlertDialog.Builder gate=new android.app.AlertDialog.Builder(this).setCancelable(false)
                .setTitle(permission?"Comprueba la carpeta":"1 de 2 · Acceso obligatorio")
                .setMessage(message)
                .setPositiveButton(permission?"Reintentar":MODERN?"Abrir ajustes":"Autorizar",(d,w)->{
                    if(permission)verifyAccess();else requestStorage();
                })
                .setNeutralButton(permission?"Elegir carpeta":null,(d,w)->pick())
                .setNegativeButton("Salir",(d,w)->finish());
            if(permission && !current(this).getPath().equals(SCRIPTS))gate.setView(resetFolder());
            dialog=gate.show();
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
    private void refreshOverview(){
        File base=new File(getFilesDir(),"ivory/noble");
        boolean ubuntu=new File(base,"usr/bin/bash").exists(),tools=new File(base,"opt/ivory-python/.ready").exists();
        long free=getFilesDir().getUsableSpace();
        boolean low=free<1L<<30;
        overview.setText("Ubuntu 24.04 · "+(ubuntu?"instalado":"se prepara al abrir la terminal")+
            "\nHerramientas · "+(tools?"listas":"pendientes de instalar")+
            "\nCarpeta · "+current(this).getPath().replace("/storage/emulated/0/","")+
            "\nEspacio libre · "+Ui.size(free)+(low?". Libera espacio antes de instalar.":""));
        overview.setTextColor(low?Ui.WARN:Ui.MUTED);
        setup.setText(tools?"Comprobar herramientas":"Instalar herramientas");
    }
    private void confirmTools(){
        new android.app.AlertDialog.Builder(this).setTitle(setup.getText())
            .setMessage("Se comprobarán Git, Python, pip, Node.js, npm, curl, wget, nano y los compiladores. Solo se descarga lo que falte. Puede usar datos móviles y varios cientos de megabytes.")
            .setNegativeButton("Cancelar",null).setPositiveButton("Continuar",(d,w)->openTerminal(true)).show();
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
    private static File config(android.content.Context a){return new File(a.getFilesDir(),"scripts-folder");}
    static File current(android.content.Context a){
        try{
            String path=new String(java.nio.file.Files.readAllBytes(config(a).toPath()),StandardCharsets.UTF_8);
            if(path.endsWith("\n"))path=path.substring(0,path.length()-1);
            if(ScriptFolder.validPath(path))return new File(path);
        }catch(IOException ignored){}
        return new File(SCRIPTS);
    }
    private void pick(){
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        String path=current(this).getPath();
        String root="/storage/emulated/0/";
        if(path.startsWith(root))i.putExtra(android.provider.DocumentsContract.EXTRA_INITIAL_URI,
            android.provider.DocumentsContract.buildDocumentUri("com.android.externalstorage.documents","primary:"+path.substring(root.length())));
        try{startActivityForResult(i,83);}
        catch(android.content.ActivityNotFoundException e){
            Toast.makeText(this,"No se encontró el selector de carpetas de Android",Toast.LENGTH_LONG).show();
            verifyAccess();
        }
    }
    private void choose(android.net.Uri uri){
        try{
            if(!hasStoragePermission(this)){verifyAccess();return;}
            if(!"com.android.externalstorage.documents".equals(uri.getAuthority()))
                throw new IOException("Elige una carpeta desde Almacenamiento interno o la tarjeta SD.");
            File dir=ScriptFolder.resolve(android.provider.DocumentsContract.getTreeDocumentId(uri));
            if(!dir.isDirectory() || !ScriptFolder.check(dir))
                throw new IOException("Se necesita una carpeta local con lectura y escritura.");
            File tmp=File.createTempFile("folder-", ".tmp",getFilesDir());
            java.nio.file.Files.write(tmp.toPath(),(dir.getPath()+"\n").getBytes(StandardCharsets.UTF_8));
            android.system.Os.rename(tmp.getPath(),config(this).getPath());
            append("Carpeta para nuevas sesiones · "+dir+"\n");
        }catch(Exception e){
            Toast.makeText(this,"Carpeta sin cambiar · "+e.getMessage(),Toast.LENGTH_LONG).show();
        }
        showSteps=true;
    }
    private Button resetFolder(){
        Button reset=new Button(this);
        reset.setText("Volver a qpython/scripts3");
        reset.setOnClickListener(v->{
            if(config(this).exists() && !config(this).delete()){
                Toast.makeText(this,"No se pudo restablecer la carpeta",Toast.LENGTH_LONG).show();
                return;
            }
            showSteps=true;
            verifyAccess();
        });
        return reset;
    }
    private void guide(){
        if(!ready(this)){verifyAccess();return;}
        getPreferences(0).edit().putBoolean("guide117",true).apply();
        showSteps=false;
        if(dialog!=null)dialog.dismiss();
        File dir=current(this);
        String usage="\n\nInstalar prepara las herramientas que falten con internet. Si ya las tienes, pulsa Terminal para entrar en Ubuntu. Usa python nombre.py o python3 nombre.py. La carpeta se aplica al abrir una nueva sesión. Las sesiones abiertas mantienen su carpeta.";
        android.app.AlertDialog.Builder builder=new android.app.AlertDialog.Builder(this)
            .setTitle("2 de 2 · Scripts de Python")
            .setMessage(dir+"\n\nBuscando scripts…"+usage)
            .setNegativeButton("Elegir carpeta",(d,w)->pick());
        if(!dir.getPath().equals(SCRIPTS))builder.setView(resetFolder());
        if(setup.isEnabled())builder.setPositiveButton("Instalar",(d,w)->openTerminal(true));
        if(full.isEnabled())builder.setNeutralButton("Terminal",(d,w)->openTerminal(false));
        dialog=builder.show();
        android.app.AlertDialog shown=dialog;
        new Thread(()->{
            String info=ScriptFolder.summary(dir);
            runOnUiThread(()->{
                if(!closed && dialog==shown && shown.isShowing())shown.setMessage(dir+"\n\n"+info+usage);
            });
        }).start();
    }
    public void onCreate(Bundle b){
        super.onCreate(b);
        if(b==null && Intent.ACTION_SEND.equals(getIntent().getAction())){
            try{
                android.net.Uri incoming=getIntent().getParcelableExtra(Intent.EXTRA_STREAM);
                if(incoming!=null && "content".equals(incoming.getScheme()) &&
                    checkUriPermission(incoming,android.os.Process.myPid(),android.os.Process.myUid(),Intent.FLAG_GRANT_READ_URI_PERMISSION)==android.content.pm.PackageManager.PERMISSION_GRANTED)
                    shared=incoming;
            }catch(RuntimeException ignored){}
        }
        SessionService.channel(this);
        LinearLayout box=new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16),dp(14),dp(16),dp(10));
        LinearLayout banner=new LinearLayout(this);
        banner.setGravity(Gravity.CENTER_VERTICAL);
        ImageView logo=new ImageView(this);
        logo.setImageDrawable(getApplicationInfo().loadIcon(getPackageManager()));
        logo.setBackground(Ui.shape(this,Ui.PANEL,0,14));
        logo.setClipToOutline(true);
        banner.addView(logo,dp(48),dp(48));
        LinearLayout branding=new LinearLayout(this);
        branding.setOrientation(LinearLayout.VERTICAL);
        branding.setPadding(dp(12),0,dp(8),0);
        TextView title=Ui.text(this,getApplicationInfo().loadLabel(getPackageManager()).toString(),20,Ui.ACCENT);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        branding.addView(title);
        branding.addView(Ui.text(this,"Creador · 工V龱尺ㄚ㇌7  ·  "+Extras.installed(this),12,Ui.MUTED));
        banner.addView(branding,new LinearLayout.LayoutParams(0,-2,1));
        ImageButton notifications=new ImageButton(this);
        notifications.setImageResource(R.drawable.ic_session);
        notifications.setColorFilter(Ui.ACCENT);
        notifications.setBackground(Ui.touchable(this,Ui.shape(this,Ui.KEY,Ui.LINE,12),12));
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
        banner.addView(notifications,dp(48),dp(48));
        box.addView(banner);
        overview=Ui.text(this,"Preparando el entorno…",13,Ui.MUTED);
        overview.setPadding(dp(14),dp(11),dp(14),dp(11));
        overview.setBackground(Ui.shape(this,Ui.PANEL,Ui.LINE,12));
        box.addView(overview,Ui.below(this,-2,14));
        Button easy=Ui.primary(this,"▶   Modo fácil · ejecutar scripts",()->{if(ready(this))openEasy();else verifyAccess();});
        box.addView(easy,Ui.below(this,dp(54),12));
        full=Ui.primary(this,"Abrir terminal",()->openTerminal(false));
        full.setTextSize(17);
        full.setAlpha(0.45f);
        full.setEnabled(false);
        box.addView(full,Ui.below(this,dp(56),12));
        setup=Ui.button(this,"Instalar herramientas",this::confirmTools);
        setup.setEnabled(false);
        box.addView(setup,Ui.below(this,-2,8));
        LinearLayout pair=new LinearLayout(this);
        pair.addView(Ui.button(this,"Guía y carpeta",this::guide),new LinearLayout.LayoutParams(0,-1,1));
        LinearLayout.LayoutParams second=new LinearLayout.LayoutParams(0,-1,1);
        second.leftMargin=dp(8);
        pair.addView(Ui.button(this,"Archivos y copias",()->{if(ready(this))Extras.open(this);else verifyAccess();}),second);
        box.addView(pair,Ui.below(this,-2,8));
        TextView subtitle=Ui.text(this,"Consola básica",14,Ui.TEXT);
        subtitle.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(subtitle,Ui.below(this,-2,18));
        // On short screens the page scrolls: keep the log at a fixed height instead of its full length.
        scroll=new ScrollView(this){
            @Override protected void onMeasure(int width,int height){
                if(MeasureSpec.getMode(height)==MeasureSpec.UNSPECIFIED)
                    height=MeasureSpec.makeMeasureSpec(dp(150),MeasureSpec.EXACTLY);
                super.onMeasure(width,height);
            }
        };
        scroll.setBackground(Ui.shape(this,Ui.PANEL,Ui.LINE,12));
        scroll.setPadding(dp(12),dp(8),dp(12),dp(8));
        // The page also scrolls on short screens, so the console keeps its own gestures.
        scroll.setOnTouchListener((v,e)->{v.getParent().requestDisallowInterceptTouchEvent(scroll.canScrollVertically(1) || scroll.canScrollVertically(-1));return false;});
        log=Ui.text(this,"",13,Ui.TEXT);
        log.setTypeface(Typeface.MONOSPACE);
        log.setTextIsSelectable(true);
        scroll.addView(log);
        LinearLayout.LayoutParams console=Ui.below(this,0,8);
        console.weight=1;
        box.addView(scroll,console);
        command=new EditText(this);
        command.setSingleLine(true);
        command.setHint("Escribe un comando");
        command.setTypeface(Typeface.MONOSPACE);
        command.setTextSize(15);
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
        input.setPadding(0,dp(6),0,0);
        input.addView(command,new LinearLayout.LayoutParams(0,-2,1));
        Button enter=Ui.button(this,"↵",()->{
            if(command.isEnabled())command.onEditorAction(android.view.inputmethod.EditorInfo.IME_ACTION_SEND);
        });
        enter.setTextSize(20);
        enter.setContentDescription("Enviar comando");
        input.addView(enter,dp(58),dp(52));
        box.addView(input);
        ScrollView page=new ScrollView(this);
        page.setFillViewport(true);
        page.addView(box);
        setContentView(page);
        Extras.automatic(this);
        showSteps=!getPreferences(0).getBoolean("guide117",false);
        autoOpen=b==null && !showSteps;
    }
    private void prepareConsole(){
        append("Preparando Bash…\n");
        new Thread(()->{
            try{
                Bootstrap.install(getFilesDir(),getAssets());
                try {
                    append("Verificando Ubuntu 24.04…\n");
                    Bootstrap.offline(getFilesDir(),getAssets());
                    Bootstrap.network(this);
                    runOnUiThread(()->setup.setEnabled(true));
                    append("Ubuntu listo para abrir. Escribe exit en Ubuntu para volver a Bash.\n");
                } catch(Exception error){append("Ubuntu: "+error+"\n");}
                runOnUiThread(()->{
                    if(closed)return;
                    refreshOverview();
                    full.setEnabled(true);
                    full.setAlpha(1f);
                    if(!ready(this)){verifyAccess();return;}
                    if(showSteps)guide();
                    if(autoOpen && setup.isEnabled())enterIfReady();
                    else basic();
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
