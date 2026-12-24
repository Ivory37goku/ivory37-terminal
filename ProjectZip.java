package com.ivry37;

import java.io.*;
import java.nio.file.*;
import java.util.zip.*;

final class ProjectZip {
    private static final long LIMIT=256L*1024*1024;
    private static final int MAX=10000;
    private long bytes;
    private int count;
    private void copy(InputStream in,OutputStream out)throws IOException{
        int n;
        byte[] buf=new byte[32768];
        while((n=in.read(buf))!=-1){
            if((bytes+=n)>LIMIT)throw new IOException("El proyecto supera 256 MiB");
            out.write(buf,0,n);
        }
    }
    private void validate(String name)throws IOException{
        if(++count>MAX || name.length()>2000 || name.contains("\\") || name.startsWith("/") || name.contains("//"))
            throw new IOException("Nombre no válido o más de 10 000 entradas");
        String[] parts=name.split("/");
        if(parts.length>48 || parts.length==0)throw new IOException("Ruta demasiado profunda");
        for(String s:parts)if(s.isEmpty() || s.equals(".") || s.equals(".."))throw new IOException("Ruta ZIP no válida");
    }
    static final String MANIFEST=".ivory37-portable.json";
    void pack(File root,OutputStream stream)throws IOException{pack(root,stream,null);}
    void pack(File root,OutputStream stream,byte[] meta)throws IOException{
        try(ZipOutputStream zip=new ZipOutputStream(new BufferedOutputStream(stream))){
            if(meta!=null){
                if(new File(root,MANIFEST).exists())throw new IOException("Ya existe "+MANIFEST+" en la raíz");
                validate(MANIFEST);
                zip.putNextEntry(new ZipEntry(MANIFEST));
                copy(new ByteArrayInputStream(meta),zip);
                zip.closeEntry();
            }
            walk(root,"",zip);
            if(count==0)throw new IOException("La carpeta está vacía");
        }
    }
    private void walk(File dir,String prefix,ZipOutputStream zip)throws IOException{
        File[] list=dir.listFiles();
        if(list==null)throw new IOException("Carpeta inaccesible");
        for(File f:list){
            if(Files.isSymbolicLink(f.toPath()))throw new IOException("No se admiten enlaces simbólicos");
            boolean sub=f.isDirectory();
            String name=prefix+f.getName()+(sub?"/":"");
            validate(name);
            zip.putNextEntry(new ZipEntry(name));
            if(!sub){
                if(!f.isFile())throw new IOException("Tipo de archivo no admitido");
                try(InputStream in=Files.newInputStream(f.toPath(),LinkOption.NOFOLLOW_LINKS)){copy(in,zip);}
            }
            zip.closeEntry();
            if(sub)walk(f,name,zip);
        }
    }
    File restore(File dir,InputStream stream)throws IOException{
        File stage=Files.createTempDirectory(dir.toPath(),".ivory-").toFile();
        boolean ok=false;
        try{
            try(ZipInputStream zip=new ZipInputStream(new BufferedInputStream(stream))){
                ZipEntry entry;
                while((entry=zip.getNextEntry())!=null){
                    validate(entry.getName());
                    File dest=new File(stage,entry.getName());
                    if(!dest.getCanonicalPath().startsWith(stage.getCanonicalPath()+"/"))throw new IOException("Ruta fuera del proyecto");
                    Files.createDirectories((entry.isDirectory()?dest:dest.getParentFile()).toPath());
                    if(!entry.isDirectory()){
                        try(OutputStream out=Files.newOutputStream(dest.toPath(),StandardOpenOption.CREATE_NEW)){copy(zip,out);}
                    }else if(zip.read()!=-1)throw new IOException("Directorio ZIP con datos");
                    zip.closeEntry();
                }
            }
            if(count==0)throw new IOException("ZIP vacío o no válido");
            File result=new File(dir,"Restaurado-"+System.currentTimeMillis());
            Files.move(stage.toPath(),result.toPath());
            ok=true;
            return result;
        }finally{if(!ok)clean(stage);}
    }
    private void clean(File f){
        if(!Files.isSymbolicLink(f.toPath()) && f.isDirectory()){
            File[] files=f.listFiles();
            if(files!=null)for(File item:files)clean(item);
        }
        f.delete();
    }
}
