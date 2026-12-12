package com.ivry37;

import java.nio.file.*;

public class FolderTest {
    public static void main(String[] args) throws Exception {
        Path dir=Paths.get(args[0],"qpython","scripts3");
        assert ScriptFolder.check(dir.toFile());
        assert !ScriptFolder.validName("../script.py");
        assert !ScriptFolder.validName("-c.py");
        assert ScriptFolder.validName("mi script.py");
        assert ScriptFolder.resolve("primary:qpython/scripts3").getPath().equals("/storage/emulated/0/qpython/scripts3");
        assert ScriptFolder.resolve("primary:Mis scripts/á").getName().equals("á");
        assert ScriptFolder.validPath("/storage/ABCD-1234/Proyectos");
        assert !ScriptFolder.validPath("/storage/emulated/0/../private");
        assert !ScriptFolder.validPath("/storage/emulated/0/bad\nname");
        assert !ScriptFolder.validPath("/storage/emulated/0/");
        Path script=Files.write(dir.resolve("Pipwolf.py"),new byte[]{42});
        assert ScriptFolder.check(dir.toFile());
        assert !ScriptFolder.check(script.toFile());
        assert dir.toFile().list().length==1;
        assert Files.readAllBytes(script)[0]==42;
        assert ScriptFolder.summary(dir.toFile()).contains("Pipwolf.py");
        assert ScriptFolder.summary(dir.resolve("missing").toFile()).contains("No se pudo leer");
        for(int i=1;i<=5;i++)Files.createFile(dir.resolve(i+".py"));
        assert ScriptFolder.summary(dir.toFile()).equals("Scripts visibles · 6\n1.py\n2.py\n3.py\n4.py");
        if(!"root".equals(System.getProperty("user.name"))){
            assert dir.toFile().setWritable(false,false);
            assert !ScriptFolder.check(dir.toFile());
            assert dir.toFile().setWritable(true);
        }
        System.out.println("Carpeta, permisos y conservación de scripts verificados");
    }
}
