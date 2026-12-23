package com.ivry37;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;

/** Colours and controls shared by the native screens. */
final class Ui {
    static final int BG=0xff080d18,PANEL=0xff0f1729,KEY=0xff1a263e,LINE=0xff2b3956;
    static final int TEXT=0xffe1eaff,MUTED=0xffa6b1cc,ACCENT=0xff54ffdb,WARN=0xffffb579,DANGER=0xffff8a9c;
    static int dp(Activity a,int size){return Math.round(size*a.getResources().getDisplayMetrics().density);}
    static GradientDrawable shape(Activity a,int color,int line,int radius){
        GradientDrawable d=new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(a,radius));
        if(line!=0)d.setStroke(Math.max(1,dp(a,1)),line);
        return d;
    }
    static Drawable touchable(Activity a,GradientDrawable shape,int radius){
        return new RippleDrawable(ColorStateList.valueOf(0x4054ffdb),shape,Ui.shape(a,0xffffffff,0,radius));
    }
    static Button button(Activity a,String text,Runnable action){
        Button b=new Button(a);
        b.setAllCaps(false);
        b.setText(text);
        b.setTextSize(15);
        b.setTextColor(new ColorStateList(new int[][]{{-android.R.attr.state_enabled},{}},new int[]{0xff6f7c98,TEXT}));
        b.setStateListAnimator(null);
        b.setMinHeight(dp(a,50));
        b.setPadding(dp(a,14),dp(a,8),dp(a,14),dp(a,8));
        b.setBackground(touchable(a,shape(a,KEY,LINE,12),12));
        b.setOnClickListener(v->action.run());
        return b;
    }
    static Button primary(Activity a,String text,Runnable action){
        Button b=button(a,text,action);
        b.setTextColor(0xff072229);
        b.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        b.setBackground(touchable(a,shape(a,ACCENT,0,12),12));
        return b;
    }
    static TextView text(Activity a,String text,int size,int color){
        TextView t=new TextView(a);
        t.setText(text);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setLineSpacing(0,1.12f);
        return t;
    }
    static LinearLayout.LayoutParams below(Activity a,int height,int top){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,height);
        p.topMargin=dp(a,top);
        return p;
    }
    static String size(long bytes){
        if(bytes<1024)return bytes+" B";
        double n=bytes/1024.0;
        String[] units={"KiB","MiB","GiB"};
        int i=0;
        while(n>=1024 && i<2){n/=1024;i++;}
        return String.format(new java.util.Locale("es"),n<10?"%.1f %s":"%.0f %s",n,units[i]);
    }
}
