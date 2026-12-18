package me.ancal.wmdroid;

import android.app.ActivityManager;
import android.content.Context;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Environment;
import android.os.StatFs;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;
import java.io.File;
import me.ancal.wmdroid.sdk.WmControls;
import me.ancal.wmdroid.sdk.WmProgressBar;
import me.ancal.wmdroid.sdk.WmPropertySheet;
import me.ancal.wmdroid.sdk.WmStrings;

/** Memory CPL pages 14408 (Main: Storage | Program columns) and 14375 (Storage Card).
 * Storage is the app data volume, Program is RAM, the card is the first removable volume.
 * Running Programs (14376) is omitted: launcher windows are a nested stack, not separate programs.
 */
final class MemoryPage extends FrameLayout implements WmControls.LanguageListener {
    private static final String[] TITLES={"주 메모리","저장소 카드"};
    private final WmPropertySheet sheet;private final Typeface font;
    private final TextView[] main=new TextView[6];private final TextView cardTotal,cardUsed,cardFree;private final WmProgressBar cardBar;

    MemoryPage(Context c,Typeface font){
        super(c);this.font=font;setBackgroundColor(ClassicUi.SURFACE);
        sheet=new WmPropertySheet(c,font,LauncherTheme.color(c,0xffc9e7e9,false));
        FrameLayout page=new FrameLayout(c);
        place(page,caption("저장소"),7,6,100,15);place(page,caption("프로그램"),136,6,82,15);
        String[] rows={"전체:","사용량:","남은 용량:"};
        for(int r=0;r<3;r++){int y=24+15*r;
            place(page,caption(rows[r]),0,y,59,15);main[r]=value();place(page,main[r],63,y,55,15);
            place(page,caption(rows[r]),120,y,59,15);main[3+r]=value();place(page,main[3+r],183,y,55,15);}
        FrameLayout card=new FrameLayout(c);
        place(card,caption("전체 저장소 카드 메모리:"),6,7,138,15);cardTotal=value();place(card,cardTotal,155,6,80,15);
        place(card,caption("사용량:"),6,27,66,15);cardUsed=value();cardUsed.setGravity(Gravity.LEFT|Gravity.CENTER_VERTICAL);place(card,cardUsed,6,46,100,15);
        place(card,caption("남은 용량:"),112,27,87,15);cardFree=value();cardFree.setGravity(Gravity.LEFT|Gravity.CENTER_VERTICAL);place(card,cardFree,112,46,114,15);
        cardBar=new WmProgressBar(c,LauncherTheme.selection(c,false));place(card,cardBar,6,68,216,16);
        View[] pages={new ClassicScrollView(c,page,90),new ClassicScrollView(c,card,95)};
        sheet.addPage(14408,UiLanguage.t(c,TITLES[0]),pages[0]);sheet.addPage(14375,UiLanguage.t(c,TITLES[1]),pages[1]);
        addView(sheet,new LayoutParams(-1,-1));
    }
    @Override protected void onWindowVisibilityChanged(int visibility){super.onWindowVisibilityChanged(visibility);if(visibility==VISIBLE)refresh();}
    @Override public void onWmLanguageChanged(String language){for(int i=0;i<TITLES.length;i++)sheet.setPageTitle(i,WmStrings.text(getContext(),language,TITLES[i]));refresh();}

    private void refresh(){
        long[] storage=space(getContext().getFilesDir());
        show(main,0,storage);
        if(Build.VERSION.SDK_INT>=16){ActivityManager.MemoryInfo info=new ActivityManager.MemoryInfo();((ActivityManager)getContext().getSystemService(Context.ACTIVITY_SERVICE)).getMemoryInfo(info);show(main,3,new long[]{info.totalMem,info.availMem});}
        File removable=null;
        if(Build.VERSION.SDK_INT>=21)for(File dir:getContext().getExternalFilesDirs(null))if(dir!=null&&Environment.isExternalStorageRemovable(dir)){removable=dir;break;}
        long[] card=removable==null?null:space(removable);
        if(card==null){cardTotal.setText(WmStrings.text(getContext(),UiLanguage.language(getContext()),"없음"));cardUsed.setText("");cardFree.setText("");cardBar.setProgress(0);cardBar.setEnabled(false);return;}
        cardBar.setEnabled(true);cardTotal.setText(size(card[0]));cardUsed.setText(size(card[0]-card[1]));cardFree.setText(size(card[1]));cardBar.setProgress(card[0]==0?0:(int)((card[0]-card[1])*100/card[0]));
    }
    private void show(TextView[] cells,int at,long[] totalFree){cells[at].setText(size(totalFree[0]));cells[at+1].setText(size(totalFree[0]-totalFree[1]));cells[at+2].setText(size(totalFree[1]));}
    static long[] space(File dir){try{StatFs s=new StatFs(dir.getPath());return Build.VERSION.SDK_INT>=18?new long[]{s.getTotalBytes(),s.getAvailableBytes()}:new long[]{(long)s.getBlockCount()*s.getBlockSize(),(long)s.getAvailableBlocks()*s.getBlockSize()};}catch(IllegalArgumentException gone){return new long[]{0,0};}}
    /** shellres 14573-14575 units; GB added for modern volumes. */
    static String size(long bytes){
        if(bytes>=10L<<30)return String.format(java.util.Locale.ROOT,"%.1fGB",bytes/(double)(1L<<30));
        if(bytes>=1L<<20)return String.format(java.util.Locale.ROOT,"%,dMB",bytes>>20);
        if(bytes>=1L<<10)return (bytes>>10)+"KB";return bytes+"바이트";
    }
    private TextView value(){TextView v=ClassicUi.text(getContext(),font,"");v.setSingleLine(true);v.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);return v;}
    private TextView caption(String text){TextView v=ClassicUi.text(getContext(),font,"");v.setSingleLine(true);WmControls.bindText(v,UiLanguage.language(getContext()),text);return v;}
    private static void place(FrameLayout parent,View child,int x,int y,int w,int h){LayoutParams p=new LayoutParams(w*2,h*2);p.leftMargin=x*2;p.topMargin=y*2;parent.addView(child,p);}
}
