package com.conbaob.cardrecord.activity.vip;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Message;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.util.Log;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.conbaob.cardrecord.R;
import com.conbaob.cardrecord.activity.login.AgreementActivity;
import com.conbaob.cardrecord.activity.login.LoginActivity;
import com.conbaob.cardrecord.base.BaseActivity;
import com.conbaob.cardrecord.beans.app.PayData;
import com.conbaob.cardrecord.beans.app.User;
import com.conbaob.cardrecord.beans.app.VipPrice;
import com.conbaob.cardrecord.contants.Constant_SP;
import com.conbaob.cardrecord.dialog.PayDialog;
import com.conbaob.cardrecord.network.Api;
import com.conbaob.cardrecord.network.JsonResult;
import com.conbaob.cardrecord.network.RetrofitUtils;
import com.conbaob.cardrecord.utils.LoginUtils;
import com.conbaob.cardrecord.utils.SPUtils;
import com.google.gson.Gson;
import com.tencent.mm.opensdk.modelpay.PayReq;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import io.reactivex.Observer;
import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.disposables.Disposable;
import io.reactivex.schedulers.Schedulers;

public class VipActivity extends BaseActivity {
    VipActivity context = this;
    private Integer selectPrice = 0;
    VipAdapter adapter;

    @Override
    protected int initContentView() {
        return R.layout.a_vip;
    }

    @Override
    protected void initOptions() {

        initToolbar("会员中心");
//        getWindow().setStatusBarColor(getResources().getColor(R.color.gray_45474D));
        initView();
        getAppInit(this);

    }

    @Override
    protected void onResume() {
        super.onResume();
        boolean isNew = (boolean) SPUtils.get(this, Constant_SP.REFRESHUSER, false);
        if (isNew) {
            SPUtils.put(this, Constant_SP.REFRESHUSER, false);
            initView();
        }

    }

    private void initView() {
        User user = LoginUtils.refreshUser(this);
        if (user == null) {
            startActivity(new Intent(context, LoginActivity.class));
            finish();
            return;
        }

        TextView submitBtn = findViewById(R.id.vip_pay_btn);


//        ImageView iv = findViewById(R.id.a_vip_avt_img);
//        Glide.with(context).load(user.getAvatar()).into(iv).onLoadFailed(
//                getResources().getDrawable(R.mipmap.ic_logo_single)
//        );
//
//        findViewById(R.id.a_v_3_0_lay).setOnClickListener(v1 -> {
//            startActivity(new Intent(context, VipDetailActivity.class));
//        });
//
        findViewById(R.id.vip_pay_btn).setOnClickListener(v1 -> {

//            if (user.getVipType().equals("1")) return;
            try {
                int id = vpList.get(selectPrice).getId();
//                getPayData(id);
//                showPayDialog();

            } catch (Exception e) {
            }
        });

        RecyclerView recyclerView = findViewById(R.id.a_v_1_1_rec);
        recyclerView.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        adapter = new VipAdapter(this, vpList);
        adapter.setSelectPrice(selectPrice);
        adapter.setOnItemClickListener((adapter, view, position) -> {
            selectPrice = position;
            checkSelect();
        });
        recyclerView.setAdapter(adapter);
        checkSelect();
        initAgreement();

        setPage3();
    }


    public void setPage3() {
        User user = LoginUtils.refreshUser(context);
        View avt_v = findViewById(R.id.user_avt);
        TextView tv1 = findViewById(R.id.user_info_t_1);
        TextView tv2 = findViewById(R.id.user_info_t_2);
        View v3 = findViewById(R.id.user_info_t_3);
        if (user == null) {
            tv2.setVisibility(View.GONE);
            v3.setVisibility(View.GONE);
            tv1.setText("点击登录");
            return;
        }

        if (user.getAvatar() != null && user.getAvatar().equals("2")) {
            avt_v.setBackgroundResource(R.mipmap.avt_2);
        } else {
            avt_v.setBackgroundResource(R.mipmap.avt_1);
        }


        tv1.setText(user.getNickName());

        tv2.setVisibility(View.VISIBLE);
//        v3.setVisibility(View.VISIBLE);
        tv1.setText(user.getNickName());
        tv2.setText("ID:" + user.getUserId());


    }


