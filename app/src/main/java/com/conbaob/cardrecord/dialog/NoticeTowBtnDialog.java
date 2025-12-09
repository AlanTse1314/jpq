package com.conbaob.cardrecord.dialog;

import android.app.Activity;
import android.app.AlertDialog;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.TextView;


import com.conbaob.cardrecord.R;

import lombok.Setter;

public class NoticeTowBtnDialog {
    View rootView;
    AlertDialog dialog;
    @Setter
    OnSubmitListener onCancelListener;
    public NoticeTowBtnDialog(Activity context, String title, OnSubmitListener onSubmitListener) {
        LayoutInflater inflater = context.getLayoutInflater();
        rootView = inflater.inflate(R.layout.d_notice_2_btn, null);

        TextView tv = rootView.findViewById(R.id.dialog_notice_title);
        tv.setText(title);

        dialog = new AlertDialog.Builder(context, R.style.DialogFragmentStyle)

                .setView(rootView)
                .create();
        rootView.findViewById(R.id.dialog_notice_cancel).setOnClickListener(v -> {
            if (onCancelListener != null) {
                onCancelListener.onSubmit(
                );
            }
            dialog.dismiss();
        });


        rootView.findViewById(R.id.dialog_notice_submit).setOnClickListener(v -> {
            if (onSubmitListener != null) {
                onSubmitListener.onSubmit(
                );
            }
            dialog.dismiss();
        });
        Window window = dialog.getWindow();
        if (window != null) {
            // 设置全屏窗口的属性
            window.setGravity(Gravity.BOTTOM);
            window.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT);
            window.setBackgroundDrawableResource(android.R.color.transparent);
        }
    }

    public interface OnSubmitListener {
        public void onSubmit();
    }

    public void setText(String s1, String s2) {
        if (rootView != null) {
            TextView tc = rootView.findViewById(R.id.dialog_notice_cancel);
            tc.setText(s1);
            TextView ts = rootView.findViewById(R.id.dialog_notice_submit);
            ts.setText(s2);
        }

    }

    public void show() {
        dialog.show();
    }

    public void dismiss() {
        dialog.dismiss();
    }
}
