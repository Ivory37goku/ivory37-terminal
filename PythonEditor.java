package com.ivry37;

import android.text.*;
import android.text.style.ForegroundColorSpan;
import android.widget.*;
import java.util.*;
import java.util.regex.*;

final class PythonEditor implements TextWatcher {
    private static final String WORDS="and as assert async await break class continue def del elif else except False finally for from global if import in is lambda None nonlocal not or pass raise return True try while with yield print range len input str int float bool dict list set tuple enumerate zip open super self isinstance";
    private static final Pattern TOKENS=Pattern.compile("#[^\\n]*|\"(?:\\\\.|[^\"\\\\\\n])*\"|'(?:\\\\.|[^'\\\\\\n])*'|\\b(?:"
        +WORDS.replace(" ","|")+")\\b|\\b[0-9]+(?:[.][0-9]+)?\\b");
    private final EditText editor;
    private final LinearLayout row;
    private final Runnable update=this::refresh;
    PythonEditor(EditText text,LinearLayout row){
        this.editor=text;this.row=row;
        editor.addTextChangedListener(this);
        refresh();
    }
    public void beforeTextChanged(CharSequence t,int a,int b,int c){}
    public void onTextChanged(CharSequence t,int a,int b,int c){}
    public void afterTextChanged(Editable text){
        editor.removeCallbacks(update);
        editor.postDelayed(update,180);
    }
    private void refresh(){
        Editable text=editor.getText();
        row.removeAllViews();
        for(ForegroundColorSpan span:text.getSpans(0,text.length(),ForegroundColorSpan.class))text.removeSpan(span);
        int end=editor.getSelectionEnd(),start=end;
        while(start>0 && Character.isJavaIdentifierPart(text.charAt(start-1)))start--;
        String prefix=start<end?text.subSequence(start,end).toString():"";
        if(!prefix.isEmpty())for(String word:WORDS.split(" ")){
            if(!word.startsWith(prefix)||word.equals(prefix))continue;
            row.addView(Ui.button((android.app.Activity)editor.getContext(),word,()->{
                if(editor.getSelectionEnd()==end && text.toString().substring(0,end).endsWith(prefix))
                    text.insert(end,word.substring(prefix.length()));
            }),new LinearLayout.LayoutParams(0,-2,1));
            if(row.getChildCount()==3)break;
        }
        if(text.length()>32768)return;
        Matcher tokens=TOKENS.matcher(text);
        int count=0;
        while(tokens.find() && count++<1500){
            char c=text.charAt(tokens.start());
            int color=c=='#'?0xff91a3ba:c==39||c==34?0xff86efac:Character.isDigit(c)?0xffffbd77:0xffc7a6ff;
            text.setSpan(new ForegroundColorSpan(color),tokens.start(),tokens.end(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
    }
}
