package me.ancal.wmdroid;

import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import java.util.ArrayList;
import java.util.List;
import me.ancal.wmdroid.sdk.WmChangeHistory;

/** Menu91 undo/redo over an editor's text fields. One step per field edit run:
 * consecutive changes to the same field coalesce, as typing does natively. */
final class TextUndo {
    private final WmChangeHistory<String> history=new WmChangeHistory<>();
    private final List<EditText> fields=new ArrayList<>();
    private boolean applying;

    TextUndo(View root){
        collect(root);
        for(int i=0;i<fields.size();i++){final int field=i;fields.get(i).addTextChangedListener(new TextWatcher(){
            String before;
            public void beforeTextChanged(CharSequence s,int start,int count,int after){before=s.toString();}
            public void onTextChanged(CharSequence s,int start,int before,int count){}
            public void afterTextChanged(Editable now){if(applying||before==null||before.contentEquals(now))return;history.record(field,before);history.coalesce(field);}
        });}
    }
    private void collect(View view){
        if(view instanceof EditText)fields.add((EditText)view);
        else if(view instanceof ViewGroup){ViewGroup group=(ViewGroup)view;for(int i=0;i<group.getChildCount();i++)collect(group.getChildAt(i));}
    }
    boolean canUndo(){return history.canUndo();}
    boolean canRedo(){return history.canRedo();}
    void undo(){if(canUndo())apply(history.undo(this::text));}
    void redo(){if(canRedo())apply(history.redo(this::text));}
    private String text(int field){return fields.get(field).getText().toString();}
    private void apply(WmChangeHistory.Change<String> change){
        applying=true;try{EditText target=fields.get(change.field);target.setText(change.value);target.setSelection(target.length());target.requestFocus();}finally{applying=false;}
    }
}
