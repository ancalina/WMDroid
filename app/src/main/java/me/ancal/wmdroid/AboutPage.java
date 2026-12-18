package me.ancal.wmdroid;

import android.app.ActivityManager;
import android.content.Context;
import android.graphics.Typeface;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import me.ancal.wmdroid.sdk.WmControls;
import me.ancal.wmdroid.sdk.WmPropertySheet;
import me.ancal.wmdroid.sdk.WmStrings;

/** CPL About pages 14368 (Version), 14369 (Device ID), 14370 (Copyrights).
 * Same 240-wide template surface as OwnerPage. The Microsoft logo and copyright
 * lines are replaced by WMDroid and Android facts; device name is read-only on Android.
 */
final class AboutPage extends LinearLayout implements WmControls.RestyleListener,WmControls.LanguageListener {
    private static final String[] TITLES={"버전","장치 ID","저작권"};
    private Typeface font;private final Typeface bold;
    private final WmPropertySheet sheet;

    AboutPage(Context context,Typeface font,Typeface bold){
        super(context);this.font=font;this.bold=bold;setOrientation(VERTICAL);setBackgroundColor(ClassicUi.SURFACE);
        sheet=new WmPropertySheet(context,font,LauncherTheme.color(context,0xffc9e7e9,false));
        FrameLayout version=new FrameLayout(context);
        TextView name=plain("WMDroid "+versionName(context));name.setTypeface(bold);place(version,name,3,3,230,17);
        place(version,plain("Android "+Build.VERSION.RELEASE+" (API "+Build.VERSION.SDK_INT+")"),3,21,230,17);
        place(version,plain(Build.MANUFACTURER+" "+Build.MODEL),3,40,230,17);
        place(version,caption("프로세서:"),3,84,57,14);place(version,plain(processor()),63,84,170,14);
        place(version,caption("메모리:"),3,98,57,14);place(version,plain(memory(context)),63,98,170,14);
        place(version,caption("확장 슬롯:"),3,112,57,14);place(version,caption(removable(context)?"사용 중":"사용하고 있지 않음"),63,112,170,14);
        FrameLayout id=new FrameLayout(context);
        TextView intro=caption("다음 정보는 다른 컴퓨터에 대해 사용자 장치를 식별하는 데 사용됩니다.");intro.setGravity(Gravity.TOP|Gravity.LEFT);place(id,intro,8,8,219,40);
        place(id,caption("장치 이름:"),8,58,82,15);place(id,plain(deviceName(context)),93,58,139,15);
        place(id,caption("설명:"),8,80,82,15);place(id,plain(Build.MODEL),93,80,139,15);
        FrameLayout notice=new FrameLayout(context);
        TextView license=caption("WMDroid는 GNU General Public License 버전 3으로 배포됩니다. Windows CE 바이너리를 실행하지 않으며 Android View와 시스템 API로 Windows Mobile 스타일 UI를 구현합니다.");
        license.setGravity(Gravity.TOP|Gravity.LEFT);place(notice,license,4,4,232,140);
        View[] pages={new ClassicScrollView(context,version,130),new ClassicScrollView(context,id,110),new ClassicScrollView(context,notice,150)};
        for(int i=0;i<pages.length;i++)sheet.addPage(14368+i,UiLanguage.t(context,TITLES[i]),pages[i]);
        addView(sheet,new LayoutParams(-1,-1));
    }
    @Override public void onWmRestyle(Typeface regular,Typeface bold,int selection,int tabColor){font=regular;}
    @Override public void onWmLanguageChanged(String language){for(int i=0;i<TITLES.length;i++)sheet.setPageTitle(i,WmStrings.text(getContext(),language,TITLES[i]));}

    private TextView plain(String text){TextView v=ClassicUi.text(getContext(),font,text);v.setSingleLine(true);v.setEllipsize(android.text.TextUtils.TruncateAt.END);return v;}
    private TextView caption(String text){TextView v=ClassicUi.text(getContext(),font,"");WmControls.bindText(v,UiLanguage.language(getContext()),text);return v;}
    private static void place(FrameLayout parent,View child,int x,int y,int w,int h){FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(w*2,h*2);p.leftMargin=x*2;p.topMargin=y*2;parent.addView(child,p);}

    private static String versionName(Context c){try{return c.getPackageManager().getPackageInfo(c.getPackageName(),0).versionName;}catch(Exception missing){return "";}}
    private static String processor(){String soc=Build.VERSION.SDK_INT>=31?Build.SOC_MODEL:"";return soc==null||soc.isEmpty()||Build.UNKNOWN.equals(soc)?Build.HARDWARE:soc;}
    private static String memory(Context c){
        if(Build.VERSION.SDK_INT<16)return "-";
        ActivityManager.MemoryInfo info=new ActivityManager.MemoryInfo();((ActivityManager)c.getSystemService(Context.ACTIVITY_SERVICE)).getMemoryInfo(info);
        return (info.totalMem>>20)+" MB";
    }
    private static boolean removable(Context c){
        if(Build.VERSION.SDK_INT<19)return false;
        java.io.File[] dirs=c.getExternalFilesDirs(null);return dirs.length>1&&dirs[1]!=null;
    }
    private static String deviceName(Context c){
        String name=Build.VERSION.SDK_INT>=25?android.provider.Settings.Global.getString(c.getContentResolver(),"device_name"):null;
        return name==null||name.isEmpty()?Build.MODEL:name;
    }
}
