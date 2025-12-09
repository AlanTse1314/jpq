package com.conbaob.cardrecord.dialog;


import android.app.AlertDialog;
import android.app.Dialog;
import android.app.DialogFragment;
import android.app.FragmentManager;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.conbaob.cardrecord.R;

import java.text.DateFormat;
import java.text.SimpleDateFormat;


/**
 * Created by Jack on 2017/2/17.
 */

public class EditDialog extends DialogFragment {
    private static final DateFormat FORMATTER = new SimpleDateFormat("yyyy-MM-dd");
    private String mDialogTitle;
    OnSubmitClickListener onSubmitClickListener;


    AlertDialog dialog;

    public void setOnSubmitClickListener(OnSubmitClickListener onSubmitClickListener) {
        this.onSubmitClickListener = onSubmitClickListener;
    }

    View rootView;

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {

        if (dialog == null) {
            LayoutInflater inflater = getActivity().getLayoutInflater();
            rootView = inflater.inflate(R.layout.d_edit, null);

            EditText editText = rootView.findViewById(R.id.d_edit_e);
            TextView tc = rootView.findViewById(R.id.d_edit_count);
            editText.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {

                }

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {

                }

                @Override
                public void afterTextChanged(Editable s) {
                    tc.setText(editText.getText().toString().length() + "/10");
                }
            });


            dialog = new AlertDialog.Builder(getActivity())
                    .setTitle(mDialogTitle)
                    .setView(rootView)
                    .setCancelable(false)
                    .create();

            rootView.findViewById(R.id.dialog_month_submit).setOnClickListener(v -> {
                        if (onSubmitClickListener != null) {
                            if (editText.getText().toString().isEmpty()) {
                                return;
                            }
                            onSubmitClickListener.onSubmit(editText.getText().toString());
                        }
                        dialog.dismiss();
                    }
            );
            Window window = dialog.getWindow();
            if (window != null) {
                // 设置全屏窗口的属性
                window.setBackgroundDrawableResource(android.R.color.transparent);
            }

        }
        return dialog;
    }


    public interface OnSubmitClickListener {
        public void onSubmit(String s);

    }

    @Override
    public void show(FragmentManager manager, String tag) {
        if (manager.findFragmentByTag(tag) == null) {
            super.show(manager, tag);
        }
    }


}