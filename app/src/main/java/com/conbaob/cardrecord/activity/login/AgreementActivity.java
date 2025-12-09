package com.conbaob.cardrecord.activity.login;

import android.webkit.WebSettings;
import android.webkit.WebView;

import com.conbaob.cardrecord.R;
import com.conbaob.cardrecord.base.BaseActivity;
import com.conbaob.cardrecord.network.JsonResult;
import com.conbaob.cardrecord.network.RetrofitUtils;
import com.google.gson.Gson;

import java.util.HashMap;

import io.reactivex.Observer;
import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.disposables.Disposable;
import io.reactivex.schedulers.Schedulers;


public class AgreementActivity extends BaseActivity {
    @Override
    protected int initContentView() {
        return R.layout.a_agreement;
    }

    @Override
    protected void initOptions() {

        int type = getIntent().getIntExtra("type", 0);
        String path = getIntent().getStringExtra("path");

        if (path != null && !path.isEmpty()) {
            WebView w = findViewById(R.id.activity_agreement_web);
            w.getSettings().setCacheMode(WebSettings.LOAD_NO_CACHE);
            w.loadUrl(path);
            return;
        }


        String title = "";
        String key = "";
        switch (type) {
            case 0:
                finshActiviy();
                break;
            case 1:
                title = "用户协议";
                key = "UserAgreement";
                break;
            case 2:
                title = "隐私政策";
                key = "PrivacyPolicy";
//                initToolbar("隐私政策");
//                WebView w = findViewById(R.id.activity_agreement_web);
//                w.getSettings().setCacheMode(WebSettings.LOAD_NO_CACHE);
//                w.loadUrl("https://guaizhu.congbaoba.cn/Privacy.htm");
                break;

            case 3:
//                title = "-使用教程";
                key = "Tutorial";

                break;

            case 4:
//                title = "-加群二维码";
                key = "addGroupQR";

                break;
            case 5:
                title = "会员购买协议";
                key = "MemberPurchase";
                break;
            case 6:
                title = "自动续费协议";
                key = "AutomaticRenewal";
                break;
        }
        initToolbar(title);

//        TextView textView = findViewById(R.id.text_content);
//        textView.setText(content);
//        if (type != 2)
        getData(key);
    }


    public void getData(String key) {
        HashMap<String, String> hashMap = new HashMap<>();
        RetrofitUtils.getInstace()
                .getApiService()
                .gettext(key)
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(new Observer<JsonResult<String>>() {
                    @Override
                    public void onSubscribe(Disposable d) {
                    }

                    @Override
                    public void onNext(JsonResult<String> jsonResult) {
                        try {
                            Gson gson = new Gson();
//                            JSONObject jsonObject = new JSONObject(gson.toJson(jsonResult.getData()));
//                            String co = jsonObject.optString("content");
//                            String na = jsonObject.optString("name");
//                            initToolbar(na);
                            WebView w = findViewById(R.id.activity_agreement_web);
                            w.loadData(jsonResult.getData(), "text/html", "UTF-8");
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }

                    @Override
                    public void onError(Throwable e) {
                        e.printStackTrace();
                    }

                    @Override
                    public void onComplete() {
                    }
                });
    }


}
