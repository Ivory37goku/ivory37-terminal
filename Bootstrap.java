package com.ivry37;
import android.system.Os;
import java.io.*;
import java.nio.file.Files;
import java.util.zip.*;
final class Bootstrap {
    static boolean primary(File base) {
        String path=base.getAbsolutePath();
        return path.equals("/data/user/0/com.ivry37/files") || path.equals("/data/data/com.ivry37/files");
    }
    private static void update(File usr,android.content.res.AssetManager assets,String name,String path,int mode) throws Exception {
        File dest=new File(usr,path);
        File tmp=File.createTempFile("ivory-", ".tmp",dest.getParentFile());
        try {
            try(InputStream in=assets.open(name); OutputStream out=new FileOutputStream(tmp)){
                byte[] buf=new byte[8192];
                int n;
                while((n=in.read(buf))>0)out.write(buf,0,n);
            }
            Os.chmod(tmp.getPath(),mode);
            Os.rename(tmp.getPath(),dest.getPath());
        } finally {tmp.delete();}
    }
    static synchronized void install(File base, android.content.res.AssetManager assets) throws Exception {
        File usr=new File(base,"usr"), home=new File(base,"home");
        if(!primary(base))
            throw new IOException("Usa el perfil principal de Android");
        home.mkdirs();
        if(usr.exists()) {
            if(!new File(usr,"bin/bash").canExecute()) throw new IOException("Falta usr/bin/bash o no tiene permiso de ejecución");
            File marker=new File(base,"pkg-fix-19");
            if(!marker.exists()){
                update(usr,assets,"ivory-dpkg","bin/ivory-dpkg",0700);
                update(usr,assets,"reparar-ubuntu","bin/reparar-ubuntu",0700);
                update(usr,assets,"99ivory","etc/apt/apt.conf.d/99ivory",0600);
                BootstrapSums.migrate(usr,assets);
                marker.createNewFile();
            }
            return;
        }
        File stage=Files.createTempDirectory(base.toPath(),"setup").toFile();
        try(ZipInputStream zip=new ZipInputStream(assets.open("bootstrap.zip"))){
            ZipEntry e;
            byte[] buf=new byte[32768];
            while((e=zip.getNextEntry())!=null){
                File f=new File(stage,e.getName());
                if(!f.getCanonicalPath().startsWith(stage.getCanonicalPath()+"/")) throw new IOException("Ruta inválida");
                if(e.isDirectory()){f.mkdirs();continue;}
                f.getParentFile().mkdirs();
                try(OutputStream out=new FileOutputStream(f)){
                    int n;
                    while((n=zip.read(buf))>0) out.write(buf,0,n);
                }
                if(e.getName().matches("(bin|libexec|lib/apt|lib/dpkg)/.*")) Os.chmod(f.getPath(),0700);
            }
        }
        for(String line:Files.readAllLines(new File(stage,"SYMLINKS.txt").toPath())){
            String[] pair=line.split("←",2);
            File link=new File(stage,pair[1]);
            link.getParentFile().mkdirs();
            Os.symlink(pair[0],link.getPath());
        }
        new File(stage,"tmp").mkdirs();
        File rc=new File(home,".bashrc");
        if(!rc.exists()) try(InputStream in=assets.open("bashrc")){Files.copy(in,rc.toPath());}
        if(!new File(stage,"bin/bash").canExecute())throw new IOException("No se pudo preparar Bash");
        Os.rename(stage.getPath(),usr.getPath());
    }
    static void network(android.content.Context ctx){
        File dir=new File(ctx.getFilesDir(),"ivory");
        if(!dir.isDirectory())return;
        try{
            android.net.ConnectivityManager cm=ctx.getSystemService(android.net.ConnectivityManager.class);
            android.net.LinkProperties links=cm.getLinkProperties(cm.getActiveNetwork());
            StringBuilder dns=new StringBuilder();
            if(links!=null)for(java.net.InetAddress ip:links.getDnsServers()){
                if(!ip.isAnyLocalAddress() && !ip.isLoopbackAddress())
                    dns.append("nameserver ").append(ip.getHostAddress()).append("\n");
            }
            dns.append("options timeout:3 attempts:2\n");
            File target=new File(dir,"resolv.conf");
            byte[] data=dns.toString().getBytes("UTF-8");
            if(target.isFile() && target.length()==data.length &&
                    java.util.Arrays.equals(data,Files.readAllBytes(target.toPath())))return;
            File tmp=File.createTempFile("dns-", ".tmp",dir);
            try {
                Files.write(tmp.toPath(),data);
                Os.rename(tmp.getPath(),target.getPath());
            } finally { tmp.delete(); }
        }catch(Exception e){android.util.Log.w("Ivory","No se pudo leer el DNS de Android",e);}
    }

