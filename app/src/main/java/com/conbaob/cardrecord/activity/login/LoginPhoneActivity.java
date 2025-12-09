package com.conbaob.cardrecord.activity.login;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.net.Uri;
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
import android.widget.CompoundButton;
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


public class LoginPhoneActivity extends BaseActivity implements View.OnClickListener {

    TextView editGetCode;
    Handler handler = new Handler();
    int timeCount = 0;
    Runnable run;
    EditText editPhone, editCode;
    TextView btnSubmit;
    String phoneStr, codeStr;
    CheckBox checkBox;

    @Override
    protected int initContentView() {
        return R.layout.a_login_phone;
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
        initAgreement();
        run = () -> {
            if (timeCount > 0) {
                handler.postDelayed(run, 1000);
                editGetCode.setText("获取验证码(" + timeCount + "）");
                timeCount--;
            } else {
                editGetCode.setText("获取验证码");
            }
        };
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
//                btnSubmit.setEnabled(codeStr.length() == 6);
            }
        });

        checkBox.setOnCheckedChangeListener((buttonView, isChecked) -> {
            btnSubmit .setEnabled(isChecked);
        });


    }

    @Override
    public void onClick(View view) {
        int id = view.getId();
        if (id == R.id.btn_phone_login) {

            if (!checkBox.isChecked()) {
                Toast.makeText(this, "请先同意《用户协议》和《隐私政策》", Toast.LENGTH_SHORT).show();
                return;
            }
            getCode();
//            loginPhone();
        } else if (id == R.id.text_login_tlile) {
            finish();
        } else if (id == R.id.text_login_get_code) {
            getCode();
        }
    }

    private void initAgreement() {
        TextView t = findViewById(R.id.text_login_agreement);
        t.setMovementMethod(LinkMovementMethod.getInstance());
        SpannableString spannableString = new SpannableString("我已阅读并同意《用户协议》和《隐私政策》");//
        ClickableSpan clickableSpan = new ClickableSpan() {
            @Override
            public void onClick(@NonNull View widget) {
                // 处理点击事件
                startActivity(new Intent(LoginPhoneActivity.this, AgreementActivity.class)
                        .putExtra("type", 1)
                );
            }

            @Override
            public void updateDrawState(@NonNull TextPaint ds) {
                super.updateDrawState(ds);
                ds.setColor(getResources().getColor(R.color.gray_333333)); // 设置点击文字的颜色
                ds.setUnderlineText(false); // 设置下划线
            }
        };

        ClickableSpan clickableSpan2 = new ClickableSpan() {
            @Override
            public void onClick(@NonNull View widget) {
                // 处理点击事件
                startActivity(new Intent(LoginPhoneActivity.this, AgreementActivity.class)
                        .putExtra("type", 2)
                );
            }

            @Override
            public void updateDrawState(@NonNull TextPaint ds) {
                super.updateDrawState(ds);
                ds.setColor(getResources().getColor(R.color.gray_333333)); // 设置点击文字的颜色
                ds.setUnderlineText(false); // 设置下划线
            }
        };

        spannableString.setSpan(clickableSpan, 7, 13, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        spannableString.setSpan(clickableSpan2, 14, 20, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        t.setText(spannableString);
    }

    @SuppressLint("CheckResult")
    private void getCode() {
//        if (timeCount > 0) return;
        phoneStr = String.valueOf(editPhone.getText());
        if (phoneStr.isEmpty()) {
            Toast.makeText(this, "请输入手机号", Toast.LENGTH_SHORT).show();
            return;
        }
//        timeCount = 60;
//        handler.postDelayed(run, 1000);


        HashMap<String, String> hashMap = new HashMap<>();
        hashMap.put("phone", phoneStr);



        RetrofitUtils.getInstace()
                .getApiService()
                .postData(Api.GET_PHONE_LOGIN_CODE, hashMap)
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
                });
        startActivity(new Intent(this,LoginPhone2Activity.class) .putExtra("phone" ,phoneStr));
        finish();
    }


}
