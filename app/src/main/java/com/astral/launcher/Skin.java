package com.astral.launcher;
import android.graphics.Color;
import android.content.SharedPreferences;

final class Skin {
    static final String[] NAMES={"Astral Violet","Midnight","AMOLED","Aurora","Pacific","Lavender","Rose Quartz","Sakura","Forest","Mint","Crimson","Sunset","Gold","Graphite","Glacier","Pearl","Sand","Vaporwave","Electric","Deep Space"};
    static final int[][] PALETTES={
        {0xff100b24,0xff4e2f82,0xff9a76e5},{0xff071024,0xff203764,0xff79a3f9},
        {0xff000000,0xff111111,0xffd5c9ff},{0xff0b2028,0xff245d67,0xff9cffe3},
        {0xff081a33,0xff236b91,0xff72e4ff},{0xff261840,0xff805fa7,0xffe0c6ff},
        {0xff37182d,0xff9b5377,0xffffb6d6},{0xff553144,0xffad708b,0xffffdce6},
        {0xff101f15,0xff33543d,0xffb5e4a0},{0xff153a36,0xff367e70,0xffb7fff1},
        {0xff2b0817,0xff7a243c,0xffff7994},{0xff30162c,0xffa44946,0xffffc385},
        {0xff28200e,0xff755522,0xffffdb80},{0xff151b22,0xff46525e,0xffc6d6ed},
        {0xff183349,0xff4a7791,0xffc7f6ff},{0xff383a4f,0xff83859c,0xffeee8ff},
        {0xff453127,0xff88664c,0xffffe2b9},{0xff25113d,0xff633c87,0xff75f2ff},
        {0xff071a30,0xff1959a7,0xff87c1ff},{0xff070716,0xff232451,0xff9a9bff}};
    static final String[] SHAPES={"iPhone · скруглённый квадрат","Круг","Мягкий квадрат","Квадрат","Капля"};
    final int index,bg,mid,accent,opacity,icon,shape,cols,rows,text,dim;
    final boolean labels,clock,dock,animations,monochrome,system,search;
    Skin(SharedPreferences p){index=clamp(p.getInt("theme",0),0,NAMES.length-1);int[] c=PALETTES[index];bg=c[0];mid=c[1];accent=c[2];
        opacity=clamp(p.getInt("glass",32),10,85);icon=clamp(p.getInt("icon",59),40,76);shape=clamp(p.getInt("shape",0),0,4);cols=clamp(p.getInt("cols",4),3,6);rows=clamp(p.getInt("rows",5),3,7);text=clamp(p.getInt("text",12),10,16);dim=clamp(p.getInt("dim",20),0,75);
        labels=p.getBoolean("labels",true);clock=p.getBoolean("clock",true);dock=p.getBoolean("dock",true);animations=p.getBoolean("animations",true);monochrome=p.getBoolean("mono",false);system=p.getBoolean("system",false);search=p.getBoolean("search",true);}
    static int clamp(int x,int lo,int hi){return Math.max(lo,Math.min(x,hi));}
    static int alpha(int c,int a){return (c&0xffffff)|(clamp(a,0,255)<<24);}
}
