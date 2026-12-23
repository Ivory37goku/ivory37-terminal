package com.ivry37;

import java.util.regex.*;

/** The release tag can be newer than the APK it carries, so compare the APK itself. */
final class Versions {
    private static final Pattern APK=Pattern.compile("Termux-Ivory37-([0-9]{1,6}(?:[.][0-9]{1,6}){1,3})[.]apk");
    static String fromApk(String name){
        Matcher m=APK.matcher(name);
        return m.matches()?m.group(1):null;
    }
    static int compare(String a,String b){
        String[] x=a.split("[.]"),y=b.split("[.]");
        for(int i=0;i<Math.max(x.length,y.length);i++){
            int n=Integer.compare(i<x.length?Integer.parseInt(x[i]):0,i<y.length?Integer.parseInt(y[i]):0);
            if(n!=0)return n;
        }
        return 0;
    }
}
