package com.conbaob.cardrecord.base;

import android.app.Application;
import android.content.Context;




public class App extends Application {

    private static Context mContext;

    @Override
    public void onCreate() {
        super.onCreate();
        mContext = getApplicationContext();
        registToWX();
        /*工具类初始化*/
//        EnvUtils.setEnv(EnvUtils.EnvEnum.SANDBOX);
    }

//    private static IWXAPI api;
//
    private void registToWX() {
//        //AppConst.WEIXIN.APP_ID是指你应用在微信开放平台上的AppID，记得替换。
//        api = WXAPIFactory.createWXAPI(this, Constant.APP_ID, false);
//        // 将该app注册到微信
//        api.registerApp(Constant.APP_ID);
//
//
    }

    private void initUmeng() {
//        UMConfigure.init(this,appkey,channel,UMConfigure.DEVICE_TYPE_PHONE,"")
    }


//    public static IWXAPI getWxApi() {
//        return api;
//    }

    public static Context getInstance() {
        return mContext;
    }

    private boolean isForeground = false; // 记录应用的前后台状态


}
