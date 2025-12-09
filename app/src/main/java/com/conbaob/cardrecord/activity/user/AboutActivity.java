package com.conbaob.cardrecord.activity.user;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.widget.TextView;

import com.conbaob.cardrecord.R;
import com.conbaob.cardrecord.activity.login.AgreementActivity;
import com.conbaob.cardrecord.base.BaseActivity;


public class AboutActivity extends BaseActivity {
    @Override
    protected int initContentView() {
        return R.layout.a_about;
    }

    @Override
    protected void initOptions() {

        initToolbar("关于我们");

        TextView textView = findViewById(R.id.activity_about_version);
        textView.setText("版本信息 " + getVersionsName());

        findViewById(R.id.activity_about_l_0).setOnClickListener(v -> {
            try {
                Intent intent = new Intent(Intent.ACTION_VIEW);
                intent.setData(Uri.parse("market://details?id=" + getPackageName()));
                startActivity(intent);
            } catch (android.content.ActivityNotFoundException anfe) {
                // 市场找不到的情况处理
                Intent intent = new Intent(Intent.ACTION_VIEW);
                intent.setData(Uri.parse("https://play.google.com/store/apps/details?id=" + getPackageName()));
                startActivity(intent);
            }
        });


        findViewById(R.id.activity_about_l_1).setOnClickListener(v ->
                startActivity(new Intent(AboutActivity.this, AgreementActivity.class)
                        .putExtra("type", 1)
                ));

        findViewById(R.id.activity_about_l_2).setOnClickListener(v ->
                startActivity(new Intent(AboutActivity.this, AgreementActivity.class)
                        .putExtra("type", 2)
                ));
    }


    public String getVersionsName() {
        String versionName = null;
        try {
            Context context = this;
            versionName = context.getPackageManager().getPackageInfo(
                    context.getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException e) {
            e.printStackTrace();
        }
        return versionName;
    }
}