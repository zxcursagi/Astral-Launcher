package com.astral.launcher;

import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.service.notification.StatusBarNotification;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.text.DateFormat;
import java.util.*;

final class OsPanels {
    final HomeActivity h;
    final SharedPreferences p;
    OsPanels(HomeActivity host,SharedPreferences prefs){h=host;p=prefs;}
    int dp(int n){return h.dp(n);}
    LinearLayout column(){return h.vertical();}
    LinearLayout row(){return h.horizontal();}
    void open(String action){try{h.startActivity(new Intent(action));}catch(Exception e){h.toast("Настройка недоступна на устройстве");}}
    void uri(String action){try{h.startActivity(new Intent(action,Uri.parse("package:"+h.getPackageName())));}catch(Exception e){h.toast("Откройте разрешение в настройках Android");}}
    TextView title(String s,int size){return h.text(s,size,Color.WHITE,true);}
    TextView caption(String s){TextView v=h.text(s,13,0xffc9c2dc,false);v.setPadding(0,dp(4),0,dp(8));return v;}
    void tile(LinearLayout b,String title,Runnable r){LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(0,dp(78),1);l.setMargins(dp(4),dp(4),dp(4),dp(4));b.addView(h.pill(title,r),l);}
    void button(LinearLayout b,String title,Runnable r){h.action(b,title,r);}
    void section(LinearLayout b,String s){h.heading(b,s);}
    void show(String label,LinearLayout b){
        ScrollView sc=new ScrollView(h);sc.setFillViewport(false);sc.addView(b);
        b.setPadding(dp(18),dp(20),dp(18),dp(24));
        GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{new Skin(p).mid,new Skin(p).bg});bg.setCornerRadius(dp(30));b.setBackground(bg);
        Dialog d=new Dialog(h);d.setContentView(sc);d.setCancelable(true);
        Window w=d.getWindow();if(w!=null){w.setBackgroundDrawableResource(android.R.color.transparent);w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);WindowManager.LayoutParams a=w.getAttributes();a.dimAmount=.55f;w.setAttributes(a);}
        b.addView(h.pill("Готово",d::dismiss));d.show();if(w!=null)w.setLayout(Math.min(h.getResources().getDisplayMetrics().widthPixels-dp(22),dp(540)),-2);
        b.setContentDescription(label);
    }
    void control(){
        LinearLayout b=column();b.addView(title("Пункт управления",25));b.addView(caption("ASTRAL OS  •  Системные функции Android"));
        LinearLayout r=row();tile(r,"Wi-Fi / Интернет",()->open(Build.VERSION.SDK_INT>=29?Settings.Panel.ACTION_INTERNET_CONNECTIVITY:Settings.ACTION_WIFI_SETTINGS));tile(r,"Bluetooth",()->open(Settings.ACTION_BLUETOOTH_SETTINGS));b.addView(r);
        r=row();tile(r,"Авиарежим",()->open(Settings.ACTION_AIRPLANE_MODE_SETTINGS));tile(r,"Не беспокоить",()->open("android.settings.ZEN_MODE_SETTINGS"));b.addView(r);
        section(b,"Звук и экран");
        AudioManager audio=h.getSystemService(AudioManager.class);
        if(audio!=null){SeekBar volume=new SeekBar(h);volume.setMax(audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC));volume.setProgress(audio.getStreamVolume(AudioManager.STREAM_MUSIC));b.addView(caption("Громкость мультимедиа"));b.addView(volume);volume.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar x){} public void onStopTrackingTouch(SeekBar x){}public void onProgressChanged(SeekBar x,int v,boolean user){if(user)try{audio.setStreamVolume(AudioManager.STREAM_MUSIC,v,0);}catch(RuntimeException e){h.toast("Громкость ограничена системой");}}});}
        b.addView(caption("Яркость (системная настройка)"));button(b,"Настройки дисплея",()->open(Settings.ACTION_DISPLAY_SETTINGS));
        r=row();tile(r,"Батарея",()->open(Settings.ACTION_BATTERY_SAVER_SETTINGS));tile(r,"Экран / поворот",()->open(Settings.ACTION_DISPLAY_SETTINGS));b.addView(r);
        section(b,"Оболочка");button(b,"Переключить главный экран",()->open(Settings.ACTION_HOME_SETTINGS));button(b,"Уведомления",this::notifications);button(b,"Сообщения",this::messages);button(b,"Настройки ASTRAL OS",h::settings);
        show("Пункт управления",b);
    }
    void notifications(){
        LinearLayout b=column();b.addView(title("Уведомления",25));b.addView(caption("Активные уведомления • без хранения истории"));
        IslandAccess service=IslandAccess.current;
        if(service==null){b.addView(caption("Разрешите доступ, чтобы читать активные уведомления и управлять музыкой."));button(b,"Открыть разрешения Android",()->open(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));}
        else {StatusBarNotification[] entries=service.snapshot();int count=0;
            Arrays.sort(entries,(a,z)->Long.compare(z.getPostTime(),a.getPostTime()));
            for(StatusBarNotification item:entries){if(count>=25)break;if(item.getPackageName().equals(h.getPackageName()))continue;Notification n=item.getNotification();if(n==null||n.extras==null)continue;count++;
                String name=item.getPackageName();try{PackageManager pm=h.getPackageManager();name=pm.getApplicationLabel(pm.getApplicationInfo(name,0)).toString();}catch(Exception ignored){}
                LinearLayout card=column();card.setPadding(dp(12),dp(10),dp(12),dp(10));card.setBackground(h.glass(19,28));card.addView(title(name,15));
                if(p.getBoolean("notification_preview",false)){CharSequence t=n.extras.getCharSequence(Notification.EXTRA_TITLE);CharSequence m=n.extras.getCharSequence(Notification.EXTRA_TEXT);if(t!=null)card.addView(caption(t.toString()));if(m!=null)card.addView(caption(m.toString()));}else card.addView(caption("Содержимое скрыто • нажмите, чтобы открыть"));
                if(n.contentIntent!=null)card.setOnClickListener(v->{try{n.contentIntent.send();}catch(PendingIntent.CanceledException e){h.toast("Уведомление уже недоступно");}});
                LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.bottomMargin=dp(8);b.addView(card,cp);
            }if(count==0)b.addView(caption("Нет активных уведомлений."));
        }show("Центр уведомлений",b);
    }
    void messages(){
        LinearLayout b=column();b.addView(title("Сообщения",30));b.addView(caption("SMS и доступные уведомления мессенджеров"));
        button(b,"Открыть SMS",()->{try{Intent i=new Intent(Intent.ACTION_MAIN);i.addCategory(Intent.CATEGORY_APP_MESSAGING);h.startActivity(i);}catch(Exception e){compose("","");}});
        section(b,"Новое сообщение");EditText to=new EditText(h);to.setHint("Номер получателя");to.setInputType(android.text.InputType.TYPE_CLASS_PHONE);b.addView(to);
        EditText msg=new EditText(h);msg.setHint("Текст сообщения");msg.setMinLines(2);msg.setMaxLines(5);b.addView(msg);
        button(b,"Продолжить в SMS",()->compose(to.getText().toString(),msg.getText().toString()));
        section(b,"Входящие уведомления");
        IslandAccess service=IslandAccess.current;
        if(service==null){b.addView(caption("Нет доступа к уведомлениям."));button(b,"Разрешить доступ",()->open(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));}
        else{StatusBarNotification[] entries=service.snapshot();Arrays.sort(entries,(a,z)->Long.compare(z.getPostTime(),a.getPostTime()));int count=0;
            for(StatusBarNotification item:entries){Notification n=item.getNotification();if(n==null||n.extras==null)continue;if(!Notification.CATEGORY_MESSAGE.equals(n.category)&&!n.extras.containsKey(Notification.EXTRA_MESSAGES))continue;if(count++>=20)break;
                LinearLayout card=column();card.setPadding(dp(12),dp(9),dp(12),dp(9));card.setBackground(h.glass(22,40));
                String name=item.getPackageName();try{PackageManager pm=h.getPackageManager();name=pm.getApplicationLabel(pm.getApplicationInfo(name,0)).toString();}catch(Exception ignored){}
                card.addView(title(name,15));if(p.getBoolean("notification_preview",false)){CharSequence t=n.extras.getCharSequence(Notification.EXTRA_TITLE),m=n.extras.getCharSequence(Notification.EXTRA_TEXT);if(t!=null)card.addView(caption(t.toString()));if(m!=null)card.addView(caption(m.toString()));}else card.addView(caption("Содержимое скрыто"));
                LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.bottomMargin=dp(8);b.addView(card,cp);
                if(n.contentIntent!=null)card.setOnClickListener(v->{try{n.contentIntent.send();}catch(PendingIntent.CanceledException e){h.toast("Сообщение недоступно");}});
            }if(count==0)b.addView(caption("Нет активных уведомлений о сообщениях."));
        }
        b.addView(caption("Отправка подтверждается в вашем SMS-приложении. История переписки не копируется."));show("Сообщения",b);
    }
    void compose(String to,String msg){try{Intent i=new Intent(Intent.ACTION_SENDTO,Uri.fromParts("smsto",to.trim(),null));i.putExtra("sms_body",msg);h.startActivity(i);}catch(Exception e){h.toast("SMS-приложение недоступно");}}
    void switcher(){
        LinearLayout b=column();b.addView(title("ASTRAL OS",32));b.addView(caption("Ваша оболочка • приложения и файлы остаются в Android"));
        Intent i=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);android.content.pm.ResolveInfo info=h.getPackageManager().resolveActivity(i,PackageManager.MATCH_DEFAULT_ONLY);
        boolean ours=info!=null&&info.activityInfo!=null&&h.getPackageName().equals(info.activityInfo.packageName);
        b.addView(title(ours?"ASTRAL активна":"ASTRAL не выбрана по умолчанию",18));
        button(b,"Сделать ASTRAL главным экраном",h::setDefaultHome);button(b,"Вернуться в One UI / другой лаунчер",()->open(Settings.ACTION_HOME_SETTINGS));
        button(b,"Выбрать клавиатуру",()->{InputMethodManager im=h.getSystemService(InputMethodManager.class);if(im!=null)im.showInputMethodPicker();});button(b,"Клавиатуры Android",()->open(Settings.ACTION_INPUT_METHOD_SETTINGS));
        button(b,"Разрешение для островка поверх приложений",()->uri(Settings.ACTION_MANAGE_OVERLAY_PERMISSION));button(b,"Доступ к уведомлениям / музыке",()->open(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
        button(b,"Настройки безопасности и блокировки",()->open(Settings.ACTION_SECURITY_SETTINGS));b.addView(caption("Это оболочка Android, не отдельная ОС. Системная блокировка и защита остаются штатными. Никаких ROOT, прошивки или сброса данных."));
        show("Переключение оболочки",b);
    }
    void lockPreview(){
        LinearLayout b=column();TextView time=title(android.text.format.DateFormat.getTimeFormat(h).format(new Date()),64);time.setGravity(Gravity.CENTER);b.addView(time);TextView date=caption(DateFormat.getDateInstance(DateFormat.FULL).format(new Date()));date.setGravity(Gravity.CENTER);b.addView(date);b.addView(caption("Экран часов ASTRAL • не заменяет защиту устройства"));button(b,"Настроить настоящую блокировку Android",()->open(Settings.ACTION_SECURITY_SETTINGS));show("Экран часов",b);
    }
}
