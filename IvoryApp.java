package com.ivry37;

public final class IvoryApp extends android.app.Application {
    public void onCreate(){
        super.onCreate();
        // Keep the existing terminal profile and isolate the dashboard/editor process.
        if(android.os.Build.VERSION.SDK_INT>=28 && getPackageName().equals(getProcessName()))
            android.webkit.WebView.setDataDirectorySuffix("studio");
    }
}
