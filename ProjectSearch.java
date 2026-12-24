package com.ivry37;

import java.io.*;
import java.util.*;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.regex.Pattern;

final class ProjectSearch {
    static final class Hit {
        final File file;
        final String label;
        final int line;
        Hit(File file,String path,int line){this.file=file;this.line=line;label=path+(line>0?" · L"+line:"");}
    }
    final ArrayList<Hit> results=new ArrayList<>();
    boolean limited;
    private int visited;
    private long remaining=32L*1024*1024;
    void scan(File root,String query,boolean content)throws IOException{
        if(query.trim().isEmpty())throw new IOException("Escribe un texto para buscar");
        Pattern pattern=Pattern.compile(query,Pattern.LITERAL|Pattern.CASE_INSENSITIVE|Pattern.UNICODE_CASE);
        Path start=root.toPath();
        Files.walkFileTree(start,new SimpleFileVisitor<Path>(){
            public FileVisitResult preVisitDirectory(Path path,BasicFileAttributes attrs){
                String name=path.getFileName().toString();
                if(!path.equals(start) && Arrays.asList(".git",".ivory-papelera","node_modules",".venv","__pycache__").contains(name))return FileVisitResult.SKIP_SUBTREE;
                return check();
            }
            private FileVisitResult check(){
                if(Thread.currentThread().isInterrupted() || ++visited>10000 || results.size()>=150){
                    limited=true;return FileVisitResult.TERMINATE;
                }
                return FileVisitResult.CONTINUE;
            }
            public FileVisitResult visitFileFailed(Path file,IOException e){limited=true;return FileVisitResult.CONTINUE;}
            public FileVisitResult visitFile(Path file,BasicFileAttributes attrs){
                if(!attrs.isRegularFile())return check();
                String path=start.relativize(file).toString();
                if(!content){
                    if(pattern.matcher(file.getFileName().toString()).find())results.add(new Hit(file.toFile(),path,0));
                }else if(attrs.size()<=TextFile.LIMIT){
                    remaining-=attrs.size();
                    if(remaining<0){limited=true;return FileVisitResult.TERMINATE;}
                    try{
                        String text=TextFile.open(root,file.toFile()).text;
                        int n=0;
                        for(String line:text.split("\n",-1)){
                            n++;
                            if(pattern.matcher(line).find()){
                                results.add(new Hit(file.toFile(),path,n));
                                if(results.size()>=150)break;
                            }
                        }
                    }catch(IOException ignored){}
                }
                return check();
            }
        });
    }
}
