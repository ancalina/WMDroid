package me.ancal.wmdroid;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.FrameLayout;
import android.widget.TextView;
import java.util.List;
import me.ancal.wmdroid.sdk.WmChoice;
import me.ancal.wmdroid.sdk.WmControls;

/** Input CPL page 14404 (Input Method). Apps cannot switch the keyboard themselves, so the
 * method box opens Android's picker and Options opens the keyboard settings. The keyboard-specific
 * area and the Word Completion/Options pages (14405-14407) belong to the keyboard app on Android.
 */
final class InputPage extends FrameLayout {
    private final Activity activity;private final WmChoice method;

    InputPage(Activity a,Typeface font){
        super(a);activity=a;setBackgroundColor(ClassicUi.SURFACE);
        FrameLayout page=new FrameLayout(a);
        TextView label=ClassicUi.text(a,font,"");label.setSingleLine(true);label.setGravity(Gravity.LEFT|Gravity.CENTER_VERTICAL);WmControls.bindText(label,UiLanguage.language(a),"입력 방법:");place(page,label,7,10,84,15);
        method=new WmChoice(a,font,new String[]{""},0,LauncherTheme.selection(a,false));
        method.setOnOpenListener(c->((InputMethodManager)activity.getSystemService(android.content.Context.INPUT_METHOD_SERVICE)).showInputMethodPicker());place(page,method,92,7,140,20);
        TextView options=ClassicUi.text(a,font,"");WmControls.bindText(options,UiLanguage.language(a),"옵션...");ClassicUi.button(options,false);options.setGravity(Gravity.CENTER);
        options.setOnClickListener(v->activity.startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)));place(page,options,155,31,77,21);
        addView(new ClassicScrollView(a,page,60),new LayoutParams(-1,-1));sync();
    }
    /** The picker is a system window: focus comes back here when it closes. */
    @Override public void onWindowFocusChanged(boolean focused){super.onWindowFocusChanged(focused);if(focused)sync();}

    private void sync(){
        InputMethodManager manager=(InputMethodManager)activity.getSystemService(android.content.Context.INPUT_METHOD_SERVICE);
        List<InputMethodInfo> enabled=manager.getEnabledInputMethodList();
        String current=Settings.Secure.getString(activity.getContentResolver(),Settings.Secure.DEFAULT_INPUT_METHOD);
        String[] names=new String[Math.max(1,enabled.size())];names[0]="";int at=0;
        for(int i=0;i<enabled.size();i++){names[i]=enabled.get(i).loadLabel(activity.getPackageManager()).toString();if(enabled.get(i).getId().equals(current))at=i;}
        method.setChoices(names,at);
    }
    private static void place(FrameLayout parent,View child,int x,int y,int w,int h){LayoutParams p=new LayoutParams(w*2,h*2);p.leftMargin=x*2;p.topMargin=y*2;parent.addView(child,p);}
}
