package com.astral.launcher;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.view.*;
import android.widget.*;

final class ThemeStudio {
    static final String[] STYLES={"Liquid Glass","Classic 18","Frosted Pearl","AMOLED","Aurora","Orbit","Silk","Prism","Horizon","Neon Lines","Soft Bokeh","Minimal"};
    final HomeActivity h;final SharedPreferences p;
    ThemeStudio(HomeActivity h,SharedPreferences p){this.h=h;this.p=p;}
    static void select(SharedPreferences p,int palette,int style){
        int[] glass={30,64,52,16,35,40,50,40,48,24,35,22};
        int[] mode={2,0,1,3,1,0,0,2,0,1,2,0};
        p.edit().putInt("theme",palette).putInt("design",style).putInt("glass",glass[style]).putInt("icon_mode",mode[style]).putInt("shape",0).putBoolean("system",false).remove("wallpaper").apply();
    }
    void show(){
        LinearLayout b=h.vertical();b.setPadding(h.dp(16),h.dp(12),h.dp(16),h.dp(18));
        TextView info=h.text("20 палитр × 12 оформлений",16,Color.WHITE,true);b.addView(info);
        Preview preview=new Preview();b.addView(preview,new LinearLayout.LayoutParams(-1,h.dp(210)));
        TextView selection=h.text("",14,0xffded4f5,true);b.addView(selection);
        Spinner palette=new Spinner(h),style=new Spinner(h);
        ArrayAdapter<String> a=new ArrayAdapter<>(h,android.R.layout.simple_spinner_dropdown_item,Skin.NAMES);palette.setAdapter(a);
        ArrayAdapter<String> c=new ArrayAdapter<>(h,android.R.layout.simple_spinner_dropdown_item,STYLES);style.setAdapter(c);
        b.addView(h.text("Палитра",14,Color.WHITE,true));b.addView(palette);
        b.addView(h.text("Стиль",14,Color.WHITE,true));b.addView(style);
        palette.setSelection(Skin.clamp(p.getInt("theme",0),0,Skin.NAMES.length-1));style.setSelection(Skin.clamp(p.getInt("design",0),0,11));
        AdapterView.OnItemSelectedListener l=new AdapterView.OnItemSelectedListener(){public void onNothingSelected(AdapterView<?> x){}public void onItemSelected(AdapterView<?> x,View v,int i,long id){preview.palette=Math.max(0,palette.getSelectedItemPosition());preview.style=Math.max(0,style.getSelectedItemPosition());selection.setText(Skin.NAMES[preview.palette]+" / "+STYLES[preview.style]);preview.invalidate();}};
        palette.setOnItemSelectedListener(l);style.setOnItemSelectedListener(l);
        ScrollView sc=new ScrollView(h);sc.addView(b);
        new AlertDialog.Builder(h).setTitle("Галерея ASTRAL · 240 тем").setView(sc).setPositiveButton("Применить",(d,w)->{select(p,Math.max(0,palette.getSelectedItemPosition()),Math.max(0,style.getSelectedItemPosition()));h.applyAppearance();}).setNegativeButton("Отмена",null).show();
    }
    static final class Art {
        final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF r=new RectF(); final Path path=new Path();
        final int style,bg,mid,accent; final float w,h; final Shader base,light,second;
        Art(int[] colors,int style,float w,float h){
            this.style=style;bg=colors[0];mid=colors[1];accent=colors[2];this.w=Math.max(1,w);this.h=Math.max(1,h);
            int b=style==3?0xff000000:bg;
            base=new LinearGradient(0,0,this.w,this.h,new int[]{b,style==3?0xff101018:mid,b},new float[]{0,.55f,1},Shader.TileMode.CLAMP);
            light=new RadialGradient(this.w*.77f,this.h*.22f,Math.max(this.w,this.h)*.68f,new int[]{Skin.alpha(accent,style==3?32:125),Color.TRANSPARENT},null,Shader.TileMode.CLAMP);
            second=new RadialGradient(this.w*.18f,this.h*.8f,Math.max(this.w,this.h)*.48f,new int[]{Skin.alpha(accent,105),Color.TRANSPARENT},null,Shader.TileMode.CLAMP);
        }
        void draw(Canvas c){
            ink.setStyle(Paint.Style.FILL);ink.setShader(base);c.drawRect(0,0,w,h,ink);ink.setShader(light);c.drawRect(0,0,w,h,ink);ink.setShader(null);
            float m=Math.min(w,h);
            if(style==0||style==2||style==10){ink.setShader(second);c.drawRect(0,0,w,h,ink);ink.setShader(null);if(style==10){for(int i=0;i<9;i++){ink.setColor(Skin.alpha(accent,16+i*3));c.drawCircle(w*((i*37%97)/100f),h*((i*29%91)/100f),m*(.08f+(i%3)*.055f),ink);}}}
            if(style==1||style==6||style==8){for(int i=0;i<4;i++){path.reset();float y=h*(.24f+i*.19f);path.moveTo(-w*.1f,y);path.cubicTo(w*.25f,y-h*.2f,w*.60f,y+h*.24f,w*1.1f,y-h*.10f);path.lineTo(w*1.1f,h);path.lineTo(0,h);path.close();ink.setColor(Skin.alpha(i%2==0?accent:bg,style==1?40:23));c.drawPath(path,ink);}}
            if(style==4||style==5){ink.setStyle(Paint.Style.STROKE);for(int i=0;i<5;i++){ink.setColor(Skin.alpha(accent,style==4?34:63));ink.setStrokeWidth(m*(style==4?.075f:.008f));r.set(w*.5f-m*(.38f+i*.17f),h*.37f-m*(.37f+i*.17f),w*.5f+m*(.38f+i*.17f),h*.37f+m*(.37f+i*.17f));c.drawOval(r,ink);}ink.setStyle(Paint.Style.FILL);}
            if(style==7){for(int i=0;i<5;i++){path.reset();path.moveTo(w*(i*.24f-.3f),0);path.lineTo(w*(i*.24f+.08f),0);path.lineTo(w*(i*.24f+.56f),h);path.lineTo(w*(i*.24f+.28f),h);path.close();ink.setColor(Skin.alpha(i%2==0?accent:bg,30));c.drawPath(path,ink);}}
            if(style==9){ink.setStrokeWidth(m*.004f);for(int i=0;i<12;i++){ink.setColor(Skin.alpha(accent,20+i*4));c.drawLine(0,h*(.1f+i*.08f),w,h*(i*.08f-.1f),ink);}}
        }
    }
    final class Preview extends View{
        int palette=0,style=0;final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
        Preview(){super(h);setContentDescription("Предпросмотр темы");}
        @Override protected void onDraw(Canvas canvas){int w=getWidth(),height=getHeight();if(w==0||height==0)return;int[] colors=Skin.PALETTES[palette];new Art(colors,style,w,height).draw(canvas);
            ink.setColor(0xff050509);canvas.drawRoundRect(w*.33f,height*.045f,w*.67f,height*.16f,h.dp(22),h.dp(22),ink);
            ink.setColor(Color.WHITE);ink.setTextAlign(Paint.Align.CENTER);ink.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));ink.setTextSize(h.dp(26));canvas.drawText("09:41",w*.5f,height*.32f,ink);
            for(int row=0;row<2;row++)for(int col=0;col<4;col++){float x=w*(.14f+.24f*col),y=height*(.48f+.19f*row),s=Math.min(w*.15f,height*.15f);ink.setColor(style==1?colors[2]:Skin.alpha(colors[2],style==3?50:118));canvas.drawRoundRect(x-s/2,y-s/2,x+s/2,y+s/2,s*.24f,s*.24f,ink);ink.setColor(Color.WHITE);ink.setTextSize(s*.46f);canvas.drawText(new String[]{"♫","●","✦","◉","▣","◆","＋","◎"}[row*4+col],x,y-(ink.ascent()+ink.descent())/2,ink);}
            ink.setColor(0x35ffffff);canvas.drawRoundRect(w*.12f,height*.81f,w*.88f,height*.97f,h.dp(25),h.dp(25),ink);
        }
    }
}
