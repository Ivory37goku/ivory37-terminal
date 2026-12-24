package com.ivry37;

import java.io.*;
import java.net.*;
import org.json.*;

final class FreeAssistant {
    static final String AUTO="openrouter/free";
    static final String NVIDIA="nvidia/nemotron-3-super-120b-a12b:free";
    static JSONObject body(String model,String question)throws JSONException{
        if(!AUTO.equals(model) && !NVIDIA.equals(model))throw new IllegalArgumentException("Modelo no gratuito");
        JSONArray messages=new JSONArray()
            .put(new JSONObject().put("role","system").put("content","Ayuda con Python, Ubuntu y Android. Responde en español, explica errores y no pidas contraseñas ni claves."))
            .put(new JSONObject().put("role","user").put("content",question));
        return new JSONObject().put("model",model).put("stream",false).put("max_tokens",3072).put("messages",messages);
    }
    static String response(int code,String data)throws JSONException{
        if(code==401 || code==403)return "Acceso rechazado. Comprueba la clave de OpenRouter y los permisos de privacidad de tu cuenta.";
        if(code==429)return "Cuota gratuita agotada o demasiadas consultas. Espera antes de volver a probar.";
        if(code==402)return "La cuenta no tiene acceso gratuito disponible. No se cambiará a un modelo de pago.";
        if(code==404 || code==503)return "Modelo sin disponibilidad. Prueba Automático gratis o inténtalo más tarde.";
        if(code!=200)return "OpenRouter devolvió HTTP "+code+". No se reenvió la consulta.";
        JSONObject json=new JSONObject(data);
        if(json.has("error"))return "El proveedor no pudo completar la consulta. Prueba de nuevo más tarde.";
        JSONObject message=json.getJSONArray("choices").getJSONObject(0).getJSONObject("message");
        String text=message.isNull("content")?"":message.optString("content","").trim();
        if(text.isEmpty())return "El modelo no devolvió texto. Prueba una consulta más breve o cambia de modelo gratuito.";
        return json.optString("model","OpenRouter")+"\n\n"+text;
    }
    static String request(String model,String token,String question)throws Exception{
        HttpURLConnection c=(HttpURLConnection)new URL("https://openrouter.ai/api/v1/chat/completions").openConnection();
        c.setRequestMethod("POST");c.setDoOutput(true);c.setInstanceFollowRedirects(false);
        c.setConnectTimeout(15000);c.setReadTimeout(90000);
        c.setRequestProperty("Content-Type","application/json");
        c.setRequestProperty("Authorization","Bearer "+token);
        try{
            try(OutputStream out=c.getOutputStream()){out.write(body(model,question).toString().getBytes("UTF-8"));}
            int code=c.getResponseCode();
            if(code!=200)return response(code,"");
            StringBuilder buf=new StringBuilder();
            try(Reader in=new InputStreamReader(c.getInputStream(),"UTF-8")){
                char[] b=new char[4096];int n;
                while((n=in.read(b))>0){
                    if(buf.length()+n>1048576)throw new IOException();
                    buf.append(b,0,n);
                }
            }
            return response(code,buf.toString());
        }finally{c.disconnect();}
    }
}
