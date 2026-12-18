package me.ancal.wmdroid;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Typeface;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.TreeMap;
import me.ancal.wmdroid.sdk.WmControls;
import me.ancal.wmdroid.sdk.WmMetrics;

/** Remove Programs (shellres 14418): user-installed launcher apps; Remove hands off to Android's uninstall confirmation. */
final class RemoveProgramsPage extends FrameLayout {
    private final Activity activity;private final Typeface font;
    private final LinearLayout list;private final TextView remove,free;private String chosen;private int generation;

    RemoveProgramsPage(Activity a,Typeface font){
        super(a);activity=a;this.font=font;setBackgroundColor(ClassicUi.SURFACE);
        FrameLayout page=new FrameLayout(a);
        place(page,caption("저장소 메모리의 프로그램:"),10,5,224,16);
        list=new LinearLayout(a);list.setOrientation(LinearLayout.VERTICAL);
        FrameLayout box=new FrameLayout(a);android.graphics.drawable.GradientDrawable border=new android.graphics.drawable.GradientDrawable();border.setColor(0xffffffff);border.setStroke(WmMetrics.BORDER,0xff808080);box.setBackgroundDrawable(border);box.setPadding(2,2,2,2);
        box.addView(new ClassicScrollView(a,list),new LayoutParams(-1,-1));place(page,box,10,23,224,58);
        remove=caption("제거");ClassicUi.button(remove,false);remove.setGravity(Gravity.CENTER);remove.setEnabled(false);
        remove.setOnClickListener(v->{if(chosen!=null)activity.startActivity(new Intent(Intent.ACTION_DELETE,Uri.parse("package:"+chosen)));});
        place(page,remove,162,85,72,20);
        TextView label=caption("사용 가능한 전체 저장소 메모리:");label.setGravity(Gravity.TOP|Gravity.LEFT);place(page,label,10,115,140,32);
        free=ClassicUi.text(a,font,"");free.setSingleLine(true);free.setGravity(Gravity.TOP|Gravity.RIGHT);place(page,free,180,115,52,16);
        addView(new ClassicScrollView(a,page,150),new LayoutParams(-1,-1));
    }
    /** Re-read on return from the uninstall dialog. */
    @Override protected void onWindowVisibilityChanged(int visibility){super.onWindowVisibilityChanged(visibility);if(visibility==VISIBLE)refresh();}

    private void refresh(){
        free.setText(MemoryPage.size(MemoryPage.space(activity.getFilesDir())[1]));
        final int run=++generation;final PackageManager pm=activity.getPackageManager();
        // Labels load icons' resources per package; keep that off the UI thread.
        new Thread(()->{
            TreeMap<String,String> apps=new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
            for(ResolveInfo r:pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)){
                ApplicationInfo info=r.activityInfo.applicationInfo;
                if((info.flags&(ApplicationInfo.FLAG_SYSTEM|ApplicationInfo.FLAG_UPDATED_SYSTEM_APP))!=0||info.packageName.equals(activity.getPackageName()))continue;
                apps.put(info.loadLabel(pm)+"\u0000"+info.packageName,info.packageName);
            }
            post(()->{if(run==generation)show(apps);});
        },"remove-programs").start();
    }
    private void show(TreeMap<String,String> apps){
        list.removeAllViews();TextView keep=null;
        for(java.util.Map.Entry<String,String> e:apps.entrySet()){
            String pkg=e.getValue();TextView row=ClassicUi.text(activity,font,e.getKey().substring(0,e.getKey().indexOf('\u0000')));
            row.setSingleLine(true);row.setPadding(ClassicUi.INSET,0,ClassicUi.INSET,0);row.setGravity(Gravity.CENTER_VERTICAL);ClassicUi.entry(row,false);
            row.setOnClickListener(v->{chosen=pkg;ClassicUi.select(list,v);remove.setEnabled(true);});
            list.addView(row,new LinearLayout.LayoutParams(-1,ClassicUi.ROW_HEIGHT));if(pkg.equals(chosen))keep=row;
        }
        if(keep==null)chosen=null;else ClassicUi.select(list,keep);
        remove.setEnabled(chosen!=null);
    }
    private TextView caption(String text){TextView v=ClassicUi.text(getContext(),font,"");WmControls.bindText(v,UiLanguage.language(getContext()),text);return v;}
    private static void place(FrameLayout parent,View child,int x,int y,int w,int h){LayoutParams p=new LayoutParams(w*2,h*2);p.leftMargin=x*2;p.topMargin=y*2;parent.addView(child,p);}
}
