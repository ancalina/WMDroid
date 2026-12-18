package me.ancal.wmdroid;

import android.Manifest;
import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Typeface;
import android.os.Build;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.CheckBox;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import me.ancal.wmdroid.sdk.WmControls;
import me.ancal.wmdroid.sdk.WmPropertySheet;
import me.ancal.wmdroid.sdk.WmStrings;

/** Bluetooth CPL pages 14396 (Mode) and 14397 (Devices).
 * Turning on uses the system enable request; turning off and pairing open Android settings
 * (apps cannot disable Bluetooth on API 33). Discoverable needs BLUETOOTH_ADVERTISE, so it is shown disabled.
 */
final class BluetoothPage extends FrameLayout implements WmControls.LanguageListener {
    private static final String[] TITLES={"모드","장치"};
    private final Activity activity;private final Typeface font;private final WmPropertySheet sheet;
    private final CheckBox power;private final LinearLayout devices;private boolean syncing;
    private final BroadcastReceiver changes=new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){sync();}};

    BluetoothPage(Activity a,Typeface font){
        super(a);this.activity=a;this.font=font;setBackgroundColor(ClassicUi.SURFACE);
        sheet=new WmPropertySheet(a,font,LauncherTheme.color(a,0xffc9e7e9,false));
        FrameLayout mode=new FrameLayout(a);
        power=check("Bluetooth 켜기");place(mode,power,8,12,224,16);
        CheckBox visible=check("다른 장치에서 이 장치를 검색할 수 있도록 설정");visible.setEnabled(false);visible.setGravity(Gravity.TOP|Gravity.LEFT);place(mode,visible,24,32,208,32);
        TextView hint=caption("장치에 연결하려면 아래 [장치] 탭을 클릭하십시오.");hint.setGravity(Gravity.TOP|Gravity.LEFT);place(mode,hint,8,70,224,40);
        power.setOnCheckedChangeListener((v,on)->{if(syncing)return;syncing=true;power.setChecked(!on);syncing=false;toggle(on);});
        FrameLayout list=new FrameLayout(a);
        TextView intro=caption("다른 Bluetooth 장치를 검색하려면 [새 장치 추가]를 누르십시오. 설정을 수정하려면 장치를 누르십시오.");intro.setGravity(Gravity.TOP|Gravity.LEFT);place(list,intro,8,3,224,66);
        devices=new LinearLayout(a);devices.setOrientation(LinearLayout.VERTICAL);
        FrameLayout box=new FrameLayout(a);android.graphics.drawable.GradientDrawable border=new android.graphics.drawable.GradientDrawable();border.setColor(0xffffffff);border.setStroke(me.ancal.wmdroid.sdk.WmMetrics.BORDER,0xff808080);box.setBackgroundDrawable(border);box.setPadding(2,2,2,2);box.addView(new ClassicScrollView(a,devices),new LayoutParams(-1,-1));place(list,box,8,74,224,94);
        View[] pages={new ClassicScrollView(a,mode,120),new ClassicScrollView(a,list,175)};
        for(int i=0;i<pages.length;i++)sheet.addPage(14396+i,UiLanguage.t(a,TITLES[i]),pages[i]);
        addView(sheet,new LayoutParams(-1,-1));sync();
    }
    private boolean allowed(){return Build.VERSION.SDK_INT<31||DeviceApi.permission(activity,Manifest.permission.BLUETOOTH_CONNECT)==android.content.pm.PackageManager.PERMISSION_GRANTED;}
    private void toggle(boolean on){
        if(!allowed()){DeviceApi.request(activity,new String[]{Manifest.permission.BLUETOOTH_CONNECT},11);return;}
        activity.startActivity(new Intent(on?BluetoothAdapter.ACTION_REQUEST_ENABLE:Settings.ACTION_BLUETOOTH_SETTINGS));
    }
    private void sync(){
        BluetoothAdapter adapter=ConnectionInfo.adapter(activity);boolean ok=allowed();
        syncing=true;try{power.setEnabled(adapter!=null);power.setChecked(adapter!=null&&ok&&adapter.isEnabled());}catch(SecurityException denied){power.setChecked(false);}finally{syncing=false;}
        devices.removeAllViews();row(UiLanguage.t(activity,"새 장치 추가..."));
        if(adapter!=null&&ok)try{for(BluetoothDevice d:adapter.getBondedDevices()){String name=d.getName();row(name==null||name.isEmpty()?d.getAddress():name);}}catch(SecurityException denied){}
    }
    private void row(String text){TextView v=ClassicUi.text(activity,font,text);v.setSingleLine(true);v.setPadding(ClassicUi.INSET,0,ClassicUi.INSET,0);v.setGravity(Gravity.CENTER_VERTICAL);
        ClassicUi.entry(v,false);v.setOnClickListener(x->activity.startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)));devices.addView(v,new LinearLayout.LayoutParams(-1,ClassicUi.ROW_HEIGHT));}
    @Override protected void onAttachedToWindow(){super.onAttachedToWindow();IntentFilter f=new IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED);f.addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED);
        if(Build.VERSION.SDK_INT>=33)activity.registerReceiver(changes,f,Context.RECEIVER_EXPORTED);else activity.registerReceiver(changes,f);sync();}
    @Override protected void onDetachedFromWindow(){activity.unregisterReceiver(changes);super.onDetachedFromWindow();}
    @Override protected void onWindowVisibilityChanged(int visibility){super.onWindowVisibilityChanged(visibility);if(visibility==VISIBLE)sync();}
    @Override public void onWmLanguageChanged(String language){for(int i=0;i<TITLES.length;i++)sheet.setPageTitle(i,WmStrings.text(getContext(),language,TITLES[i]));sync();}
    private CheckBox check(String text){CheckBox v=new CheckBox(getContext());ClassicUi.check(v,font);WmControls.bindText(v,UiLanguage.language(getContext()),text);return v;}
    private TextView caption(String text){TextView v=ClassicUi.text(getContext(),font,"");WmControls.bindText(v,UiLanguage.language(getContext()),text);return v;}
    private static void place(FrameLayout parent,View child,int x,int y,int w,int h){LayoutParams p=new LayoutParams(w*2,h*2);p.leftMargin=x*2;p.topMargin=y*2;parent.addView(child,p);}
}
