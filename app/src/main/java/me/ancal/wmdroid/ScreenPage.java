package me.ancal.wmdroid;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.CheckBox;
import android.widget.FrameLayout;
import android.widget.RadioButton;
import android.widget.TextView;
import me.ancal.wmdroid.sdk.WmControls;
import me.ancal.wmdroid.sdk.WmPropertySheet;
import me.ancal.wmdroid.sdk.WmStrings;

/** Screen CPL pages 14388 (General) and 14389 (ClearType), plus the launcher's own display page.
 * The VGA surface is portrait-only and touch panels need no stylus alignment, so landscape and
 * Align Screen are shown disabled. ClearType maps to the launcher's font smoothing.
 */
final class ScreenPage extends FrameLayout implements WmControls.LanguageListener {
    private static final String[] TITLES={"일반","ClearType","화면 표시"};
    private final Typeface font;private final WmPropertySheet sheet;

    ScreenPage(Context c,SharedPreferences prefs,Typeface font){
        super(c);this.font=font;setBackgroundColor(ClassicUi.SURFACE);
        sheet=new WmPropertySheet(c,font,LauncherTheme.color(c,0xffc9e7e9,false));
        FrameLayout general=new FrameLayout(c);
        place(general,caption("방향"),6,5,135,15);
        String[] orientations={"세로","가로(오른손)","가로(왼손)"};
        for(int i=0;i<3;i++){RadioButton r=new RadioButton(c);WmControls.radio(r,font);WmControls.bindText(r,UiLanguage.language(c),orientations[i]);r.setChecked(i==0);r.setEnabled(false);place(general,r,6,21+16*i,170,15);}
        place(general,caption("화면 맞춤"),6,73,198,15);
        TextView align=caption("스타일러스로 화면을 눌렀을 때 정확하게 반응하지 않을 경우 화면을 맞추십시오.");align.setSingleLine(false);align.setGravity(Gravity.TOP|Gravity.LEFT);place(general,align,6,87,224,28);
        TextView button=caption("화면 맞춤");ClassicUi.button(button,false);button.setGravity(Gravity.CENTER);button.setEnabled(false);place(general,button,141,120,91,21);
        FrameLayout clear=new FrameLayout(c);
        place(clear,caption("ClearType"),6,5,205,15);
        TextView about=caption("ClearType을 사용하면 여러 프로그램의 화면에 사용되는 글꼴의 모서리가 부드럽게 처리됩니다.");about.setSingleLine(false);about.setGravity(Gravity.TOP|Gravity.LEFT);place(clear,about,6,23,203,63);
        CheckBox smooth=new CheckBox(c);ClassicUi.check(smooth,font);WmControls.bindText(smooth,UiLanguage.language(c),"ClearType 사용");smooth.setChecked(prefs.getBoolean("font_smoothing",true));
        smooth.setOnCheckedChangeListener((v,on)->prefs.edit().putBoolean("font_smoothing",on).apply());place(clear,smooth,22,92,150,18);
        View[] pages={new ClassicScrollView(c,general,145),new ClassicScrollView(c,clear,115),new ClassicScrollView(c,new DisplayPage(c,prefs,font))};
        sheet.addPage(14388,UiLanguage.t(c,TITLES[0]),pages[0]);sheet.addPage(14389,UiLanguage.t(c,TITLES[1]),pages[1]);sheet.addPage(UiLanguage.t(c,TITLES[2]),pages[2]);
        addView(sheet,new LayoutParams(-1,-1));
    }
    @Override public void onWmLanguageChanged(String language){for(int i=0;i<TITLES.length;i++)sheet.setPageTitle(i,WmStrings.text(getContext(),language,TITLES[i]));}
    private TextView caption(String text){TextView v=ClassicUi.text(getContext(),font,"");v.setSingleLine(true);v.setGravity(Gravity.LEFT|Gravity.CENTER_VERTICAL);WmControls.bindText(v,UiLanguage.language(getContext()),text);return v;}
    private static void place(FrameLayout parent,View child,int x,int y,int w,int h){LayoutParams p=new LayoutParams(w*2,h*2);p.leftMargin=x*2;p.topMargin=y*2;parent.addView(child,p);}
}
