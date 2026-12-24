package com.ivry37;
import java.io.*;
import java.nio.file.*;
public class ChoiceTest {
    public static void main(String[] args)throws Exception{
        File files=Files.createTempDirectory("ivchoice").toFile();
        String path="/root/.venvs/proyecto 1";
        File v=new File(files,"ivory/noble"+path);
        new File(v,"bin").mkdirs();
        new File(v,"pyvenv.cfg").createNewFile();
        Files.createSymbolicLink(new File(v,"bin/python3").toPath(),Paths.get("/usr/bin/python3"));
        File marker=new File(v,"paquete");marker.createNewFile();
        PythonChoice choice=new PythonChoice(files);
        assert choice.options().contains(path);
        assert !choice.valid("/root/../root/.venvs/proyecto 1");
        choice.select(path);
        assert new PythonChoice(files).current().equals(path);
        choice.select(PythonChoice.DEFAULT);
        assert new PythonChoice(files).current().equals(PythonChoice.DEFAULT);
        assert marker.exists();
        System.out.println("Entorno seleccionado, conservado y desactivado sin borrar paquetes");
    }
}
