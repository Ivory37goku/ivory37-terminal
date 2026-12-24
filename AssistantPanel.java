package com.ivry37;

import android.app.*;
import android.content.*;
import android.text.InputType;
import android.view.*;
import android.widget.*;

final class AssistantPanel {
    static void show(Activity a){
        LinearLayout form=new LinearLayout(a);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(32,16,32,16);
        Spinner providers=new Spinner(a);
        providers.setAdapter(new ArrayAdapter<String>(a,android.R.layout.simple_spinner_dropdown_item,
            new String[]{"NVIDIA Nemotron 3 Super · gratis","Automático · solo modelos gratis"}));
        form.addView(providers);
        TextView info=new TextView(a);
        info.setText("OpenRouter · Uso gratuito con límites. El proveedor puede registrar las consultas. No incluyas información privada. Solo se envía la consulta al pulsar Enviar.");
        form.addView(info);
        form.addView(Ui.button(a,"Obtener clave de OpenRouter ↗",()->{
            try{a.startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse("https://openrouter.ai/settings/keys")));}
            catch(ActivityNotFoundException e){Toast.makeText(a,"Abre openrouter.ai/settings/keys en tu navegador",1).show();}
        }));
        EditText key=new EditText(a),question=new EditText(a);
        key.setHint("Clave temporal de OpenRouter");
        key.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
        key.setSaveEnabled(false);key.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        question.setHint("Pega un error o pregunta cómo usar Python…");question.setMinLines(3);
        form.addView(key);form.addView(question);
        Button send=Ui.primary(a,"Enviar",()->{});form.addView(send);
        TextView answer=new TextView(a);answer.setTextIsSelectable(true);form.addView(answer);
        ScrollView scroll=new ScrollView(a);scroll.addView(form);
        AlertDialog dialog=new AlertDialog.Builder(a).setTitle("Asistente gratuito").setView(scroll).setNegativeButton("Cerrar",null).create();
        dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        dialog.setOnDismissListener(d->key.setText(""));
        dialog.show();
        send.setOnClickListener(v->{
            String token=key.getText().toString().trim(),q=question.getText().toString().trim();
            if(!token.startsWith("sk-or-") || token.matches("(?s).*\\s.*")){answer.setText("Introduce una clave de OpenRouter. No uses la de otro proveedor.");return;}
            if(q.isEmpty() || q.length()>24000){answer.setText("Escribe una consulta de hasta 24 000 caracteres.");return;}
            if(q.contains(token)){answer.setText("Quita la clave del texto de tu consulta.");return;}
            String model=providers.getSelectedItemPosition()==0?FreeAssistant.NVIDIA:FreeAssistant.AUTO;
            send.setEnabled(false);answer.setText("Consultando…");
            new Thread(()->{
                String reply;
                try{reply=FreeAssistant.request(model,token,q);}
                catch(java.net.SocketTimeoutException e){reply="Tiempo agotado. Prueba una consulta más corta.";}
                catch(Exception e){reply="No se pudo leer la respuesta. Revisa la conexión o prueba Automático gratis.";}
                final String message=reply;
                a.runOnUiThread(()->{
                    if(dialog.isShowing()&&!a.isDestroyed()){
                        answer.setText(message);send.setEnabled(true);
                        scroll.post(()->scroll.smoothScrollTo(0,answer.getTop()));
                    }
                });
            },"assistant").start();
        });
    }
}
