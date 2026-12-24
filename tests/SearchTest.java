package com.ivry37;
import java.io.*;
import java.nio.file.*;
public class SearchTest {
    public static void main(String[] args)throws Exception{
        Path root=Files.createTempDirectory("iv-test");
        Path nested=Files.createDirectory(root.resolve("prueba"));
        Files.write(nested.resolve("demo.py"),"uno\nÁrbol\ndos\nÁRBOL".getBytes("UTF-8"));
        Files.write(Files.createDirectory(root.resolve(".ivory-papelera")).resolve("old.py"),"árbol".getBytes("UTF-8"));
        Files.createSymbolicLink(root.resolve("enlace"),nested);
        ProjectSearch search=new ProjectSearch();
        search.scan(root.toFile(),"árbol",true);
        assert search.results.size()==2;
        assert search.results.get(0).line==2 && search.results.get(1).line==4;
        ProjectSearch names=new ProjectSearch();
        names.scan(root.toFile(),".py",false);
        assert names.results.size()==1;
        Revisions rev=new Revisions(root.toFile(),"demo");
        for(int i=0;i<12;i++){rev.add("versión "+i);Thread.sleep(4);}
        assert rev.list().length==10;
        assert new String(Files.readAllBytes(rev.list()[0].toPath()),"UTF-8").equals("versión 11");
        System.out.println("Búsqueda, exclusiones, coincidencias y versiones OK");
    }
}
