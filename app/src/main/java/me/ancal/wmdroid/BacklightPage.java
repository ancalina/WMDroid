package me.ancal.wmdroid;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.BatteryManager;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.CheckBox;
import android.widget.FrameLayout;
import android.widget.TextView;
import me.ancal.wmdroid.sdk.WmChoice;
import me.ancal.wmdroid.sdk.WmControls;
import me.ancal.wmdroid.sdk.WmPropertySheet;
import me.ancal.wmdroid.sdk.WmStrings;

/** Backlight CPL pages 14383 (Battery Power), 14384 (External Power) plus the brightness page.
 * Choices are shellres strings 14630-14636 and 14637-14646. Android has one screen timeout,
 * so the launcher writes the value for the current power source (needs WRITE_SETTINGS).
 * "Turn on when a button or the screen is tapped" is fixed Android behaviour: shown checked, disabled.
 */
final class BacklightPage extends FrameLayout implements WmControls.LanguageListener,WmControls.BackHandler {
    private static final String[] TITLES={"배터리 전원","외부 전원","밝기"};
    private static final int[] BATTERY_SECONDS={10,30,60,120,180,240,300};
    private static final int[] EXTERNAL_SECONDS={60,120,180,240,300,360,420,480,540,600};
    static final String BATTERY="backlight_battery_seconds",EXTERNAL="backlight_external_seconds";
    private final Activity activity;private final SharedPreferences prefs;private final Typeface font;
    private final WmPropertySheet sheet;private final ChoicePopup popups;private boolean syncing;
    private final CheckBox[] enabled=new CheckBox[2];private final WmChoice[] times=new WmChoice[2];

