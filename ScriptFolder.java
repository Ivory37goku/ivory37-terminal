package com.ivry37;

import java.io.File;
import java.io.IOException;

final class ScriptFolder {
    static boolean validName(String s){
        return s!=null && s.endsWith(".py") && s.length()>3 && !s.startsWith("-") &&
            !s.matches("(?s).*[/\\\\:\\p{Cntrl}].*");
    }
    static boolean validPath(String path){
        if(!path.matches("/storage/(emulated/0|[A-Fa-f0-9]{4}-[A-Fa-f0-9]{4})/[^:\\p{Cntrl}]+"))return false;
        for(String part:path.substring(1).split("/",-1)){
            if(part.isEmpty() || part.equals(".") || part.equals(".."))return false;
        }
        return true;
    }
    static File resolve(String id) throws IOException {
        int sep=id.indexOf(':');
        if(sep>0){
            String volume=id.substring(0,sep);
            String base=volume.equals("primary")?"emulated/0":volume;
            String path="/storage/"+base+"/"+id.substring(sep+1);
            if(validPath(path) && new File(path).getCanonicalPath().equals(path))return new File(path);
        }
        throw new IOException("Elige una subcarpeta local válida.");
    }
    static String summary(File folder){
        int count=0;
        java.util.TreeSet<String> preview=new java.util.TreeSet<>();
        try(java.nio.file.DirectoryStream<java.nio.file.Path> entries=java.nio.file.Files.newDirectoryStream(folder.toPath())){
            for(java.nio.file.Path path:entries){
                String name=path.getFileName().toString();
                if(!validName(name) || !path.toFile().isFile() || !path.toFile().canRead())continue;
                count++;
                preview.add(name);
                if(preview.size()>4)preview.pollLast();
            }
        }catch(IOException | java.nio.file.DirectoryIteratorException | SecurityException ex){
            return "No se pudo leer la carpeta. Comprueba el almacenamiento o elige otra.";
        }
        if(count==0)return "No se ven scripts aquí. Elige la carpeta donde están tus archivos .py.";
        StringBuilder text=new StringBuilder("Scripts visibles · ").append(count);
        for(String name:preview)text.append("\n").append(name);
        return text.toString();
    }
    static boolean check(File folder){
        try{
            if(!folder.isDirectory() && !folder.mkdirs() && !folder.isDirectory())return false;
            if(!folder.canExecute() || !folder.canRead() || !folder.canWrite())return false;
            try(java.nio.file.DirectoryStream<java.nio.file.Path> entries=java.nio.file.Files.newDirectoryStream(folder.toPath())){
                entries.iterator().hasNext();
            }
            File probe=File.createTempFile(".ivory-access-", ".tmp",folder);
            return probe.delete();
        }catch(IOException | java.nio.file.DirectoryIteratorException | SecurityException ex){return false;}
    }
}
