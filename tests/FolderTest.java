package com.ivry37;

import java.nio.file.*;

public class FolderTest {
    public static void main(String[] args) throws Exception {
        Path dir=Paths.get(args[0],"QPython","scripts3");
        assert ScriptFolder.check(dir.toFile());
        assert !ScriptFolder.validName("../script.py");
        assert !ScriptFolder.validName("-c.py");
        assert ScriptFolder.validName("mi script.py");
        Path nested=Files.createDirectory(dir.resolve("scripts3"));
        Files.createFile(nested.resolve("Pipwolf.py"));
        assert ScriptFolder.preferred(dir.toFile()).equals(nested.toFile());
        Path script=dir.resolve("Pipwolf.py");
        Files.write(script,new byte[]{42});
        assert ScriptFolder.check(dir.toFile());
        assert !ScriptFolder.check(script.toFile());
        assert dir.toFile().list().length==2;
        assert ScriptFolder.preferred(dir.toFile()).equals(dir.toFile());
        assert Files.readAllBytes(script)[0]==42;
        if(!"root".equals(System.getProperty("user.name"))){
            assert dir.toFile().setWritable(false,false);
            assert !ScriptFolder.check(dir.toFile());
            assert dir.toFile().setWritable(true);
        }
        System.out.println("Carpeta, permisos y conservación de scripts verificados");
    }
}