    private void checkSelect() {
        adapter.setSelectPrice(selectPrice);
        adapter.notifyDataSetChanged();
        try {
            TextView t1 = findViewById(R.id.a_vip_t_1);
            TextView t2 = findViewById(R.id.a_vip_t_2);
            TextView t3 = findViewById(R.id.vip_pay_btn);

            VipPrice vipPrice = adapter.getItem(selectPrice);
            double f = vipPrice.getVipAmount() - vipPrice.getVipDiscountAmount();
            DecimalFormat decimalFormat = new DecimalFormat("###,###,##0.##");
            t2.setText("已减￥" + decimalFormat.format(f) + "！");
            t3.setText("立即购买：￥" + decimalFormat.format(vipPrice.getVipDiscountAmount()) + "");
        } catch (Exception e) {
            e.printStackTrace();
        }


    }


    private void initAgreement() {
        TextView t = findViewById(R.id.a_v_agreement);
        t.setMovementMethod(LinkMovementMethod.getInstance());
        SpannableString spannableString = new SpannableString("开通会员即表示同意《会员购买协议》");//
        ClickableSpan clickableSpan = new ClickableSpan() {
            @Override
            public void onClick(@NonNull View widget) {
                // 处理点击事件
                startActivity(new Intent(VipActivity.this, AgreementActivity.class)
                        .putExtra("type", 5)
                );
            }

            @Override
            public void updateDrawState(@NonNull TextPaint ds) {
                super.updateDrawState(ds);
                ds.setColor(getResources().getColor(R.color.black)); // 设置点击文字的颜色
                ds.setUnderlineText(false); // 设置下划线
            }
        };

        spannableString.setSpan(clickableSpan, 9, 17, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
//        spannableString.setSpan(clickableSpan2, 18, 25, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        t.setText(spannableString);
    }

    public void getAppInit(Context context) {
        HashMap<String, String> hashMap = new HashMap<>();
        RetrofitUtils.getInstace()
                .getApiService()
                .getVipData()
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(new Observer<JsonResult<VipPrice>>() {
                    @Override
                    public void onSubscribe(Disposable d) {

                    }

                    @Override
                    public void onNext(JsonResult<VipPrice> listJsonResult) {
                        try {
                            vpList.clear();
                            vpList.addAll(listJsonResult.getRows());

                            fillVipData(vpList);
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

    List<VipPrice> vpList = new ArrayList<>();

    private void fillVipData(List<VipPrice> vp) {

        try {
            adapter.notifyDataSetChanged();
            checkSelect();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }


    public void getPayData(int id) {

        HashMap<String, String> hashMap = new HashMap<>();
        hashMap.put("id", id + "");
        RetrofitUtils.getInstace()
                .getApiService()
                .postData(Api.BUY_VIP, hashMap)
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(new Observer<JsonResult>() {
                    @Override
                    public void onSubscribe(Disposable d) {

                    }

                    @Override
                    public void onNext(JsonResult jsonResult) {
                        if (jsonResult.getCode() == Api.STATUS_OK) {
                            String json = new Gson().toJson(jsonResult.getData());
//                            json = json.replaceAll("\"", "");
                            try {
                                PayData pd = new Gson().fromJson(json.toString(), PayData.class);
                                wxPay(pd);
//                                Log.e("", json.toString());

                            } catch (Exception e) {
                                e.printStackTrace();
                            }
                        } else {

//                            RetrofitUtils.showConnError(null, jsonResult.getMsg());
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

    public void getPayDataZFB(int id) {

        HashMap<String, String> hashMap = new HashMap<>();
        hashMap.put("id", id + "");
        RetrofitUtils.getInstace()
                .getApiService()
                .postData(Api.BUY_VIP_ZFB, hashMap)
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(new Observer<JsonResult>() {
                    @Override
                    public void onSubscribe(Disposable d) {

                    }

                    @Override
                    public void onNext(JsonResult jsonResult) {
                        if (jsonResult.getCode() == Api.STATUS_OK) {
                            String json = new Gson().toJson(jsonResult.getData());
//                            json = json.replaceAll("\"", "");
                            try {
//                                PayData pd = new Gson().fromJson(json.toString(), PayData.class);
//                                wxPay(pd);
//                                Log.e("", json.toString());

                                String orderInfo = json.replaceAll("\"", "");   // 订单信息
                                Log.e("orderInfo", orderInfo);
//                                String decodedUrl = Uri.decode(orderInfo);
//                                Log.e("orderInfo" ,decodedUrl);
                                orderInfo = convertUnicodeToCh(orderInfo);
                                Log.e("orderInfo", orderInfo);

                                String finalDecodedUrl = orderInfo;
                                Runnable payRunnable = () -> {
//                                    PayTask alipay = new PayTask(context);
//
//                                    Map<String,String> result = alipay.payV2(finalDecodedUrl,true);
//                                    Message msg = new Message();
//                                    msg.what = SDK_PAY_FLAG;
//                                    msg.obj = result;
//                                    mHandler.sendMessage(msg);
                                };
                                // 必须异步调用
                                Thread payThread = new Thread(payRunnable);
                                payThread.start();
                            } catch (Exception e) {
                                e.printStackTrace();
                            }
                        } else {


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

    /**
     * 将unicode字符串转为正常字符串
     *
     * @param str unicode字符串（比如"\u67e5\u8be2\u6210\u529f"）
     * @return 转换后的字符串（比如"查询成功"）
     */
    private String convertUnicodeToCh(String str) {
        Pattern pattern = Pattern.compile("(\\\\u(\\w{4}))");
        Matcher matcher = pattern.matcher(str);

        // 迭代，将str中的所有unicode转换为正常字符
        while (matcher.find()) {
            String unicodeFull = matcher.group(1); // 匹配出的每个字的unicode，比如\u67e5
            String unicodeNum = matcher.group(2); // 匹配出每个字的数字，比如\u67e5，会匹配出67e5

            // 将匹配出的数字按照16进制转换为10进制，转换为char类型，就是对应的正常字符了
            char singleChar = (char) Integer.parseInt(unicodeNum, 16);

            // 替换原始字符串中的unicode码
            str = str.replace(unicodeFull, singleChar + "");
        }
        return str;
    }


    private static final int SDK_PAY_FLAG = 1;
    private Handler mHandler = new Handler() {
        public void handleMessage(Message msg) {
//            Result result = new Result((String) msg.obj);
//            ToastUtils.showToast(msg.toString());

            Map<String, String> result = (Map<String, String>) msg.obj;
            for (Map.Entry<String, String> entry : result.entrySet()) {
                Log.e("Alipay", "Key: " + entry.getKey() + ", Value: " + entry.getValue());
            }
        }

        ;
    };

    private void wxPay(PayData payData) {
        PayReq request = new PayReq();
        request.appId = payData.getAppid();
        request.partnerId = payData.getPartnerid();
        request.prepayId = payData.getPrepayid();
        request.packageValue = payData.getPackage1();
        request.nonceStr = payData.getNoncestr();
        request.timeStamp = payData.getTimestamp();
        request.sign = payData.getSign();
//        IWXAPI msgApi = WXAPIFactory.createWXAPI(this, null);
//        // 将该app注册到微信
//        msgApi.registerApp(Constant.APP_ID);
//        App.getWxApi().sendReq(request);
    }


    PayDialog payDialog;

    private void showPayDialog() {
        if (payDialog == null) {
            payDialog = new PayDialog(context, (s) -> {
//                if (s.isEmpty()) {
//                    return;
//                }
//                updateNickName(s);

                if (s == 1) {
                    int id = vpList.get(selectPrice).getId();
                    getPayData(id);
                } else if (s == 0) {
                    int id = vpList.get(selectPrice).getId();
                    getPayDataZFB(id);
                }

            });
        }
        payDialog.show(vpList.get(selectPrice).getVipDiscountAmount());
    }


}