    static synchronized void offline(File base, android.content.res.AssetManager assets) throws Exception {
        File dir=new File(base,"ivory"), usr=new File(base,"usr");
        dir.mkdirs();
        File sessionMarker=new File(dir,"venv-1281");
        if(!sessionMarker.isFile() || !new File(dir,"venv-session").isFile()){
            update(dir,assets,"venv-session","venv-session",0600);
            update(usr,assets,"ubuntu","bin/ubuntu",0700);
            sessionMarker.createNewFile();
        }
        File marker=new File(dir,"version-126");
        if(!marker.exists() || !new File(dir,"dev-tools").isFile() || !new File(dir,"python-env").isFile() || !new File(usr,"etc/profile.d/ivory-scripts.sh").isFile() || !new File(dir,"resolve").canExecute() || !new File(dir,"proot").canExecute() || !new File(dir,"loader").canExecute()
                || !new File(usr,"bin/ubuntu").canExecute()){
            update(dir,assets,"dev-tools","dev-tools",0600);
            update(dir,assets,"python-env","python-env",0600);
            update(dir,assets,"ivory-proot","proot",0700);
            update(dir,assets,"ivory-loader","loader",0700);
            update(dir,assets,"ivory-resolve","resolve",0700);
            update(usr,assets,"ubuntu","bin/ubuntu",0700);
            new File(usr,"etc/profile.d").mkdirs();
            update(usr,assets,"scripts.sh","etc/profile.d/ivory-scripts.sh",0600);
            update(usr,assets,"reparar-ubuntu","bin/reparar-ubuntu",0700);
            File rc=new File(base,"home/.bashrc");
            if(rc.isFile() && rc.length()<1048576 && !Files.isSymbolicLink(rc.toPath())){
                String old;
                try(InputStream in=assets.open("bashrc-v13"); ByteArrayOutputStream buf=new ByteArrayOutputStream()){
                    int c;
                    while((c=in.read())!=-1)buf.write(c);
                    old=buf.toString("UTF-8");
                }
                String fn=old.substring(old.indexOf("ubuntu() {"),old.indexOf("\n}\n")+3);
                String current=new String(Files.readAllBytes(rc.toPath()),"UTF-8");
                if(current.contains(fn)){
                    File backup=new File(dir,"bashrc-before-17");
                    if(!backup.exists())Files.copy(rc.toPath(),backup.toPath());
                    File tmp=File.createTempFile("bashrc-", ".tmp",dir);
                    Files.write(tmp.toPath(),current.replace(fn,"").getBytes("UTF-8"));
                    Os.rename(tmp.getPath(),rc.getPath());
                }
            }
            marker.createNewFile();
        }
        File dns=new File(dir,"resolv.conf");
        dns.createNewFile();
        File archive=new File(dir,"noble.tar.xz");
        if(!new File(dir,"noble").isDirectory()){
            if(dir.getUsableSpace()<480L*1024*1024)throw new IOException("Libera 480 MB para preparar Ubuntu y vuelve a abrir la app.");
            if(!archive.exists() || !verified(archive))
                update(dir,assets,"noble.tar.xz","noble.tar.xz",0600);
        }
    }

    private static boolean verified(File archive)throws Exception{
        java.security.MessageDigest md=java.security.MessageDigest.getInstance("SHA-256");
        try(InputStream in=new FileInputStream(archive)){
            byte[] buf=new byte[65536];int n;
            while((n=in.read(buf))>0)md.update(buf,0,n);
        }
        return new java.math.BigInteger(1,md.digest()).toString(16).equals("91acaa786b8e2fbba56a9fd0f8a1188cee482b5c7baeed707b29ddaa9a294daa");
    }
}
