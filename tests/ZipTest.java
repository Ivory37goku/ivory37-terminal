package com.ivry37;
import java.io.*;
import java.nio.file.*;
import java.util.zip.*;
public class ZipTest {
    public static void main(String[] args)throws Exception{
        File root=Files.createDirectory(Paths.get(args[0],"fotos á")).toFile();
        Files.write(root.toPath().resolve("hola.py"),new byte[]{42});
        Files.createDirectory(root.toPath().resolve("vacío"));
        ByteArrayOutputStream data=new ByteArrayOutputStream();
        new ProjectZip().pack(root,data);
        File dest=new ProjectZip().restore(root,new ByteArrayInputStream(data.toByteArray()));
        assert new File(dest,"vacío").isDirectory();
        assert Files.readAllBytes(dest.toPath().resolve("hola.py"))[0]==42;
        data.reset();
        try(ZipOutputStream z=new ZipOutputStream(data)){z.putNextEntry(new ZipEntry("../hola.py"));z.write(0);}
        try{new ProjectZip().restore(root,new ByteArrayInputStream(data.toByteArray()));throw new AssertionError();}
        catch(IOException expected){}
        assert root.list().length==3 && Files.readAllBytes(root.toPath().resolve("hola.py"))[0]==42;
    }
}
