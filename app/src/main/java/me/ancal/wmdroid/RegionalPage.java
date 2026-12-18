package me.ancal.wmdroid;

import android.app.Activity;
import android.content.Intent;
import android.content.res.Resources;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;
import java.text.DateFormat;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Currency;
import java.util.Date;
import java.util.Locale;
import me.ancal.wmdroid.sdk.WmChoice;
import me.ancal.wmdroid.sdk.WmControls;
import me.ancal.wmdroid.sdk.WmPropertySheet;
import me.ancal.wmdroid.sdk.WmStrings;

/** Regional Settings pages 14378-14382 (Region, Number, Currency, Time, Date).
 * Android owns the system locale: the region box opens Android's language settings, and the
 * format boxes show the locale's values read-only. Time style is the one writable value
 * (Settings.System.TIME_12_24, needs WRITE_SETTINGS); the launcher clock follows it.
 */
final class RegionalPage extends FrameLayout implements WmControls.LanguageListener,WmControls.BackHandler {
    private static final String[] TITLES={"지역","숫자","통화","시간","날짜"};
    private static final String[] TIME_STYLES={"tt h:mm:ss","HH:mm:ss"};
    private final Activity activity;private final Typeface font;private final WmPropertySheet sheet;private final ChoicePopup popups;
    private final FrameLayout[] pages=new FrameLayout[5];private WmChoice timeStyle;private boolean syncing;

    RegionalPage(Activity a,Typeface font){
        super(a);activity=a;this.font=font;popups=new ChoicePopup(this,font);setBackgroundColor(ClassicUi.SURFACE);
        sheet=new WmPropertySheet(a,font,LauncherTheme.color(a,0xffc9e7e9,false));
        int[] heights={150,225,200,135,130};
        for(int i=0;i<pages.length;i++){pages[i]=new FrameLayout(a);sheet.addPage(14378+i,UiLanguage.t(a,TITLES[i]),new ClassicScrollView(a,pages[i],heights[i]));}
        sheet.setOnPageChangedListener(index->popups.close());
        addView(sheet,new LayoutParams(-1,-1));
    }
    @Override protected void onWindowVisibilityChanged(int visibility){super.onWindowVisibilityChanged(visibility);if(visibility==VISIBLE)build();}
    @Override public void onWmLanguageChanged(String language){popups.close();for(int i=0;i<TITLES.length;i++)sheet.setPageTitle(i,WmStrings.text(getContext(),language,TITLES[i]));build();}
    @Override public boolean back(){return popups.close();}

