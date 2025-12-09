package com.conbaob.cardrecord.dialog;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.style.ClickableSpan;
import android.util.Log;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;


import com.conbaob.cardrecord.R;
import com.conbaob.cardrecord.activity.login.AgreementActivity;

import java.text.DecimalFormat;

public class PayDialog {
    //    TimeWheelLayout dwLayout;
    View rootView;
    AlertDialog dialog;

    int payType = 0;

    public PayDialog(Activity context, OnMothSelectedListener onMothSelectedListener) {
        LayoutInflater inflater = context.getLayoutInflater();
        rootView = inflater.inflate(R.layout.d_pay, null);
        DecimalFormat df = new DecimalFormat("00");
        View xv = rootView.findViewById(R.id.dialog_edit_x);
        xv.setOnClickListener(v -> {
            dismiss();
        });
        dialog = new AlertDialog.Builder(context, R.style.DialogFragmentStyle)

                .setView(rootView)
                .create();
        rootView.findViewById(R.id.dialog_blank).setOnClickListener(v -> dialog.dismiss());

        rootView.findViewById(R.id.pay_zfb_lay).setOnClickListener(v -> {
            payType = 0;
            changePayType();
        });

        rootView.findViewById(R.id.pay_wx_lay).setOnClickListener(v -> {
            payType = 1;
            changePayType();
        });


        CheckBox checkBox =rootView.findViewById(R.id.agreement_check);
        rootView.findViewById(R.id.btn_to_phone_login).setOnClickListener(v -> {
//            if (!checkBox.isChecked()){
//                ToastUtils.showToast("请先同意续费协议");
//                return;
//            }
            if (onMothSelectedListener != null) {
                onMothSelectedListener.onSubmit(
                        payType
                );
            }
            dialog.dismiss();
        });

//        SpannableString spannableString = getSpannableString(context);
        TextView t = rootView.findViewById(R.id.text_login_agreement);
//        t.setText(spannableString);
//        t.setOnClickListener(v -> {
//            context.startActivity(new Intent(context, AgreementActivity.class)
//                    .putExtra("type", 6)
//            );
//        });


        changePayType();
        Window window = dialog.getWindow();
        if (window != null) {
            // 设置全屏窗口的属性
            window.setGravity(Gravity.BOTTOM);
            window.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT);
            window.setBackgroundDrawableResource(android.R.color.transparent);
        }
    }

    private SpannableString getSpannableString(Activity context) {
        SpannableString spannableString = new SpannableString("同意《自动续费协议》到期自动续费，可随时取消");//
        ClickableSpan clickableSpan = new ClickableSpan() {
            @Override
            public void onClick(@NonNull View widget) {
                Log.e("SpannableString" ,"onClick");
                // 处理点击事件
                context.startActivity(new Intent(context, AgreementActivity.class)
                        .putExtra("type", 6)
                );
            }

            @Override
            public void updateDrawState(@NonNull TextPaint ds) {
                super.updateDrawState(ds);
                ds.setColor(context.getResources().getColor(R.color.gray_333333)); // 设置点击文字的颜色
                ds.setUnderlineText(false); // 设置下划线
            }
        };


        spannableString.setSpan(clickableSpan, 2, 10, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return spannableString;
    }


    public void changePayType() {
        if (rootView == null) return;
        ImageView ic1 = rootView.findViewById(R.id.pay_icon_zfb);
        ImageView ic2 = rootView.findViewById(R.id.pay_icon_wx);
        switch (payType) {
            case 0:
                ic1.setImageResource(R.mipmap.ic_pay_check);
                ic2.setImageResource(R.mipmap.ic_pay_check_un);
                break;
            case 1:
                ic2.setImageResource(R.mipmap.ic_pay_check);
                ic1.setImageResource(R.mipmap.ic_pay_check_un);
                break;
        }

    }


    public interface OnMothSelectedListener {
        public void onSubmit(int payType);
    }


    public void show(float price) {
        if (rootView != null) {
            DecimalFormat df = new DecimalFormat("0.00");
            String s = "￥" + df.format((float)price/100);
            TextView t1 = rootView.findViewById(R.id.pay_price_zfb);
            TextView t2 = rootView.findViewById(R.id.pay_price_wx);
            t1.setText(s);
            t2.setText(s);
        }

        dialog.show();
    }


    public void dismiss() {
        dialog.dismiss();
    }
}
