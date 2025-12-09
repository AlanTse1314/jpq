package com.conbaob.cardrecord.dialog;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Handler;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.TextView;

import com.conbaob.cardrecord.R;


public class UnRegisterDialog {
    View rootView;
    AlertDialog dialog;

    int times = 10;
    Handler handler = new Handler();

    Activity context;

    public UnRegisterDialog(Activity context, String title, OnSubmitListener onSubmitListener) {
        this.context = context;
        LayoutInflater inflater = context.getLayoutInflater();
        rootView = inflater.inflate(R.layout.d_unregister, null);

        TextView tv = rootView.findViewById(R.id.dialog_notice_title);
        tv.setText(title);

        dialog = new AlertDialog.Builder(context, R.style.DialogFragmentStyle)
                .setView(rootView)
                .create();
        rootView.findViewById(R.id.dialog_notice_cancel).setOnClickListener(v -> dialog.dismiss());

        times = 10;
        handler.post(runnable);
        rootView.findViewById(R.id.dialog_notice_submit).setOnClickListener(v -> {
            if (onSubmitListener != null && times < 0) {
                onSubmitListener.onSubmit();
            }
            if (times < 0) {
                dialog.dismiss();
            }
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


    Runnable runnable = new Runnable() {
        @Override
        public void run() {
            TextView subText = rootView.findViewById(R.id.dialog_notice_submit);

            if (times >= 0 && subText != null) {
                subText.setText(times + "注销");
                subText.setBackgroundResource(R.drawable.bg_color_f5_line_d5);
                subText.setTextColor(context.getResources().getColor(R.color.gray_999999));
            } else {
                subText.setText("注销");
                subText.setBackgroundResource(R.drawable.bg_color_black_d5);
                subText.setTextColor(context.getResources().getColor(R.color.white));
            }
            times--;
            subText.postDelayed(runnable, 1000);
        }
    };


    public void show() {
        dialog.show();
        times = 10;
    }

    public void dismiss() {
        dialog.dismiss();
    }
}
