package com.ivry37;
import android.app.*;
import android.os.*;
import android.view.*;
import android.hardware.biometrics.BiometricPrompt;
import java.io.File;

public abstract class LockedScreen extends Activity {
    private boolean prompting;
    private CancellationSignal cancel;
    File gate(){return new File(getFilesDir(),"lock-on");}
    protected void onStart(){
        super.onStart();
        if(gate().exists() && !prompting)authenticate(false);
    }
    protected void onStop(){
        if(gate().exists())getWindow().getDecorView().setVisibility(View.INVISIBLE);
        super.onStop();
    }
    void authenticate(boolean enable){
        if(Build.VERSION.SDK_INT<28 || prompting)return;
        prompting=true;
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        getWindow().getDecorView().setVisibility(View.INVISIBLE);
        cancel=new CancellationSignal();
        BiometricPrompt.Builder b=new BiometricPrompt.Builder(this).setTitle("Desbloquear Ivory37");
        if(Build.VERSION.SDK_INT>=29)b.setDeviceCredentialAllowed(true);
        else b.setNegativeButton("Cancelar",getMainExecutor(),(d,w)->failed(enable));
        b.build().authenticate(cancel,getMainExecutor(),new BiometricPrompt.AuthenticationCallback(){
            public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result){
                prompting=false;
                if(enable)try{gate().createNewFile();}catch(Exception e){android.widget.Toast.makeText(LockedScreen.this,"No se pudo activar el bloqueo",1).show();}
                getWindow().getDecorView().setVisibility(View.VISIBLE);
            }
            public void onAuthenticationError(int code,CharSequence error){
                android.widget.Toast.makeText(LockedScreen.this,error,1).show();
                failed(enable);
            }
        });
    }
    private void failed(boolean enable){
        prompting=false;
        if(enable)getWindow().getDecorView().setVisibility(View.VISIBLE);
        else finishAndRemoveTask();
    }
    protected void onDestroy(){if(cancel!=null)cancel.cancel();super.onDestroy();}
}
