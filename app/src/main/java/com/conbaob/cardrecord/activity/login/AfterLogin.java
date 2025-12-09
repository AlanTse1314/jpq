package com.conbaob.cardrecord.activity.login;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;


import com.conbaob.cardrecord.activity.MainActivity;
import com.conbaob.cardrecord.contants.Constant_SP;
import com.conbaob.cardrecord.network.JsonResult;
import com.conbaob.cardrecord.network.RetrofitUtils;
import com.conbaob.cardrecord.utils.LoginUtils;
import com.conbaob.cardrecord.utils.SPUtils;
import com.google.gson.Gson;

import org.json.JSONObject;

import java.util.HashMap;

import io.reactivex.Observer;
import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.disposables.Disposable;
import io.reactivex.schedulers.Schedulers;

public class AfterLogin {
    public static void initAfterLogin(Context context) {
        getUser(context, true);
    }

   public static void getUser(Context context, boolean toMain) {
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

                            if (toMain) {
                                new Handler().postDelayed(() -> {
                                    context.startActivity(new Intent(context, MainActivity.class)
                                            .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK)
                                    );

                                }, 100);
                            } else {
                                LoginUtils.refreshUser(context);
                            }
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