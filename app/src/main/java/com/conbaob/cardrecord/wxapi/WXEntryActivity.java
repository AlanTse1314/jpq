package com.conbaob.cardrecord.wxapi;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Message;
import android.util.Log;

import com.conbaob.cardrecord.activity.login.AfterLogin;
import com.conbaob.cardrecord.contants.Constant_Base;
import com.conbaob.cardrecord.contants.Constant_SP;
import com.conbaob.cardrecord.network.Api;
import com.conbaob.cardrecord.network.RetrofitUtils;
import com.conbaob.cardrecord.utils.SPUtils;
import com.conbaob.cardrecord.utils.ToastUtils;
import com.google.gson.Gson;
import com.tencent.mm.opensdk.constants.ConstantsAPI;
import com.tencent.mm.opensdk.modelbase.BaseReq;
import com.tencent.mm.opensdk.modelbase.BaseResp;
import com.tencent.mm.opensdk.modelmsg.SendAuth;
import com.tencent.mm.opensdk.modelmsg.ShowMessageFromWX;
import com.tencent.mm.opensdk.modelmsg.WXAppExtendObject;
import com.tencent.mm.opensdk.modelmsg.WXMediaMessage;
import com.tencent.mm.opensdk.openapi.IWXAPI;
import com.tencent.mm.opensdk.openapi.IWXAPIEventHandler;
import com.tencent.mm.opensdk.openapi.WXAPIFactory;

import java.lang.ref.WeakReference;
import java.util.HashMap;

import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.schedulers.Schedulers;

public class WXEntryActivity extends Activity implements IWXAPIEventHandler {
    private static String TAG = "MicroMsg.WXEntryActivity";

    private IWXAPI api;
    private MyHandler handler;

    private static class MyHandler extends Handler {
        private final WeakReference<WXEntryActivity> wxEntryActivityWeakReference;

        public MyHandler(WXEntryActivity wxEntryActivity) {
            wxEntryActivityWeakReference = new WeakReference<WXEntryActivity>(wxEntryActivity);
        }

        @Override
        public void handleMessage(Message msg) {

            int tag = msg.what;
//            ToastUtils.showToast(msg.getData().toString());

            switch (tag) {
                case NetworkUtil.GET_TOKEN: {
                    ToastUtils.showToast(msg.getData().toString());
                }
            }
        }
    }


    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        api = WXAPIFactory.createWXAPI(this, Constant_Base.APP_ID, false);
        handler = new MyHandler(this);

        try {
            Intent intent = getIntent();
            api.handleIntent(intent, this);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);

        setIntent(intent);
        api.handleIntent(intent, this);
    }

    @Override
    public void onReq(BaseReq req) {
//        Toast.makeText(this, req.getType()+"  aaaa ", Toast.LENGTH_SHORT).show();
        switch (req.getType()) {
            case ConstantsAPI.COMMAND_GETMESSAGE_FROM_WX:
                goToGetMsg();
                break;
            case ConstantsAPI.COMMAND_SHOWMESSAGE_FROM_WX:
                goToShowMsg((ShowMessageFromWX.Req) req);
                break;
            default:
                break;
        }
        finish();
    }

    @Override
    public void onResp(BaseResp resp) {
        int result = 0;
        switch (resp.errCode) {
            case BaseResp.ErrCode.ERR_OK:
                wechatLogin(((SendAuth.Resp) resp).code);
//                result = R.string.errcode_success;
                break;
            case BaseResp.ErrCode.ERR_USER_CANCEL:
//                result = R.string.errcode_cancel;
                break;
            case BaseResp.ErrCode.ERR_AUTH_DENIED:
//                result = R.string.errcode_deny;
                break;
            case BaseResp.ErrCode.ERR_UNSUPPORT:
//                result = R.string.errcode_unsupported;
                break;
            default:
//                result = R.string.errcode_unknown;
                break;
        }
//        Toast.makeText(this, getString(result), Toast.LENGTH_SHORT).show();
        finish();
    }

    private void goToGetMsg() {
//        Intent intent = new Intent(this, GetFromWXActivity.class);
//        intent.putExtras(getIntent());
//        startActivity(intent);
//        finish();
    }

    private void goToShowMsg(ShowMessageFromWX.Req showReq) {
        WXMediaMessage wxMsg = showReq.message;
        WXAppExtendObject obj = (WXAppExtendObject) wxMsg.mediaObject;
        StringBuffer msg = new StringBuffer();
        msg.append("description: ");
        msg.append(wxMsg.description);
        msg.append("\n");
        msg.append("extInfo: ");
        msg.append(obj.extInfo);
        msg.append("\n");
        msg.append("filePath: ");
        msg.append(obj.filePath);
    }

    @SuppressLint("CheckResult")
    private void wechatLogin(String wechatCode) {
        HashMap<String, String> hashMap = new HashMap<>();
        hashMap.put("code", wechatCode);
        RetrofitUtils.getInstace().
                getApiService().
                postData(Api.WECHAT_LOGIN, hashMap).
                subscribeOn(Schedulers.io()).
                observeOn(AndroidSchedulers.mainThread()).
                subscribe(jsonResult -> {
                    if (jsonResult.getCode() == Api.STATUS_OK) {
                        String json = new Gson().toJson(jsonResult.getData());
                        json = json.replaceAll("\"", "");

                        try {
//                            Toast.makeText(this, json, Toast.LENGTH_SHORT).show();
                            SPUtils.put(this, Constant_SP.AUTHORIZATION, json);
                            AfterLogin.initAfterLogin(this);

                        } catch (Exception e) {
                        }
                    } else {
                        RetrofitUtils.showConnError(null, jsonResult.getMsg());
                    }
                }, throwable ->

                {
                    RetrofitUtils.showConnError((Exception) throwable, null);
                    Log.e("LoginPhone", throwable.toString());
                });
    }


//    private void getUser() {
//        HashMap<String, String> hashMap = new HashMap<>();
//        RetrofitUtils.getInstace()
//                .getApiService()
//                .getUser()
//                .subscribeOn(Schedulers.io())
//                .observeOn(AndroidSchedulers.mainThread())
//                .subscribe(new Observer<JsonResult<User>>() {
//                    @Override
//                    public void onSubscribe(Disposable d) {
//                    }
//                    @Override
//                    public void onNext(JsonResult<User> jsonResult) {
//                        try {
//                            User user = jsonResult.getData();
//                            SPUtils.put(WXEntryActivity.this, Constant.SP.USERINFO, user);
//                            startActivity(new Intent(WXEntryActivity.this, MainActivity.class)
//                                    .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK)
//                            );
//                        }catch (Exception e){
//                            e.printStackTrace();
//                        }
//                    }
//                    @Override
//                    public void onError(Throwable e) {
//                    }
//
//                    @Override
//                    public void onComplete() {
//                    }
//                });
//    }


}