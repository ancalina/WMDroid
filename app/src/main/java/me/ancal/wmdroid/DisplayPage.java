package me.ancal.wmdroid;

import android.content.Context;
import android.content.SharedPreferences;

import android.graphics.Typeface;

import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import me.ancal.wmdroid.sdk.WmControls;

/** Immediate launcher display preferences; control geometry is provisional. */
final class DisplayPage extends LinearLayout implements WmControls.RestyleListener {
    // Keep at least logical VGA width480: cap enlargement at100%, while50..99%
    // provides the requested smaller UI. The shared display surface applies it.
    private static final int MIN_SCALE=50,MAX_SCALE=100;
    private static final String[] MODES={"full","black","status"};
    private final SharedPreferences prefs;
    private final me.ancal.wmdroid.sdk.WmTrackBar scale;
    private final TextView percentage;

    DisplayPage(Context context,SharedPreferences prefs,Typeface font){
        super(context);this.prefs=prefs;setOrientation(VERTICAL);setPadding(16,16,16,0);setBackgroundColor(ClassicUi.SURFACE);
        addView(caption(font,"화면 배율"),new LayoutParams(-1,ClassicUi.ROW_HEIGHT));
        int initial=Math.max(MIN_SCALE,Math.min(MAX_SCALE,prefs.getInt("ui_scale_percent",MAX_SCALE)));
        percentage=ClassicUi.text(context,font,initial+"%");percentage.setTag("scale_percent");addView(percentage,new LayoutParams(-1,ClassicUi.ROW_HEIGHT));
        scale=new me.ancal.wmdroid.sdk.WmTrackBar(context,MIN_SCALE,MAX_SCALE,5,initial,LauncherTheme.selection(context,prefs.getBoolean("rose",false)),"화면 배율 %d%%",UiLanguage.language(context),value->{percentage.setText(value+"%");DisplayPage.this.prefs.edit().putInt("ui_scale_percent",value).apply();});
        scale.setTag("scale_seek");addView(scale,new LayoutParams(-1,80));
        addView(caption(font,"화면 모드"),new LayoutParams(-1,ClassicUi.ROW_HEIGHT));
        RadioGroup modes=new RadioGroup(context);modes.setOrientation(VERTICAL);String[] labels={"상태 표시줄 숨김","상태 표시줄 숨김, 검은 여백","Android 상태 표시줄 표시"};String selected=prefs.getString("screen_mode","full");int checked=34001;
        for(int i=0;i<MODES.length;i++){RadioButton radio=new RadioButton(context);radio.setId(34001+i);radio.setTag("screen_mode_"+MODES[i]);WmControls.radio(radio,font);WmControls.bindText(radio,UiLanguage.language(context),labels[i]);modes.addView(radio,new RadioGroup.LayoutParams(-1,ClassicUi.ROW_HEIGHT));if(MODES[i].equals(selected))checked=radio.getId();}
        modes.check(checked);modes.setOnCheckedChangeListener((group,id)->{int index=id-34001;if(index>=0&&index<MODES.length)DisplayPage.this.prefs.edit().putString("screen_mode",MODES[index]).apply();});addView(modes,new LayoutParams(-1,-2));
        TextView shade=ClassicUi.text(context,font,"");WmControls.bindText(shade,UiLanguage.language(context),"상단 바를 아래로 쓸면 알림창이 열립니다.");addView(shade,new LayoutParams(-1,-2));
        onWmRestyle(font,font,LauncherTheme.selection(context,prefs.getBoolean("rose",false)),0);
    }
    private TextView caption(Typeface font,String authored){TextView view=ClassicUi.text(getContext(),font,"");WmControls.bindText(view,UiLanguage.language(getContext()),authored);return view;}
    @Override public void onWmRestyle(Typeface regular,Typeface bold,int selection,int tabColor){
        scale.onWmRestyle(regular,bold,selection,tabColor);
    }
}