    /** Rebuilt on show: Android may have changed the locale or time style meanwhile. */
    private void build(){
        popups.close();for(FrameLayout p:pages)p.removeAllViews();
        Locale locale=Build.VERSION.SDK_INT>=24?Resources.getSystem().getConfiguration().getLocales().get(0):Resources.getSystem().getConfiguration().locale;
        DecimalFormatSymbols symbols=DecimalFormatSymbols.getInstance(locale);NumberFormat money=NumberFormat.getCurrencyInstance(locale);
        boolean h24=android.text.format.DateFormat.is24HourFormat(activity);Date now=new Date();
        String number=NumberFormat.getNumberInstance(locale).format(123456789.00),currency=money.format(123456789.00),time=time(locale,h24).format(now);
        String shortDate=DateFormat.getDateInstance(DateFormat.SHORT,locale).format(now),longDate=DateFormat.getDateInstance(DateFormat.FULL,locale).format(now);
        // Region
        FrameLayout p=pages[0];
        WmChoice region=new WmChoice(activity,font,new String[]{locale.getDisplayName(locale)},0,LauncherTheme.selection(activity,false));
        region.setOnOpenListener(c->activity.startActivity(new Intent(Settings.ACTION_LOCALE_SETTINGS)));place(p,region,8,8,224,20);
        place(p,caption("보기"),8,32,224,16);
        String[][] preview={{"양수:",number},{"양수 통화:",currency},{"시간:",time},{"간단한 날짜:",shortDate}};int[] ys={49,67,84,100};
        for(int i=0;i<4;i++){place(p,caption(preview[i][0]),8,ys[i],90,16);place(p,value(preview[i][1]),99,ys[i],136,16);}
        place(p,caption("자세한 날짜:"),8,115,90,16);TextView full=value(longDate);full.setSingleLine(false);full.setGravity(Gravity.TOP|Gravity.LEFT);place(p,full,99,114,136,34);
        // Number
        Currency unit=money.getCurrency();int digits=unit==null?2:Math.max(0,unit.getDefaultFractionDigits());
        String measure=Build.VERSION.SDK_INT>=28&&android.icu.util.LocaleData.getMeasurementSystem(android.icu.util.ULocale.forLocale(locale))==android.icu.util.LocaleData.MeasurementSystem.US?UiLanguage.t(activity,"미국식"):UiLanguage.t(activity,"미터법");
        rows(pages[1],134,new String[][]{{"소수점 기호:",""+symbols.getDecimalSeparator()},{"소수 자릿수:","2"},{"자릿수 구분 기호:",""+symbols.getGroupingSeparator()},{"자릿수 구분 단위:",NumberFormat.getIntegerInstance(locale).format(123456789)},
            {"목록 구분 기호:",symbols.getDecimalSeparator()==','?";":","},{"음수 부호:",""+symbols.getMinusSign()},{"음수 표기 형식:",NumberFormat.getNumberInstance(locale).format(-1.1)},{"소수점 앞 0 표시:",NumberFormat.getNumberInstance(locale).format(0.7)},{"단위:",measure}});
        // Currency
        DecimalFormat generic=money instanceof DecimalFormat?(DecimalFormat)money.clone():null;if(generic!=null){DecimalFormatSymbols g=generic.getDecimalFormatSymbols();g.setCurrencySymbol("¤");generic.setDecimalFormatSymbols(g);}
        rows(pages[2],132,new String[][]{{"통화 기호:",symbols.getCurrencySymbol()},{"통화 기호 위치:",generic==null?"":generic.format(1.1)},{"소수점 기호:",""+symbols.getMonetaryDecimalSeparator()},{"소수 자릿수:",""+digits},
            {"자릿수 구분 기호:",""+symbols.getGroupingSeparator()},{"자릿수 구분 단위:",generic==null?"":generic.format(123456789)},{"음수 표기 형식:",generic==null?"":generic.format(-1.1)}});
        place(pages[2],caption("¤ = 국제 통화 기호"),7,176,220,18);
        // Time
        p=pages[3];place(p,caption("보기:"),7,5,124,18);place(p,value(time),131,5,97,18);
        View rule=new View(activity);rule.setBackgroundColor(0xff000000);LayoutParams line=new LayoutParams(-1,1);line.leftMargin=8;line.rightMargin=8;line.topMargin=29*2;p.addView(rule,line);
        place(p,caption("시간 형식:"),7,37,132,20);
        timeStyle=new WmChoice(activity,font,TIME_STYLES,h24?1:0,LauncherTheme.selection(activity,false));timeStyle.setOnOpenListener(popups::open);timeStyle.setOnChoiceListener(this::setTimeStyle);place(p,timeStyle,144,34,88,20);
        String[] ampm=new java.text.DateFormatSymbols(locale).getAmPmStrings();
        String[][] fixed={{"시간 구분 기호:",":"},{"오전 표시 기호:",ampm[0]},{"오후 표시 기호:",ampm[1]}};
        for(int i=0;i<3;i++){place(p,caption(fixed[i][0]),7,61+24*i,132,20);place(p,box(fixed[i][1]),144,58+24*i,88,20);}
        // Date
        p=pages[4];place(p,caption("간단한 날짜:"),7,4,77,16);place(p,value(shortDate),88,4,148,16);
        place(p,caption("자세한 날짜:"),7,18,77,16);TextView longView=value(longDate);longView.setSingleLine(false);longView.setGravity(Gravity.TOP|Gravity.LEFT);place(p,longView,88,18,148,28);
        String shortPattern=pattern(DateFormat.getDateInstance(DateFormat.SHORT,locale)),separator=shortPattern.replaceAll("[A-Za-z]","").isEmpty()?"":shortPattern.replaceAll("[A-Za-z]","").substring(0,1);
        String[][] dates={{"간단한 날짜:",shortPattern},{"구분 기호:",separator},{"자세한 날짜:",pattern(DateFormat.getDateInstance(DateFormat.FULL,locale))},{"달력 종류:",UiLanguage.t(activity,"그레고리력")}};
        for(int i=0;i<4;i++){place(p,caption(dates[i][0]),7,47+24*i,71,20);place(p,box(dates[i][1]),78,47+24*i,157,20);}
    }
    private void setTimeStyle(int index){
        if(syncing)return;
        if(!DeviceApi.canWrite(activity)){syncing=true;timeStyle.setSelectedIndex(android.text.format.DateFormat.is24HourFormat(activity)?1:0);syncing=false;
            activity.startActivity(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,Uri.parse("package:"+activity.getPackageName())));return;}
        try{Settings.System.putString(activity.getContentResolver(),Settings.System.TIME_12_24,index==1?"24":"12");}catch(SecurityException revoked){}
        post(this::build);
    }
    private static DateFormat time(Locale locale,boolean h24){return new SimpleDateFormat(h24?"H:mm:ss":android.text.format.DateFormat.getBestDateTimePattern(locale,"hmmssa"),locale);}
    private static String pattern(DateFormat f){return f instanceof SimpleDateFormat?((SimpleDateFormat)f).toPattern():"";}
    private void rows(FrameLayout p,int labelWidth,String[][] rows){for(int i=0;i<rows.length;i++){place(p,caption(rows[i][0]),7,7+24*i,labelWidth,20);place(p,box(rows[i][1]),144,4+24*i,80,20);}}
    /** A format box Android does not let apps change: shown like the original combo, disabled. */
    private WmChoice box(String text){WmChoice c=new WmChoice(activity,font,new String[]{text},0,LauncherTheme.selection(activity,false));c.setEnabled(false);return c;}
    private TextView value(String text){TextView v=ClassicUi.text(activity,font,text);v.setSingleLine(true);v.setGravity(Gravity.LEFT|Gravity.CENTER_VERTICAL);return v;}
    private TextView caption(String text){TextView v=ClassicUi.text(activity,font,"");v.setSingleLine(true);v.setGravity(Gravity.LEFT|Gravity.CENTER_VERTICAL);WmControls.bindText(v,UiLanguage.language(activity),text);return v;}
    private static void place(FrameLayout parent,View child,int x,int y,int w,int h){LayoutParams p=new LayoutParams(w*2,h*2);p.leftMargin=x*2;p.topMargin=y*2;parent.addView(child,p);}
}
