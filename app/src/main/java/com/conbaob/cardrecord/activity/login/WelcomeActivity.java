package com.conbaob.cardrecord.activity.login;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.conbaob.cardrecord.R;
import com.conbaob.cardrecord.activity.MainActivity;
import com.conbaob.cardrecord.base.App;
import com.conbaob.cardrecord.beans.app.User;
import com.conbaob.cardrecord.contants.Constant_SP;
import com.conbaob.cardrecord.utils.LoginUtils;
import com.conbaob.cardrecord.utils.SPUtils;

public class WelcomeActivity extends AppCompatActivity {

    @SuppressLint("MissingInflatedId")
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.a_welcome_lay);

//        initViews();
        initOptions();
    }


    protected void initOptions() {
        boolean isFirstLogin = (boolean) SPUtils.get(this, "isFirstLogin", true);
//        if (isFirstLogin) {
//            showPrivacyDialog();
//            return;
//        }
        autoLogin();
//        Log.e("getScreenWidthDp", CommonUtils.getScreenWidthDp(this) + "");

    }

    public void autoLogin() {

        String auth_string = String.valueOf(SPUtils.get(App.getInstance(), Constant_SP.AUTHORIZATION, ""));
//        initUM();
        if (auth_string.isEmpty()) {
//            toLogin();
            toMain();

        } else {
            User user = LoginUtils.refreshUser(this);
            if (user == null) {
                AfterLogin.initAfterLogin(this);
            } else {
                toMain();
            }

//            HashMap<String, String> hashMap = new HashMap<>();
//            hashMap.put("oldToken", auth_string);
//            RetrofitUtils.getInstace()
//                    .getApiService()
//                    .postData(Api.AUTO_LOGIN, hashMap)
//                    .subscribeOn(Schedulers.io())
//                    .observeOn(AndroidSchedulers.mainThread())
//                    .subscribe(jsonResult -> {
//                        if (jsonResult.getCode() == Api.STATUS_OK) {
//                            String json = new Gson().toJson(jsonResult.getData());
//                            json = json.replaceAll("\"", "");
//                            try {
//                                SPUtils.put(this, Constant_SP.AUTHORIZATION, json);
//                                AfterLogin.initAfterLogin(this);
//
//                            } catch (Exception e) {
//                                toMain();
//                            }
//                        } else {
//                            SPUtils.remove(this, Constant_SP.USERINFO, SPUtils.FILE_NAME);
//                            toMain();
////                            RetrofitUtils.showConnError(null, jsonResult.getMsg());
//                        }
//                    }, throwable -> {
////                        RetrofitUtils.showConnError((Exception) throwable, null);
//                        Log.e("LoginPhone", throwable.toString());
//                        toMain();
//                    }));
        }
    }


    private void toMain() {
        Handler handler = new Handler();
        handler.postDelayed(() -> {
            startActivity(new Intent(this, MainActivity.class));
            finish();
        }, 1000);

    }
}
