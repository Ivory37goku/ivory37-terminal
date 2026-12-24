package com.ivry37;
import java.io.*;
import java.nio.file.*;
public class PortableTest {
    public static void main(String[] args)throws Exception{
        File root=Files.createTempDirectory("iv-source").toFile();
        File dest=Files.createTempDirectory("iv-target").toFile();
        Files.write(root.toPath().resolve("app.py"),"print(123)".getBytes("UTF-8"));
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        byte[] manifest="{\"format\":1}".getBytes("UTF-8");
        new ProjectZip().pack(root,bytes,manifest);
        File restored=new ProjectZip().restore(dest,new ByteArrayInputStream(bytes.toByteArray()));
        assert new File(restored,"app.py").length()==10;
        assert java.util.Arrays.equals(manifest,Files.readAllBytes(restored.toPath().resolve(ProjectZip.MANIFEST)));
        System.out.println("Copia portátil restaurada en carpeta independiente");
    }
}
