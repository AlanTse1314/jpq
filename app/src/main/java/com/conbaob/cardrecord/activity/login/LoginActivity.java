package com.conbaob.cardrecord.activity.login;

import android.content.Intent;
import android.os.Build;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.view.View;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.conbaob.cardrecord.R;
import com.conbaob.cardrecord.base.BaseActivity;
import com.conbaob.cardrecord.utils.ToastUtils;


public class LoginActivity extends BaseActivity implements View.OnClickListener {
    CheckBox checkBox;

    @Override
    protected int initContentView() {
        return R.layout.a_login;
    }

    @Override
    protected void initOptions() {
        initAgreement();
        findViewById(R.id.btn_wechat_login).setOnClickListener(this);
        findViewById(R.id.btn_to_phone_login).setOnClickListener(this);
        findViewById(R.id.text_login_tlile_t).setOnClickListener(this);
        findViewById(R.id.text_login_tlile).setOnClickListener(this);
        String manufacturer = Build.MANUFACTURER;
        checkBox = findViewById(R.id.agreement_check);
    }

    @Override
    public void onClick(View view) {
        int id = view.getId();
        if (id == R.id.btn_wechat_login) {
//            ToastUtils.showToast("登录成功");
//            startActivity(new Intent(this, MainActivity.class));

            if (!checkBox.isChecked()) {
                ToastUtils.showToast("请先同意《用户协议》和《隐私政策》");
                return;
            }
            wechatLogin();

        } else if (id == R.id.btn_to_phone_login) {
            startActivity(new Intent(this, LoginPhoneActivity.class));
        } else if (id == R.id.text_login_tlile||id == R.id.text_login_tlile_t) {
            finish();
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
                startActivity(new Intent(LoginActivity.this, AgreementActivity.class)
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
                startActivity(new Intent(LoginActivity.this, AgreementActivity.class)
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

    private void wechatLogin() {
//        final SendAuth.Req req = new SendAuth.Req();
//        req.scope = "snsapi_userinfo";
//        req.state = "diandi_wx_login";
//        App.getWxApi().sendReq(req);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
    }
}
