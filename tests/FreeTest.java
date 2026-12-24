package com.ivry37;
public class FreeTest {
    public static void main(String[] args)throws Exception{
        for(String model:new String[]{FreeAssistant.AUTO,FreeAssistant.NVIDIA})
            assert FreeAssistant.body(model,"prueba").getString("model").equals(model);
        try{FreeAssistant.body("other","prueba");throw new AssertionError();}
        catch(IllegalArgumentException expected){}
        assert FreeAssistant.response(200,"{\"choices\":[{\"message\":{\"content\":\"respuesta\"}}]}").endsWith("respuesta");
        assert FreeAssistant.response(200,"{\"choices\":[{\"message\":{\"content\":null}}]}").contains("no devolvió");
        for(int code:new int[]{401,402,403,404,429,503})assert !FreeAssistant.response(code,"").isEmpty();
        System.out.println("Lista de modelos gratuitos y respuestas simuladas OK");
    }
}
