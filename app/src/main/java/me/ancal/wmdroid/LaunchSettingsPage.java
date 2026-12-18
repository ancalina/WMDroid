package me.ancal.wmdroid;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.widget.LinearLayout;
import android.widget.TextView;
import me.ancal.wmdroid.sdk.WmControls;

/** Launch destinations use the same command IDs as Start and the shared shell.
 * Applet mode: each built-in applet opens itself, the Android default app for its category, or a chosen app. */
final class LaunchSettingsPage extends LinearLayout implements WmControls.LanguageListener {
    static final String ANDROID_DEFAULT="android";
    static final String[] TARGETS={"calendar","contacts","notes","tasks","messages","phone","browser","media"};
    static boolean isTarget(String id){for(String t:TARGETS)if(t.equals(id))return true;return false;}
    /** The system's default app for an applet's category, or null when Android has no such category. */
    static Intent androidDefault(String command){
        String category;
        switch(command){
            case "calendar":category=Intent.CATEGORY_APP_CALENDAR;break;case "contacts":category=Intent.CATEGORY_APP_CONTACTS;break;
            case "messages":category=Intent.CATEGORY_APP_MESSAGING;break;case "browser":category=Intent.CATEGORY_APP_BROWSER;break;
            case "media":category=Intent.CATEGORY_APP_MUSIC;break;case "phone":return new Intent(Intent.ACTION_DIAL);
            default:return null;
        }
        if(android.os.Build.VERSION.SDK_INT<15)return null;
        return Intent.makeMainSelectorActivity(Intent.ACTION_MAIN,category).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    }
    static String caption(Context c,String target,String command,String language){
        if(target.equals(command))return me.ancal.wmdroid.sdk.WmStrings.text(c,language,"내장 애플릿");
        if(ANDROID_DEFAULT.equals(target))return me.ancal.wmdroid.sdk.WmStrings.text(c,language,"Android 기본 앱");
        return MenuSettingsPage.label(c,target,language);
    }
    interface Choose {void open(String key,String fallback,boolean applet);}
    private final SharedPreferences prefs;
    private final boolean applets;
    private final String[] keys,defaults;
    private final TextView[] choices;
    private final SharedPreferences.OnSharedPreferenceChangeListener changed;
    LaunchSettingsPage(Context context,SharedPreferences prefs,Typeface font,boolean applets,Choose choose){
        super(context);this.prefs=prefs;this.applets=applets;
        defaults=applets?TARGETS.clone():new String[]{"phone","contacts"};
        keys=new String[defaults.length];for(int i=0;i<keys.length;i++)keys[i]=applets?"applet_"+defaults[i]+"_target":i==0?"home_left_command":"home_right_command";
        choices=new TextView[keys.length];
        changed=(p,key)->{if(key!=null&&(key.equals("language")||java.util.Arrays.asList(keys).contains(key)))refresh();};
        setOrientation(VERTICAL);setBackgroundColor(ClassicUi.SURFACE);
        LinearLayout rows=new LinearLayout(context);rows.setOrientation(VERTICAL);rows.setPadding(16,8,16,8);
        addView(new ClassicScrollView(context,rows),new LayoutParams(-1,-1));
        for(int i=0;i<keys.length;i++){
            final int index=i;TextView caption=ClassicUi.text(context,font,"");
            if(applets)caption.setText(MenuSettingsPage.label(context,defaults[i]));else WmControls.bindText(caption,UiLanguage.language(context),i==0?"왼쪽 항목":"오른쪽 항목");
            rows.addView(caption,new LayoutParams(-1,40));
            TextView button=ClassicUi.text(context,font,"");ClassicUi.button(button,false);button.setSingleLine(true);button.setEllipsize(android.text.TextUtils.TruncateAt.END);button.setOnClickListener(v->choose.open(keys[index],defaults[index],applets));choices[i]=button;rows.addView(button,new LayoutParams(-1,48));
        }
        refresh();
    }
    private void refresh(){onWmLanguageChanged(UiLanguage.language(getContext()));}
    @Override public void onWmLanguageChanged(String language){
        for(int i=0;i<keys.length;i++){String id=prefs.getString(keys[i],defaults[i]);choices[i].setText(applets?caption(getContext(),id,defaults[i],language):MenuSettingsPage.label(getContext(),id,language));
            if(applets)((TextView)((LinearLayout)choices[i].getParent()).getChildAt(2*i)).setText(MenuSettingsPage.label(getContext(),defaults[i],language));}
    }
    @Override protected void onAttachedToWindow(){super.onAttachedToWindow();prefs.registerOnSharedPreferenceChangeListener(changed);refresh();}
    @Override protected void onDetachedFromWindow(){prefs.unregisterOnSharedPreferenceChangeListener(changed);super.onDetachedFromWindow();}
}
