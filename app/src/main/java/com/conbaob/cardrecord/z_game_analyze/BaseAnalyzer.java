package com.conbaob.cardrecord.z_game_analyze;

import android.content.Context;
import android.graphics.Bitmap;
import android.os.Handler;
import android.os.HandlerThread;

import com.conbaob.cardrecord.beans.GameSetting;

import lombok.Getter;
import lombok.Setter;

public abstract class BaseAnalyzer {


    @Getter
    @Setter
    protected String tag = "";

    @Setter
    protected Context context;

    protected Handler handler = new Handler();

    protected Handler treadHandler;
    protected HandlerThread handlerThread;

    protected GameSetting gameSetting;

    public abstract void reSet();


    public void dealBitmap(Context context, Bitmap bitmap) {
        this.context = context;
        if (handlerThread == null) {
            handlerThread = new HandlerThread(this.getTag());
            handlerThread.start();
            treadHandler = new Handler(handlerThread.getLooper());
        }

        Bitmap copiedBitmap = bitmap.copy(Bitmap.Config.ARGB_8888, true);

        treadHandler.post(() -> {
            _dealBitmap(context, copiedBitmap);

        });
        bitmap.recycle();
        bitmap = null;
    }


    public abstract void _dealBitmap(Context context, Bitmap bitmap);

    public void init() {
        gameSetting = GameSetting.loadFromSP(context);
    }

    public void onDestroy() {
        if (handlerThread != null) {
            handlerThread.quitSafely();
            handlerThread = null;
            treadHandler = null;
        }
    }


}
