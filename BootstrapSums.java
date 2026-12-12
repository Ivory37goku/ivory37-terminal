package com.ivry37;

import android.content.res.AssetManager;
import java.io.*;
import java.nio.channels.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.util.*;

final class BootstrapSums {
    private static FileLock lock(FileChannel channel) throws IOException {
        FileLock held=channel.tryLock();
        if(held==null)throw new IOException("Espera a que termine APT en Bash y vuelve a abrir la app.");
        return held;
    }

    static void migrate(File usr,AssetManager assets) throws IOException {
        Path db=usr.toPath().resolve("var/lib/dpkg");
        if(!Files.isRegularFile(db.resolve("status"),LinkOption.NOFOLLOW_LINKS))return;
        if(!db.resolve("info").toRealPath().equals(usr.toPath().toRealPath().resolve("var/lib/dpkg/info")))
            throw new IOException("Ruta de metadatos de dpkg inválida");
        try(FileChannel frontend=FileChannel.open(db.resolve("lock-frontend"), StandardOpenOption.CREATE,StandardOpenOption.WRITE,LinkOption.NOFOLLOW_LINKS);
            FileLock first=lock(frontend);
            FileChannel backend=FileChannel.open(db.resolve("lock"), StandardOpenOption.CREATE,StandardOpenOption.WRITE,LinkOption.NOFOLLOW_LINKS);
            FileLock second=lock(backend);
            InputStream manifest=assets.open("ivory-sums.tsv")){
            apply(db,manifest);
        }
    }

    static void apply(Path db,InputStream manifest) throws IOException {
        Map<String,String> versions=new HashMap<>();
        String name=null, version=null;
        boolean installed=false;
        try(BufferedReader status=Files.newBufferedReader(db.resolve("status"))){
            String line;
            do {
                line=status.readLine();
                if(line==null || line.isEmpty()){
                    if(installed && name!=null && version!=null)versions.put(name,version);
                    name=null; version=null; installed=false;
                }else if(line.startsWith("Package: "))name=line.substring(9);
                else if(line.startsWith("Version: "))version=line.substring(9);
                else if(line.equals("Status: install ok installed"))installed=true;
            }while(line!=null);
        }
        try(BufferedReader in=new BufferedReader(new InputStreamReader(manifest,StandardCharsets.US_ASCII))){
            String line;
            while((line=in.readLine())!=null){
                String[] row=line.split("\\t",-1);
                if(row.length!=4 || !row[0].matches("[a-z0-9][a-z0-9+.-]*"))throw new IOException("Manifiesto inválido");
                if(!row[1].equals(versions.get(row[0])))continue;
                Path dest=db.resolve("info").resolve(row[0]+".md5sums");
                if(!Files.isRegularFile(dest,LinkOption.NOFOLLOW_LINKS) || Files.size(dest)>1024*1024)continue;
                byte[] hash;
                try{hash=MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(dest));}
                catch(NoSuchAlgorithmException e){throw new IOException(e);}
                String actual=String.format(Locale.ROOT,"%064x",new java.math.BigInteger(1,hash));
                if(!row[2].equals(actual))continue;
                Path tmp=Files.createTempFile(dest.getParent(),".ivory-",".tmp");
                try{
                    Files.write(tmp,Base64.getDecoder().decode(row[3]));
                    Files.move(tmp,dest,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
                }finally{Files.deleteIfExists(tmp);}
            }
        }
    }
}
