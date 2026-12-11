package com.astral.launcher;

import android.app.Notification;
import android.app.KeyguardManager;
import android.content.*;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.*;
import android.provider.Settings;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.view.*;
import android.widget.*;
import java.util.*;

// Optional, system-bound listener. No notification history, network or accessibility service.
public final class IslandAccess extends NotificationListenerService {
    static volatile IslandAccess current;
    static volatile boolean homeVisible;
    final Handler ui=new Handler(Looper.getMainLooper());
    SharedPreferences p; WindowManager wm; LinearLayout panel; TextView title,prev,play,next; LinearLayout buttons;
    MediaSessionManager manager; MediaController media;
    boolean connected,registered,expanded,charging,sessionListening;
    int level=-1;
    long chargeUntil;
    final Runnable refresh=this::render;
    final SharedPreferences.OnSharedPreferenceChangeListener prefsListener=(sp,key)->ui.post(this::sync);
    final MediaController.Callback callback=new MediaController.Callback(){
        public void onPlaybackStateChanged(PlaybackState s){render();}
        public void onMetadataChanged(MediaMetadata m){render();}
        public void onSessionDestroyed(){sync();}
    };
    final MediaSessionManager.OnActiveSessionsChangedListener sessions=this::select;
    final BroadcastReceiver battery=new BroadcastReceiver(){public void onReceive(Context c,Intent i){
        if(Intent.ACTION_SCREEN_OFF.equals(i.getAction())||Intent.ACTION_USER_PRESENT.equals(i.getAction())){render();return;}if(!Intent.ACTION_BATTERY_CHANGED.equals(i.getAction()))return;
        int a=i.getIntExtra(BatteryManager.EXTRA_LEVEL,-1),b=i.getIntExtra(BatteryManager.EXTRA_SCALE,100);
        level=a<0||b<=0?-1:a*100/b;boolean now=i.getIntExtra(BatteryManager.EXTRA_PLUGGED,0)!=0;
        if(now&&!charging)chargeUntil=SystemClock.elapsedRealtime()+5000;
        charging=now;render();
    }};
    static void setHomeVisible(boolean v){homeVisible=v;IslandAccess s=current;if(s!=null)s.ui.post(s::sync);}
    @Override public void onListenerConnected(){super.onListenerConnected();current=this;connected=true;p=getSharedPreferences("astral_home",MODE_PRIVATE);p.registerOnSharedPreferenceChangeListener(prefsListener);wm=getSystemService(WindowManager.class);manager=getSystemService(MediaSessionManager.class);sync();}
    @Override public void onListenerDisconnected(){shutdown();super.onListenerDisconnected();}
    @Override public void onDestroy(){shutdown();super.onDestroy();}
    void shutdown(){connected=false;if(current==this)current=null;if(p!=null)p.unregisterOnSharedPreferenceChangeListener(prefsListener);stopEvents();remove();ui.removeCallbacksAndMessages(null);}
    StatusBarNotification[] snapshot(){try{StatusBarNotification[] a=getActiveNotifications();return a==null?new StatusBarNotification[0]:a;}catch(RuntimeException e){return new StatusBarNotification[0];}}
    boolean enabled(){return connected&&p!=null&&p.getBoolean("global_island",false)&&Settings.canDrawOverlays(this);}
    void sync(){if(!enabled()){stopEvents();remove();return;}
        if(!registered){registered=true;IntentFilter f=new IntentFilter(Intent.ACTION_BATTERY_CHANGED);f.addAction(Intent.ACTION_SCREEN_OFF);f.addAction(Intent.ACTION_USER_PRESENT);try{if(Build.VERSION.SDK_INT>=33)registerReceiver(battery,f,Context.RECEIVER_EXPORTED);else registerReceiver(battery,f);}catch(RuntimeException e){registered=false;}}
        if(manager!=null){try{ComponentName c=new ComponentName(this,IslandAccess.class);if(!sessionListening){manager.addOnActiveSessionsChangedListener(sessions,c,ui);sessionListening=true;}select(manager.getActiveSessions(c));}catch(RuntimeException e){select(Collections.emptyList());}}
        render();
    }
    void stopEvents(){if(registered){try{unregisterReceiver(battery);}catch(RuntimeException ignored){}registered=false;}if(sessionListening&&manager!=null){try{manager.removeOnActiveSessionsChangedListener(sessions);}catch(RuntimeException ignored){}sessionListening=false;}if(media!=null){try{media.unregisterCallback(callback);}catch(RuntimeException ignored){}media=null;}ui.removeCallbacks(refresh);}
    boolean playing(MediaController c){try{PlaybackState s=c==null?null:c.getPlaybackState();return s!=null&&(s.getState()==PlaybackState.STATE_PLAYING||s.getState()==PlaybackState.STATE_BUFFERING);}catch(RuntimeException e){return false;}}
    void select(List<MediaController> list){if(!enabled())return;MediaController chosen=null;if(list!=null)for(MediaController c:list){if(chosen==null)chosen=c;if(playing(c)){chosen=c;break;}}if(media!=null&&chosen!=null&&media.getSessionToken().equals(chosen.getSessionToken())){render();return;}if(media!=null)try{media.unregisterCallback(callback);}catch(RuntimeException ignored){}media=chosen;if(media!=null)try{media.registerCallback(callback,ui);}catch(RuntimeException ignored){}render();}
    int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    GradientDrawable bg(){GradientDrawable d=new GradientDrawable();d.setColor(0xff09090e);d.setCornerRadius(dp(28));d.setStroke(dp(1),0x556f6590);return d;}
    TextView label(String s){TextView t=new TextView(this);t.setText(s);t.setTextColor(Color.WHITE);t.setTextSize(13);t.setTypeface(Typeface.create("sans-serif-medium",0));t.setGravity(Gravity.CENTER);t.setMaxLines(2);return t;}
    TextView button(String s,int action){TextView t=label(s);t.setTextSize(20);t.setOnClickListener(v->transport(action));return t;}
    void transport(int a){if(media==null)return;try{MediaController.TransportControls c=media.getTransportControls();if(a==0)c.skipToPrevious();else if(a==2)c.skipToNext();else if(playing(media))c.pause();else c.play();}catch(RuntimeException ignored){}}
    void create(){if(panel!=null||wm==null)return;panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);panel.setPadding(dp(12),dp(5),dp(12),dp(5));panel.setGravity(Gravity.CENTER);panel.setBackground(bg());title=label("ASTRAL");panel.addView(title,new LinearLayout.LayoutParams(-1,dp(34)));title.setOnClickListener(v->{expanded=!expanded;render();});
        buttons=new LinearLayout(this);buttons.setGravity(Gravity.CENTER);prev=button("‹‹",0);play=button("▶",1);next=button("››",2);for(TextView t:new TextView[]{prev,play,next})buttons.addView(t,new LinearLayout.LayoutParams(0,dp(42),1));panel.addView(buttons,new LinearLayout.LayoutParams(-1,-2));buttons.setVisibility(View.GONE);
        WindowManager.LayoutParams w=new WindowManager.LayoutParams(dp(190),-2,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,PixelFormat.TRANSLUCENT);w.gravity=Gravity.TOP|Gravity.CENTER_HORIZONTAL;w.y=dp(8);
        try{wm.addView(panel,w);}catch(RuntimeException e){panel=null;}
    }
    void remove(){if(panel!=null){try{wm.removeViewImmediate(panel);}catch(RuntimeException ignored){}panel=null;}expanded=false;}
    void render(){ui.removeCallbacks(refresh);KeyguardManager keyguard=getSystemService(KeyguardManager.class);PowerManager power=getSystemService(PowerManager.class);if(!enabled()||homeVisible||(keyguard!=null&&keyguard.isKeyguardLocked())||(power!=null&&!power.isInteractive())){remove();return;}boolean music=p.getBoolean("island_media",true)&&playing(media);boolean charge=p.getBoolean("island_charge",true)&&charging&&SystemClock.elapsedRealtime()<chargeUntil;
        if(!music&&!charge&&!(expanded&&media!=null)){remove();return;}create();if(panel==null)return;
        String s="Музыка";if(music||expanded){try{MediaMetadata m=media==null?null:media.getMetadata();if(m!=null){String n=m.getString(MediaMetadata.METADATA_KEY_TITLE);if(n!=null&&!n.isEmpty())s=n;}}catch(RuntimeException ignored){}}
        title.setText(charge?"⚡  "+(level<0?"Зарядка":level+"%"):"♫  "+s);buttons.setVisibility(expanded&&media!=null?View.VISIBLE:View.GONE);play.setText(playing(media)?"Ⅱ":"▶");
        WindowManager.LayoutParams w=(WindowManager.LayoutParams)panel.getLayoutParams();int width=dp(expanded?270:Skin.clamp(p.getInt("island_width",178),140,240));if(w.width!=width){w.width=width;try{wm.updateViewLayout(panel,w);}catch(RuntimeException ignored){remove();}}
        if(charge)ui.postDelayed(refresh,Math.max(100,chargeUntil-SystemClock.elapsedRealtime()));
    }
}
