package com.conbaob.cardrecord.activity.login;

import android.content.Intent;
import android.os.Handler;
import android.text.Editable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.TextWatcher;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.util.Log;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;

import com.conbaob.cardrecord.R;
import com.conbaob.cardrecord.base.BaseActivity;
import com.conbaob.cardrecord.network.Api;
import com.conbaob.cardrecord.network.RetrofitUtils;
import com.conbaob.cardrecord.utils.SPUtils;
import com.google.gson.Gson;

import java.util.HashMap;

import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.schedulers.Schedulers;


public class LoginPhone2Activity extends BaseActivity implements View.OnClickListener {

    TextView editGetCode;
    Handler handler = new Handler();
    int timeCount = 60;
    Runnable run;
    EditText editPhone, editCode;
    TextView btnSubmit;
    String phoneStr, codeStr;
    CheckBox checkBox;

    @Override
    protected int initContentView() {
        return R.layout.a_login_phone_2;
    }

    @Override
    protected void initOptions() {
        getWindow().setStatusBarColor(getResources().getColor(R.color.white));
        findViewById(R.id.btn_phone_login).setOnClickListener(this);
        findViewById(R.id.text_login_tlile).setOnClickListener(this);
        editPhone = findViewById(R.id.edit_login_phone);
        editCode = findViewById(R.id.edit_login_code);
        editGetCode = findViewById(R.id.text_login_get_code);
        btnSubmit = findViewById(R.id.btn_phone_login);
        checkBox = findViewById(R.id.agreement_check);
        btnSubmit.setOnClickListener(this);
        editGetCode.setOnClickListener(this);

        phoneStr = getIntent().getStringExtra("phone");
        TextView tv = findViewById(R.id.text_login_sub_tlile_1);
        tv.setText("验证码已发送到" + phoneStr);



        run = () -> {
            if (timeCount > 0) {
                handler.postDelayed(run, 1000);
                editGetCode.setText("重新发送(" + timeCount + "）");
                timeCount--;
            } else {
                editGetCode.setText("重新发送");
            }
        };

        handler.postDelayed(run, 1000);

        editCode.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence charSequence, int i, int i1, int i2) {
            }

            @Override
            public void onTextChanged(CharSequence charSequence, int i, int i1, int i2) {
            }

            @Override
            public void afterTextChanged(Editable editable) {
                codeStr = editCode.getText().toString();
                btnSubmit.setEnabled(codeStr.length() == 4);
            }
        });

    }

    @Override
    public void onClick(View view) {
        int id = view.getId();
        if (id == R.id.btn_phone_login) {



            loginPhone();
        } else if (id == R.id.text_login_tlile) {
            finish();

        } else if (id == R.id.text_login_get_code) {
            getCode();
        }
    }



    private void getCode() {
        if (timeCount > 0) return;
//        phoneStr = String.valueOf(editPhone.getText());
//        if (phoneStr.isEmpty()) {
//            Toast.makeText(this, "请输入手机号", Toast.LENGTH_SHORT).show();
//            return;
//        }
        timeCount = 60;
        handler.postDelayed(run, 1000);


        HashMap<String, String> hashMap = new HashMap<>();
        hashMap.put("phone", phoneStr);
        addDisposable(RetrofitUtils.getInstace()
                .getApiService()
                .getData(Api.GET_PHONE_LOGIN_CODE, hashMap)
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(jsonResult -> {
                    if (jsonResult.getCode() == Api.STATUS_OK) {
                        String json = new Gson().toJson(jsonResult.getData());
//                        setData(json);
                        try {
//                            json.replace(".0", "");
//                            Toast.makeText(this, json, Toast.LENGTH_SHORT).show();
                        } catch (Exception e) {
                        }
//                        editCode.setText(json);
                    } else {
                        RetrofitUtils.showConnError(null, jsonResult.getMsg());
                    }
                }, throwable -> {
                    RetrofitUtils.showConnError((Exception) throwable, null);
                    Log.e("LoginPhone", throwable.toString());
                }));
    }

    private void loginPhone() {
        HashMap<String, String> hashMap = new HashMap<>();
        hashMap.put("phone", phoneStr);
        hashMap.put("code", codeStr);
        addDisposable(RetrofitUtils.getInstace()
                .getApiService()
                .postData(Api.PHONE_LOGIN, hashMap)
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(jsonResult -> {
                    if (jsonResult.getCode() == Api.STATUS_OK) {
                        String json = new Gson().toJson(jsonResult.getData());
                        json = json.replaceAll("\"", "");
//                        setData(json);
                        try {
//                            Toast.makeText(this, json, Toast.LENGTH_SHORT).show();
                            SPUtils.put(this, RetrofitUtils.AUTHORIZATION, json);
//                            startActivity(new Intent(this, MainActivity.class)
//                                    .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK)
//                            );

                            AfterLogin.initAfterLogin(this);
                        } catch (Exception e) {
                        }


                    } else {
                        RetrofitUtils.showConnError(null, jsonResult.getMsg());
                    }
                }, throwable -> {
                    RetrofitUtils.showConnError((Exception) throwable, null);
                    Log.e("LoginPhone", throwable.toString());
                }));
    }
}
