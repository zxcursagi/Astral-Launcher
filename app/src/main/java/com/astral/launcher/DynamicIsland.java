package com.astral.launcher;

import android.app.AlertDialog;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.*;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;
import java.util.*;

final class DynamicIsland extends LinearLayout {
    final HomeActivity host;
    final SharedPreferences prefs;
    final Handler ui = new Handler(Looper.getMainLooper());
    final MediaSessionManager manager;
    final ComponentName access;
    final TextView compact, detail;
    final LinearLayout expanded, controls;
    final TextView previous, play, next, timer;
    boolean running, opened, registered, listening, charging;
    int level=-1;
    long chargeUntil;
    MediaController media;
    final MediaController.Callback mediaCallback=new MediaController.Callback(){
        @Override public void onPlaybackStateChanged(PlaybackState state){render();}
        @Override public void onMetadataChanged(MediaMetadata m){render();}
        @Override public void onSessionDestroyed(){chooseSession(Collections.emptyList());}
    };
    final MediaSessionManager.OnActiveSessionsChangedListener sessions=this::chooseSession;
    final BroadcastReceiver battery=new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){
        if(!Intent.ACTION_BATTERY_CHANGED.equals(i.getAction()))return;
        int raw=i.getIntExtra(BatteryManager.EXTRA_LEVEL,-1), scale=i.getIntExtra(BatteryManager.EXTRA_SCALE,100);
        level=raw<0||scale<=0?-1:raw*100/scale;
        boolean now=i.getIntExtra(BatteryManager.EXTRA_PLUGGED,0)!=0;
        if(now&&!charging)chargeUntil=SystemClock.elapsedRealtime()+5000;
        charging=now;render();
    }};
    final Runnable tick=new Runnable(){public void run(){render();}};
    DynamicIsland(HomeActivity h,SharedPreferences p){
        super(h);host=h;prefs=p;manager=h.getSystemService(MediaSessionManager.class);access=new ComponentName(h,IslandAccess.class);
        setOrientation(VERTICAL);setGravity(Gravity.CENTER_HORIZONTAL);setPadding(0,dp(2),0,dp(7));
        compact=label("●  ASTRAL",13);compact.setSingleLine(true);compact.setEllipsize(TextUtils.TruncateAt.END);compact.setPadding(dp(16),0,dp(16),0);compact.setBackground(pill(28,0xff08090d));
        addView(compact,new LayoutParams(dp(178),dp(38)));compact.setOnClickListener(v->toggle());compact.setOnLongClickListener(v->{toggle();return true;});
        expanded=new LinearLayout(h);expanded.setOrientation(VERTICAL);expanded.setPadding(dp(15),dp(12),dp(15),dp(12));expanded.setBackground(pill(26,0xff101017));
        LayoutParams ep=new LayoutParams(-1,-2);ep.topMargin=dp(5);addView(expanded,ep);
        detail=label("Dynamic Island",14);detail.setMaxLines(2);detail.setEllipsize(TextUtils.TruncateAt.END);expanded.addView(detail,new LayoutParams(-1,dp(48)));
        controls=new LinearLayout(h);controls.setGravity(Gravity.CENTER);previous=button("⏮",()->transport(0));play=button("▶",()->transport(1));next=button("⏭",()->transport(2));for(TextView t:new TextView[]{previous,play,next})controls.addView(t,new LayoutParams(0,dp(46),1));expanded.addView(controls,new LayoutParams(-1,-2));
        LinearLayout row=new LinearLayout(h);timer=button("Таймер",this::timerDialog);row.addView(timer,new LayoutParams(0,dp(46),1));row.addView(button("Музыка / доступ",this::mediaAccess),new LayoutParams(0,dp(46),1));expanded.addView(row);
        expanded.addView(button("Свернуть",()->setOpened(false)),new LayoutParams(-1,dp(38)));expanded.setVisibility(GONE);
    }
    int dp(float n){return host.dp(n);}
    GradientDrawable pill(int r,int color){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(r));g.setStroke(dp(1),0x44ffffff);return g;}
    TextView label(String s,int size){TextView t=new TextView(host);t.setText(s);t.setTextColor(Color.WHITE);t.setTextSize(size);t.setGravity(Gravity.CENTER);t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));return t;}
    TextView button(String s,Runnable a){TextView t=label(s,13);t.setBackground(new RippleDrawable(ColorStateList.valueOf(0x44ffffff),pill(18,0xff262631),null));t.setOnClickListener(v->a.run());return t;}
    void toggle(){setOpened(!opened);}
    void setOpened(boolean x){opened=x;expanded.setVisibility(x?VISIBLE:GONE);if(x&&prefs.getBoolean("animations",true)){expanded.setAlpha(0);expanded.animate().alpha(1).setDuration(130).start();}render();}
    void start(){if(running)return;running=true;IntentFilter f=new IntentFilter(Intent.ACTION_BATTERY_CHANGED);try{if(Build.VERSION.SDK_INT>=33)host.registerReceiver(battery,f,Context.RECEIVER_NOT_EXPORTED);else host.registerReceiver(battery,f);registered=true;}catch(RuntimeException ignored){}if(prefs.getBoolean("island_media",true)&&manager!=null){try{manager.addOnActiveSessionsChangedListener(sessions,access,ui);listening=true;chooseSession(manager.getActiveSessions(access));}catch(SecurityException ignored){}}render();}
    void stop(){running=false;ui.removeCallbacksAndMessages(null);if(registered){try{host.unregisterReceiver(battery);}catch(IllegalArgumentException ignored){}registered=false;}if(listening){manager.removeOnActiveSessionsChangedListener(sessions);listening=false;}if(media!=null){media.unregisterCallback(mediaCallback);media=null;}expanded.animate().cancel();}
    boolean playing(MediaController m){PlaybackState s=m==null?null:m.getPlaybackState();return s!=null&&(s.getState()==PlaybackState.STATE_PLAYING||s.getState()==PlaybackState.STATE_BUFFERING);}
    void chooseSession(List<MediaController> list){if(!running)return;MediaController chosen=null;if(list!=null)for(MediaController c:list){if(chosen==null)chosen=c;if(playing(c)){chosen=c;break;}}if(media!=null&&chosen!=null&&media.getSessionToken().equals(chosen.getSessionToken())){render();return;}if(media!=null)media.unregisterCallback(mediaCallback);media=chosen;if(media!=null)media.registerCallback(mediaCallback,ui);render();}
    void transport(int what){if(media==null)return;try{MediaController.TransportControls c=media.getTransportControls();if(what==0)c.skipToPrevious();else if(what==2)c.skipToNext();else if(playing(media))c.pause();else c.play();}catch(RuntimeException e){host.toast("Управление недоступно");}}
    void mediaAccess(){if(media!=null&&media.getSessionActivity()!=null){try{media.getSessionActivity().send();return;}catch(Exception ignored){}}try{host.startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));}catch(Exception e){host.toast("Открой доступ к уведомлениям в настройках Android");}}
    void timerDialog(){long deadline=prefs.getLong("island_timer_end",0);if(deadline>System.currentTimeMillis()){new AlertDialog.Builder(host).setTitle("Таймер запущен").setMessage("Остановить текущий таймер?").setPositiveButton("Остановить",(d,w)->{prefs.edit().remove("island_timer_end").apply();render();}).setNegativeButton("Назад",null).show();return;}String[] names={"1 минута","5 минут","10 минут","15 минут","25 минут","60 минут"};int[] mins={1,5,10,15,25,60};new AlertDialog.Builder(host).setTitle("Таймер ASTRAL").setItems(names,(d,i)->{prefs.edit().putLong("island_timer_end",System.currentTimeMillis()+mins[i]*60000L).apply();render();}).setNegativeButton("Отмена",null).show();}
    void render(){if(!running)return;ui.removeCallbacks(tick);long end=prefs.getLong("island_timer_end",0),left=end-System.currentTimeMillis();if(end>0&&left<=0){prefs.edit().remove("island_timer_end").apply();host.toast("Таймер ASTRAL завершён");left=0;}String time=left>0?String.format(Locale.ROOT,"%02d:%02d",(left+999)/60000,((left+999)/1000)%60):"";String title="",artist="";if(media!=null){MediaMetadata m=media.getMetadata();if(m!=null){String a=m.getString(MediaMetadata.METADATA_KEY_TITLE),b=m.getString(MediaMetadata.METADATA_KEY_ARTIST);title=a==null?"Музыка":a;artist=b==null?"":b;}else title="Музыка";}
        boolean flash=prefs.getBoolean("island_charge",true)&&charging&&SystemClock.elapsedRealtime()<chargeUntil;String bat=level<0?"":(charging?"⚡ ":"")+level+"%";String main=flash?"⚡ Зарядка  "+bat:left>0?"◷  "+time:!title.isEmpty()?"♫  "+title:"●  ASTRAL  "+bat;
        compact.setText(main);compact.setContentDescription("Dynamic Island: "+main);int width=dp(Skin.clamp(prefs.getInt("island_width",178),140,240));if(left>0||!title.isEmpty()||flash)width=dp(240);if(compact.getLayoutParams().width!=width){compact.getLayoutParams().width=width;compact.requestLayout();}
        detail.setText((title.isEmpty()?"Dynamic Island":title+(artist.isEmpty()?"":"\n"+artist))+(bat.isEmpty()?"":"  ·  "+bat));controls.setVisibility(media==null?GONE:VISIBLE);play.setText(playing(media)?"Ⅱ":"▶");timer.setText(left>0?"◷ "+time:"Таймер");if(left>0||flash)ui.postDelayed(tick,left>0?1000:Math.max(100,chargeUntil-SystemClock.elapsedRealtime()));
    }
}
