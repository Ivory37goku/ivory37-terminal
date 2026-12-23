package com.ivry37;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.*;
import java.nio.file.*;

/** Small UTF-8 files edited inside the project. A failed save keeps the original. */
final class TextFile {
    static final int LIMIT=256*1024;
    final File file;
    String text;
    private byte[] original;
    private TextFile(File file){this.file=file;}
    static boolean validName(String s){
        return s!=null && !s.isEmpty() && s.length()<=120 && !s.startsWith("-") && s.equals(s.trim()) &&
            !s.equals(".") && !s.equals("..") && !s.matches("(?s).*[/\\\\:*?\"<>|\\p{Cntrl}].*");
    }
    static void inside(File root,File file)throws IOException{
        if(Files.isSymbolicLink(file.toPath()) || !file.getCanonicalFile().toPath().startsWith(root.getCanonicalFile().toPath()))
            throw new IOException("El archivo está fuera del proyecto");
    }
    private static byte[] read(File file)throws IOException{
        if(!Files.isRegularFile(file.toPath(),LinkOption.NOFOLLOW_LINKS))throw new IOException("El archivo ya no está disponible");
        if(file.length()>LIMIT)throw new IOException("El editor admite archivos de hasta 256 KiB");
        return Files.readAllBytes(file.toPath());
    }
    static TextFile open(File root,File file)throws IOException{
        inside(root,file);
        TextFile t=new TextFile(file);
        t.original=read(file);
        try{t.text=StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(t.original)).toString();}
        catch(CharacterCodingException e){throw new IOException("El editor solo admite texto UTF-8");}
        if(t.text.indexOf(0)>=0)throw new IOException("El editor solo admite texto UTF-8");
        return t;
    }
    static File create(File root,File folder,String name)throws IOException{
        if(!validName(name))throw new IOException("Usa un nombre sin barras ni símbolos especiales");
        File file=new File(folder,name);
        inside(root,file);
        try{Files.createFile(file.toPath());}
        catch(FileAlreadyExistsException e){throw new IOException("Ya existe un archivo con ese nombre");}
        return file;
    }
    void save(File root,String next)throws IOException{
        inside(root,file);
        if(!java.util.Arrays.equals(read(file),original))
            throw new IOException("Otro programa cambió el archivo. Copia tu texto y vuelve a abrirlo");
        byte[] data=next.getBytes(StandardCharsets.UTF_8);
        if(data.length>LIMIT)throw new IOException("El editor admite archivos de hasta 256 KiB");
        File tmp=File.createTempFile(".ivory-edit-", ".tmp",file.getParentFile());
        try{
            try(FileOutputStream out=new FileOutputStream(tmp)){out.write(data);out.getFD().sync();}
            Files.move(tmp.toPath(),file.toPath(),StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);
        }finally{tmp.delete();}
        original=data;
        text=next;
    }
    /** Shell command for a script, or null when the file cannot be run directly. */
    static String command(File file){
        String name=file.getName().toLowerCase(java.util.Locale.ROOT);
        String program=name.endsWith(".py")?"python":name.endsWith(".sh")?"bash":name.endsWith(".js") || name.endsWith(".mjs") || name.endsWith(".cjs")?"node":null;
        return program==null?null:program+" '"+file.getPath().replace("'","'\\''")+"'";
    }
}
