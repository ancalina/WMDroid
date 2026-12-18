package me.ancal.wmdroid;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Typeface;
import android.os.BatteryManager;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;
import me.ancal.wmdroid.sdk.WmControls;
import me.ancal.wmdroid.sdk.WmProgressBar;
import me.ancal.wmdroid.sdk.WmPropertySheet;
import me.ancal.wmdroid.sdk.WmStrings;

/** Power CPL page 14371 (Battery): main battery status and level bar with 0/100 marks.
 * The backup battery and mAh rows have no Android source and are omitted; the Advanced page's
 * suspend timers are the screen timeout, which lives in the Backlight applet.
 */
final class PowerPage extends FrameLayout implements WmControls.LanguageListener {
    private final WmPropertySheet sheet;private final Typeface font;
    private final TextView status,level,health,temperature;private final WmProgressBar bar;
    private final BroadcastReceiver battery=new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){update(i);}};
    private Intent last;

    PowerPage(Context context,Typeface font){
        super(context);this.font=font;setBackgroundColor(ClassicUi.SURFACE);
        sheet=new WmPropertySheet(context,font,LauncherTheme.color(context,0xffc9e7e9,false));
        FrameLayout page=new FrameLayout(context);
        place(page,caption("주 배터리:"),11,2,75,14);status=plain();place(page,status,88,2,135,14);
        place(page,caption("배터리 잔량:"),11,18,75,14);level=plain();place(page,level,88,18,65,14);
        bar=new WmProgressBar(context,LauncherTheme.selection(context,false));place(page,bar,22,36,190,12);
        TextView zero=plain();zero.setText("0");place(page,zero,6,35,16,14);
        TextView full=plain();full.setText("100");place(page,full,214,35,26,14);
        place(page,caption("상태:"),11,56,75,14);health=plain();place(page,health,88,56,135,14);
        place(page,caption("온도:"),11,72,75,14);temperature=plain();place(page,temperature,88,72,135,14);
        sheet.addPage(14371,UiLanguage.t(context,"배터리"),new ClassicScrollView(context,page,100));
        addView(sheet,new LayoutParams(-1,-1));
    }
    @Override protected void onAttachedToWindow(){super.onAttachedToWindow();
        IntentFilter filter=new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        update(Build.VERSION.SDK_INT>=33?getContext().registerReceiver(battery,filter,Context.RECEIVER_NOT_EXPORTED):getContext().registerReceiver(battery,filter));}
    @Override protected void onDetachedFromWindow(){getContext().unregisterReceiver(battery);super.onDetachedFromWindow();}
    @Override public void onWmLanguageChanged(String language){sheet.setPageTitle(0,WmStrings.text(getContext(),language,"배터리"));update(last);}

    private void update(Intent i){
        if(i==null)return;last=i;String language=UiLanguage.language(getContext());
        int scale=Math.max(1,i.getIntExtra(BatteryManager.EXTRA_SCALE,100)),percent=Math.round(i.getIntExtra(BatteryManager.EXTRA_LEVEL,0)*100f/scale);
        int state=i.getIntExtra(BatteryManager.EXTRA_STATUS,BatteryManager.BATTERY_STATUS_UNKNOWN);
        status.setText(t(language,state==BatteryManager.BATTERY_STATUS_CHARGING?"충전 중":state==BatteryManager.BATTERY_STATUS_FULL?"충전 완료":i.getIntExtra(BatteryManager.EXTRA_PLUGGED,0)!=0?"외부 전원":"배터리 사용 중"));
        level.setText(percent+"%");bar.setProgress(percent);
        int h=i.getIntExtra(BatteryManager.EXTRA_HEALTH,BatteryManager.BATTERY_HEALTH_UNKNOWN);
        health.setText(t(language,h==BatteryManager.BATTERY_HEALTH_GOOD?"양호":h==BatteryManager.BATTERY_HEALTH_OVERHEAT?"과열":h==BatteryManager.BATTERY_HEALTH_DEAD||h==BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE||h==BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE?"점검 필요":"알 수 없음"));
        int tenths=i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,Integer.MIN_VALUE);
        temperature.setText(tenths==Integer.MIN_VALUE?t(language,"알 수 없음"):String.format(java.util.Locale.ROOT,"%.1f°C",tenths/10f));
    }
    private String t(String language,String text){return WmStrings.text(getContext(),language,text);}
    private TextView plain(){TextView v=ClassicUi.text(getContext(),font,"");v.setSingleLine(true);return v;}
    private TextView caption(String text){TextView v=plain();WmControls.bindText(v,UiLanguage.language(getContext()),text);return v;}
    private static void place(FrameLayout parent,View child,int x,int y,int w,int h){LayoutParams p=new LayoutParams(w*2,h*2);p.leftMargin=x*2;p.topMargin=y*2;parent.addView(child,p);}
}
