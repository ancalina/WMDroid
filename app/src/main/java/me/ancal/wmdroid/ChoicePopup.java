package me.ancal.wmdroid;

import android.graphics.Rect;
import android.graphics.Typeface;
import android.view.View;
import android.widget.FrameLayout;
import me.ancal.wmdroid.sdk.WmChoice;
import me.ancal.wmdroid.sdk.WmRadioMenu;
import me.ancal.wmdroid.sdk.WmScrollView;

/** Combo dropdown drawn inside a settings page: below the box when it fits, else above. */
final class ChoicePopup {
    private final FrameLayout host;private Typeface font;private View popup;private int generation;
    ChoicePopup(FrameLayout host,Typeface font){this.host=host;this.font=font;}
    void setFont(Typeface font){close();this.font=font;}

    void open(WmChoice source){
        if(!source.isEnabled()||!source.isShown()||host.getWidth()<=0)return;
        close();final int current=generation;
        WmRadioMenu menu=new WmRadioMenu(host.getContext(),font,source.choices(),source.selectedIndex(),UiLanguage.t(host.getContext()," 선택됨"),LauncherTheme.selection(host.getContext(),host.getContext().getSharedPreferences("today",android.content.Context.MODE_PRIVATE).getBoolean("rose",false)),index->{if(current!=generation)return;close();source.choose(index);});
        menu.enableChoiceKeyboard(source.selectedIndex(),index->{if(current==generation)source.choose(index);},()->{if(current==generation){close();if(source.isShown())source.requestFocus();}});
        menu.enableChoiceCharacterSearch(source.displaySortLocale(),index->{if(current==generation&&source.isEnabled())source.chooseCharacterDisplayIndex(index);});
        Rect anchor=new Rect(0,0,source.getWidth(),source.getHeight());host.offsetDescendantRectToMyCoords(source,anchor);
        int width=Math.min(host.getWidth(),Math.max(anchor.width(),menu.menuWidth())),desired=menu.choiceDropdownHeight(222);
        int below=Math.max(0,host.getHeight()-anchor.bottom),above=Math.max(0,anchor.top);boolean down=below>=desired||below>=above;
        int height=Math.min(desired,Math.max(1,down?below:above)),top=down?anchor.bottom:Math.max(0,anchor.top-height);
        FrameLayout overlay=new FrameLayout(host.getContext());overlay.setOnClickListener(view->close());WmScrollView scroll=new WmScrollView(host.getContext(),menu);
        FrameLayout.LayoutParams fit=new FrameLayout.LayoutParams(width,height);fit.leftMargin=Math.max(0,Math.min(host.getWidth()-width,anchor.left));fit.topMargin=Math.max(0,Math.min(host.getHeight()-height,top));overlay.addView(scroll,fit);
        popup=overlay;host.addView(overlay,new FrameLayout.LayoutParams(-1,-1));WmChoice.bindDropdown(source,overlay);menu.requestFocus();
    }
    boolean close(){generation++;if(popup==null)return false;host.removeView(popup);popup=null;return true;}
}
