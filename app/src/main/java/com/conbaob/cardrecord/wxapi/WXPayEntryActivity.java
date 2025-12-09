package com.conbaob.cardrecord.wxapi;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Message;
import android.util.Log;
import android.widget.Toast;

import com.conbaob.cardrecord.activity.login.AfterLogin;
import com.conbaob.cardrecord.contants.Constant_Base;
import com.conbaob.cardrecord.contants.Constant_SP;
import com.conbaob.cardrecord.network.JsonResult;
import com.conbaob.cardrecord.network.RetrofitUtils;

import com.conbaob.cardrecord.utils.SPUtils;
import com.conbaob.cardrecord.utils.ToastUtils;
import com.google.gson.Gson;
import com.tencent.mm.opensdk.constants.ConstantsAPI;
import com.tencent.mm.opensdk.modelbase.BaseReq;
import com.tencent.mm.opensdk.modelbase.BaseResp;
import com.tencent.mm.opensdk.openapi.IWXAPI;
import com.tencent.mm.opensdk.openapi.IWXAPIEventHandler;
import com.tencent.mm.opensdk.openapi.WXAPIFactory;

import org.json.JSONObject;

import java.lang.ref.WeakReference;
import java.util.HashMap;

import io.reactivex.Observer;
import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.disposables.Disposable;
import io.reactivex.schedulers.Schedulers;

public class WXPayEntryActivity extends Activity implements IWXAPIEventHandler {
    private static String TAG = "MicroMsg.WXPayEntryActivity";

    private IWXAPI api;
    private MyHandler handler;

    private static class MyHandler extends Handler {
        private final WeakReference<WXPayEntryActivity> wxEntryActivityWeakReference;

        public MyHandler(WXPayEntryActivity wxEntryActivity) {
            wxEntryActivityWeakReference = new WeakReference<WXPayEntryActivity>(wxEntryActivity);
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
//
        finish();
    }

    @Override
    public void onResp(BaseResp resp) {
        if (resp.getType() == ConstantsAPI.COMMAND_PAY_BY_WX) {
            Log.d(TAG, "onPayFinish,errCode=" + resp.errCode);
//            Toast.makeText(this, "" + resp.errCode, Toast.LENGTH_SHORT);
//            AlertDialog.Builderbuilder=newAlertDialog.Builder(this);
//            builder.setTitle(R.string.app_tip);
            if (resp.errCode == -2) {
                Toast.makeText(this, "用户取消支付", Toast.LENGTH_SHORT).show();

                finish();
            } else if (resp.errCode == -1) {
//                Toast.makeText(this,"错误",Toast.LENGTH_SHORT);
                finish();
            } else {
                Toast.makeText(this, "支付成功", Toast.LENGTH_SHORT).show();
                AfterLogin.getUser(this, true);
            }


        }
    }


    public void getUser(Context context) {
        HashMap<String, String> hashMap = new HashMap<>();
        RetrofitUtils.getInstace()
                .getApiService()
                .getUser()
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(new Observer<JsonResult<Object>>() {
                    @Override
                    public void onSubscribe(Disposable d) {
                    }

                    @Override
                    public void onNext(JsonResult<Object> jsonResult) {
                        try {
                            Gson gson = new Gson();
                            JSONObject jsonObject = new JSONObject(gson.toJson(jsonResult.getData()));
                            SPUtils.put(context, Constant_SP.USERINFO, jsonObject.toString());
                            SPUtils.put(context, Constant_SP.REFRESHUSER, true);
                            WXPayEntryActivity.this.finish();

                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }

                    @Override
                    public void onError(Throwable e) {
                    }

                    @Override
                    public void onComplete() {
                    }
                });
    }


}