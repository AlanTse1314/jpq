package com.conbaob.cardrecord.utils;

import android.content.ContentValues;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.View;

import com.conbaob.cardrecord.base.App;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

public class CommonUtils {
    public static String getJsonFromAsset(String fileName) {
        try {
            String jsonArr = "";
            InputStream is = App.getInstance().getAssets().open("json/" + fileName);
            int size = is.available();
            byte[] buffer = new byte[size];
            is.read(buffer);
            is.close();
            String json = new String(buffer, "UTF-8");

            return json;
        } catch (IOException e) {
            e.printStackTrace();
        }
        return "";
    }


    static String Oaid = "";
    public static String getOAID(Context context) {
        Log.d("Oaid", "getOaid");
        boolean isFirstLogin = (boolean) SPUtils.get(context, "isFirstLogin", true);
        if (isFirstLogin) {
            return "";
        }
        if (Oaid == null || Oaid.isEmpty()) {
            Log.d("Oaid", "getOaidsdk");
//            UMConfigure.getOaid(context, s -> {
//                Oaid = s;
//                Log.d("Oaid", "s");
//            });
        }

        return Oaid;
    }




    public static Uri saveImageToGallery(Context context, Bitmap bitmap, String title) {
        ContentValues values = new ContentValues();
        values.put(MediaStore.Images.Media.DISPLAY_NAME, title + ".jpg");
        values.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");

        // Android 10+ 指定保存路径
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/card_test");
            values.put(MediaStore.Images.Media.IS_PENDING, 1);
        }

        Uri uri = null;
        try {
            uri = context.getContentResolver().insert(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
            if (uri != null) {
                try (OutputStream out = context.getContentResolver().openOutputStream(uri)) {
                    if (bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            values.clear();
                            values.put(MediaStore.Images.Media.IS_PENDING, 0);
                            context.getContentResolver().update(uri, values, null, null);
                        }
                        return uri;
                    }
                }
            }
        } catch (Exception e) {
            if (uri != null) {
                context.getContentResolver().delete(uri, null, null);
            }
            Log.e("MediaStore", "Error saving image", e);
        }
        return null;
    }


    public static void drawView(Context context, View v, Canvas canvas, int width, int height, float curScale , int dy) {
        if (v == null) return;
        DisplayMetrics displayMetrics = context.getResources().getDisplayMetrics();
//        //屏幕宽高
        int widthPx = 2400;
        int heightPx = 1080;
//        int widthPx = displayMetrics.widthPixels;
//        int heightPx = displayMetrics.heightPixels;
        float wb = ((float) width) / ((float) widthPx);
        float hb = ((float) height) / ((float) heightPx);

        float sec = Math.min(wb, hb);

        float mTop = 0;

        //重新计算缩放比例
        float sca = sec * curScale;

        mTop = (hb - wb) * sca;
        // 创建一个Matrix对象
        Matrix matrix = new Matrix();
        matrix.setScale(sca, sca);
        // 使用Matrix缩放Canvas
        canvas.concat(matrix);



        // 计算水印原点应在位置

        int dx = 0;

//        Log.e("addWatermarkToBitmap",
//                "pl:" + pl + " pt:" + pt
//                        + " vl:" + vl + " vt:" + vt
//                        + " dx:" + dx + " dy:" + dy);
        canvas.translate(dx, dy);
        v.draw(canvas); // 然后绘制水印View

    }
}
