package com.astral.launcher;
import android.content.*;
import android.media.*;
import android.view.*;

final class Feedback {
    private ToneGenerator tone;
    void tap(View v,SharedPreferences p,boolean isLaunch){
        if(p.getBoolean("haptic",true))v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
        if(!p.getBoolean("ui_sound",false))return;
        int level=Skin.clamp(p.getInt("ui_volume",30),0,100);
        if(level==0)return;
        try{
            int style=Skin.clamp(p.getInt("ui_sound_style",0),0,2);
            if(tone==null)tone=new ToneGenerator(AudioManager.STREAM_SYSTEM,level);
            tone.startTone(style==1?ToneGenerator.TONE_PROP_BEEP2:style==2?ToneGenerator.TONE_PROP_ACK:ToneGenerator.TONE_PROP_BEEP,isLaunch?75:45);
        }catch(RuntimeException ignored){}
    }
    void release(){if(tone!=null){tone.release();tone=null;}}
}
