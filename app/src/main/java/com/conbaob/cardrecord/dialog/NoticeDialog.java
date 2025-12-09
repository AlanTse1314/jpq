package com.conbaob.cardrecord.dialog;



import android.app.AlertDialog;
import android.app.Dialog;
import android.app.DialogFragment;
import android.app.FragmentManager;
import android.os.Bundle;
import android.text.Html;
import android.text.SpannableString;
import android.text.method.LinkMovementMethod;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.widget.TextView;

import androidx.annotation.NonNull;


import com.conbaob.cardrecord.R;

import java.text.DateFormat;
import java.text.SimpleDateFormat;

import lombok.Setter;


/**
 * Created by Jack on 2017/2/17.
 */

public class NoticeDialog extends DialogFragment {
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
            rootView = inflater.inflate(R.layout.d_privacy, null);
            TextView t1 = rootView.findViewById(R.id.dialog_submit_t_1);
            TextView t2 = rootView.findViewById(R.id.dialog_submit_t_2);
            setCancelable(false);
            t2.setMovementMethod(LinkMovementMethod.getInstance());
            String text = "本应用<b><u>不是外挂软件，仅通过视觉识别手机屏幕上的文字进行统计</u></b>，" +
                    "是一款通用扑克文字<b><u>视觉识别软件</u></b>，在任何的形式和程度上，" +
                    "没有涉及破译或修改游戏源代码，没有涉及破译或修改游戏客户端，" +
                    "没有涉及破译或修改游戏数据封包，没有涉及破译或修改游戏内存，" +
                    "和外挂软件在<b><u>技术原理上有着本质区别</u></b>，不会在游戏内自动点击操作游戏，" +
                    "不会干扰游戏客户端和游戏服务器的正常运行。" +
                    "另，<b><u>由于参考统计结果或违反游戏协议与相关规定对您造成的一切损失本应用概不负责。</u></b>";


            SpannableString spannableString = new SpannableString(Html.fromHtml(text,0));//

            rootView.findViewById(R.id.root_p_d).setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {

                }
            });


            t2.setText(spannableString);

            dialog = new AlertDialog.Builder(getActivity())
                    .setTitle(mDialogTitle)
                    .setView(rootView)
                    .setCancelable(false)
                    .create();

            rootView.findViewById(R.id.dialog_month_submit).setOnClickListener(v -> {
                        if (onSubmitClickListener != null) {
                            onSubmitClickListener.onSubmit();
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

    public void setTitle(String t1, String t2) {
        try {
            TextView tv1 = rootView.findViewById(R.id.dialog_submit_t_1);
            tv1.setText(t1);
            TextView tv2 = rootView.findViewById(R.id.dialog_submit_t_2);
            tv2.setText(t2);
        } catch (Exception e) {
            e.printStackTrace();
        }

    }


    public interface OnSubmitClickListener {
        public void onSubmit();

        public void onCancel();
    }


    @Setter
    OnPrivacyClick onPrivacyClick;

    public interface OnPrivacyClick {
        public void toPrivacy(int type);
    }


    @Override
    public void show(FragmentManager manager, String tag) {
        if (manager.findFragmentByTag(tag) == null) {
            super.show(manager, tag);
        }
    }


}