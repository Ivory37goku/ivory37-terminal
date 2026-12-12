package com.ivry37;

import java.nio.file.*;

public class FolderTest {
    public static void main(String[] args) throws Exception {
        Path dir=Paths.get(args[0],"QPython","scripts3");
        assert ScriptFolder.check(dir.toFile());
        assert !ScriptFolder.validName("../script.py");
        assert !ScriptFolder.validName("-c.py");
        assert ScriptFolder.validName("mi script.py");
        Path script=ScriptFolder.importFile(dir.toFile(),"Pipwolf.py",new java.io.ByteArrayInputStream(new byte[]{42})).toPath();
        try{
            ScriptFolder.importFile(dir.toFile(),"Pipwolf.py",new java.io.ByteArrayInputStream(new byte[]{0}));
            throw new AssertionError("Se sobrescribió un archivo");
        }catch(FileAlreadyExistsException expected){}
        assert ScriptFolder.check(dir.toFile());
        assert !ScriptFolder.check(script.toFile());
        assert dir.toFile().list().length==1;
        assert Files.readAllBytes(script)[0]==42;
        if(!"root".equals(System.getProperty("user.name"))){
            assert dir.toFile().setWritable(false,false);
            assert !ScriptFolder.check(dir.toFile());
            assert dir.toFile().setWritable(true);
        }
        System.out.println("Carpeta, permisos y conservación de scripts verificados");
    }
}
