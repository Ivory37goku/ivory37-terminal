#!/bin/bash
set -eu
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
cat >"$tmp/Log.java" <<'JAVA'
package android.util;
public class Log { public static int w(String a,String b,Throwable c){throw new AssertionError(c);} }
JAVA
cat >"$tmp/Probe.java" <<'JAVA'
package com.ivry37;
import java.io.*;
import java.nio.file.*;
class SessionService {
  File base;
  String result;
  File getFilesDir(){return base;}
  void aptState(String a,String b,boolean done){}
  void aptState(String a,String b,boolean done,String type){result=type;}
}
class Main {
  static int held, apt;
  static int lockOwner(int index){return index==4?held:index==0?apt:0;}
}
class Probe {
 public static void main(String[] args)throws Exception{
    SessionService s=new SessionService();
    s.base=new File(args[0]);
    Path f=Files.createDirectories(s.base.toPath().resolve("ivory")).resolve("tools-state");
    Files.write(f,"123 running".getBytes());
    AptMonitor m=new AptMonitor(s);
    java.lang.reflect.Method poll=AptMonitor.class.getDeclaredMethod("poll");
    poll.setAccessible(true);
    assert m.busy();
    Main.held=1;
    for(int i=0;i<5;i++)poll.invoke(m);
    assert m.busy() && s.result==null;
    Main.held=0;
    for(int i=0;i<3;i++)poll.invoke(m);
    assert !m.busy() && "error".equals(s.result);
    m.markStarting();
    assert m.busy();
    Files.write(f,"456 running".getBytes());
    Main.held=1;
    poll.invoke(m);
    Files.write(f,"456 ok".getBytes());
    Main.held=0;
    poll.invoke(m);
    assert !m.busy() && "ok".equals(s.result);
    java.lang.reflect.Method delay=AptMonitor.class.getDeclaredMethod("nextDelaySeconds");
    delay.setAccessible(true);
    for(int i=0;i<4;i++)assert (int)delay.invoke(m)==3;
    assert (int)delay.invoke(m)==12;
    Main.apt=42;
    assert m.busy(); // a lock acquired between polls prevents closing the session
    poll.invoke(m);
    assert (int)delay.invoke(m)==3;
    Main.apt=0;
    for(int i=0;i<2;i++){
        poll.invoke(m);
        assert m.busy() && (int)delay.invoke(m)==3;
    }
    poll.invoke(m);
    assert !m.busy();
    Main.held=1;
    assert m.busy();
    Main.held=0;
    m.markStarting();
    for(int i=0;i<6;i++)assert (int)delay.invoke(m)==3;
    m.stop();
 }
}
JAVA
javac -d "$tmp" "$tmp/Probe.java" "$tmp/Log.java" AptMonitor.java
java -ea -cp "$tmp" com.ivry37.Probe "$tmp"
