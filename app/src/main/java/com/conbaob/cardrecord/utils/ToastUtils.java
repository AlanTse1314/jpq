package com.conbaob.cardrecord.utils;

import android.app.Activity;
import android.content.Context;
import android.view.Gravity;
import android.widget.TextView;
import android.widget.Toast;

import com.conbaob.cardrecord.R;
import com.conbaob.cardrecord.base.App;


public class ToastUtils {
    public static void showToast(int messageID) {

        showToast(App.getInstance(), messageID);

    }

    public static void showToast(String message) {

        showToast(App.getInstance(), message);

    }


    public static void showToast(String message, int duration) {

        showToast(App.getInstance(), message, duration);

    }

    public static void showToast(Context context, int resId) {

        showToast(context, context.getString(resId), Toast.LENGTH_SHORT);

    }

    public static void showToast(Context context, String message) {

        showToast(context, message, Toast.LENGTH_SHORT);

    }

    public static void showToast(Activity context, int resId) {

        showToast(context, context.getString(resId), Toast.LENGTH_SHORT);

    }

    public static void showToast(Activity context, int resId, int duration) {

        showToast(context, context.getString(resId), duration);

    }

    private static void showToast(Activity context, String message) {

        showToast(context, message, Toast.LENGTH_SHORT);

    }

    static Toast toast;

    static TextView contentView;

    private static void showToast(Context context, String message, int duration) {

        if (context == null) {

            return;

        }

        try {

            if (toast == null || contentView == null) {

                int dp30 = 40;

                int dp20 = 30;

                contentView = new TextView(context);

                contentView.setGravity(Gravity.BOTTOM);

                contentView.setBackgroundResource(R.drawable.toast_bg);

                contentView.setTextSize(16);

                contentView.setTextColor(context.getResources().getColor(R.color.gray_333333));

                contentView.setPadding(dp30, dp20, dp30, dp20);

                toast = new Toast(context);
                toast.setView(contentView);


                toast.setGravity(Gravity.BOTTOM, 0, context.getResources().getDimensionPixelOffset(R.dimen.dp_100));


                toast.setDuration(duration);

            }

            contentView.setText(message);

            toast.show();

        } catch (Exception e) {

            Toast.makeText(context, message, duration).show();

            e.printStackTrace();

        }

    }

}