    BacklightPage(Activity a,SharedPreferences prefs,Typeface font){
        super(a);this.activity=a;this.prefs=prefs;this.font=font;popups=new ChoicePopup(this,font);setBackgroundColor(ClassicUi.SURFACE);
        sheet=new WmPropertySheet(a,font,LauncherTheme.color(a,0xffc9e7e9,false));
        FrameLayout battery=new FrameLayout(a);
        TextView warning=caption("경고: 배터리 전원 사용 시 조명을 사용하면 배터리 수명이 크게 줄어듭니다.");warning.setGravity(Gravity.TOP|Gravity.LEFT);place(battery,warning,6,6,232,32);
        timeout(battery,0,BATTERY,BATTERY_SECONDS,1,40,52,86);
        FrameLayout external=new FrameLayout(a);
        timeout(external,1,EXTERNAL,EXTERNAL_SECONDS,0,6,30,70);
        View[] pages={new ClassicScrollView(a,battery,120),new ClassicScrollView(a,external,120),new BrightnessPage(a,prefs,font)};
        for(int i=0;i<pages.length;i++)sheet.addPage(14383+i,UiLanguage.t(a,TITLES[i]),pages[i]);
        sheet.setOnPageChangedListener(index->{closePopup();sync();});
        addView(sheet,new LayoutParams(-1,-1));sync();
    }
    private void timeout(FrameLayout page,int index,String key,int[] seconds,int fallback,int checkY,int comboY,int touchY){
        CheckBox check=new CheckBox(getContext());ClassicUi.check(check,font);check.setGravity(Gravity.TOP|Gravity.LEFT);
        WmControls.bindText(check,UiLanguage.language(getContext()),"다음 시간 동안 장치를 사용하지 않으면 조명 끄기");place(page,check,8,checkY,140,42);
        WmChoice choice=new WmChoice(getContext(),font,labels(seconds,UiLanguage.language(getContext())),fallback,LauncherTheme.selection(getContext(),false));place(page,choice,154,comboY,72,20);
        CheckBox touch=new CheckBox(getContext());ClassicUi.check(touch,font);touch.setGravity(Gravity.TOP|Gravity.LEFT);
        WmControls.bindText(touch,UiLanguage.language(getContext()),"단추 또는 화면을 누를 때 조명 켜기");touch.setChecked(true);touch.setEnabled(false);place(page,touch,8,touchY,206,26);
        enabled[index]=check;times[index]=choice;
        check.setOnCheckedChangeListener((v,on)->{if(syncing)return;closePopup();
            if(on&&!DeviceApi.canWrite(activity)){syncing=true;check.setChecked(false);syncing=false;activity.startActivity(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,Uri.parse("package:"+activity.getPackageName())));return;}
            choice.setEnabled(on);prefs.edit().putInt(key,on?seconds[choice.selectedIndex()]:0).apply();applyTimeout(activity,prefs);});
        choice.setOnChoiceListener(i->{if(!syncing&&check.isChecked()){prefs.edit().putInt(key,seconds[i]).apply();applyTimeout(activity,prefs);}});
        choice.setOnOpenListener(this::open);
    }
    private void sync(){
        syncing=true;try{
            String[] keys={BATTERY,EXTERNAL};int[][] seconds={BATTERY_SECONDS,EXTERNAL_SECONDS};int[] fallback={1,0};
            for(int i=0;i<2;i++){int value=DeviceApi.canWrite(activity)?prefs.getInt(keys[i],0):0;int at=indexOf(seconds[i],value);
                enabled[i].setChecked(value>0);times[i].setEnabled(value>0);times[i].setSelectedIndex(at<0?fallback[i]:at);}
        }finally{syncing=false;}
    }
    private static int indexOf(int[] values,int value){for(int i=0;i<values.length;i++)if(values[i]==value)return i;return -1;}
    private String[] labels(int[] seconds,String language){String[] out=new String[seconds.length];for(int i=0;i<out.length;i++)out[i]=seconds[i]<60?String.format(java.util.Locale.ROOT,WmStrings.text(getContext(),language,"%d초"),seconds[i]):String.format(java.util.Locale.ROOT,WmStrings.text(getContext(),language,"%d분"),seconds[i]/60);return out;}

    /** Writes the screen timeout for the current power source; a no-op without permission or when unchanged. */
    static void applyTimeout(Context c,SharedPreferences prefs){
        if(!DeviceApi.canWrite(c))return;
        Intent battery=c.registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        boolean plugged=battery!=null&&battery.getIntExtra(BatteryManager.EXTRA_PLUGGED,0)!=0;
        int seconds=prefs.getInt(plugged?EXTERNAL:BATTERY,0);if(seconds<=0)return;
        try{if(Settings.System.getInt(c.getContentResolver(),Settings.System.SCREEN_OFF_TIMEOUT,-1)!=seconds*1000)Settings.System.putInt(c.getContentResolver(),Settings.System.SCREEN_OFF_TIMEOUT,seconds*1000);}catch(SecurityException revoked){}
    }

    private void open(WmChoice source){popups.open(source);}
    private boolean closePopup(){return popups.close();}
    @Override public boolean back(){return closePopup();}
    @Override protected void onWindowVisibilityChanged(int visibility){super.onWindowVisibilityChanged(visibility);if(visibility==VISIBLE)sync();}
    @Override public void onWmLanguageChanged(String language){
        closePopup();for(int i=0;i<TITLES.length;i++)sheet.setPageTitle(i,WmStrings.text(getContext(),language,TITLES[i]));
        int[][] seconds={BATTERY_SECONDS,EXTERNAL_SECONDS};for(int i=0;i<2;i++)times[i].setChoices(labels(seconds[i],language),times[i].selectedIndex());
    }
    private TextView caption(String text){TextView v=ClassicUi.text(getContext(),font,"");WmControls.bindText(v,UiLanguage.language(getContext()),text);return v;}
    private static void place(FrameLayout parent,View child,int x,int y,int w,int h){LayoutParams p=new LayoutParams(w*2,h*2);p.leftMargin=x*2;p.topMargin=y*2;parent.addView(child,p);}
}
