package com.conbaob.cardrecord.activity.user;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.conbaob.cardrecord.R;
import com.conbaob.cardrecord.adapter.ImageAdapter;
import com.conbaob.cardrecord.base.BaseActivity;
import com.conbaob.cardrecord.network.Api;
import com.conbaob.cardrecord.network.RetrofitUtils;
import com.conbaob.cardrecord.utils.OssUtils;
import com.conbaob.cardrecord.utils.ToastUtils;
import com.github.dhaval2404.imagepicker.ImagePicker;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.schedulers.Schedulers;


public class FeedBackActivity extends BaseActivity {
    List<String> strings = new ArrayList<>();
    int selectPos = 0;
    ImageAdapter adapter;

    @Override
    protected int initContentView() {
        return R.layout.a_feedbeck;
    }

    EditText e1, e2;

    @Override
    protected void initOptions() {
        initToolbar("意见反馈");


        e1 = findViewById(R.id.a_fb_e_1);
        e2 = findViewById(R.id.a_fb_e_2);
        TextView tv = findViewById(R.id.a_fb_e_1_count);
        RecyclerView recyclerView = findViewById(R.id.a_fb_rec);


        e1.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {

            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {

            }

            @Override
            public void afterTextChanged(Editable s) {
                tv.setText(e1.getText().length() + "/200");
            }
        });

        LinearLayoutManager lm = new LinearLayoutManager(this);
        lm.setOrientation(RecyclerView.HORIZONTAL);
        recyclerView.setLayoutManager(lm);
        adapter = new ImageAdapter();
        strings.add("");
        adapter.setItems(strings);
        recyclerView.setAdapter(adapter);

        adapter.setOnItemClickListener((baseQuickAdapter, view, i) -> {
            selectPos = i;
            ImagePicker.with(this)
                    .galleryOnly()    //User can only select image from Gallery
                    .start();
        });

        adapter.setOnDelete(() -> {
            updateCount();
        });

        updateCount();

        findViewById(R.id.a_fb_submit).setOnClickListener(v -> {
            submit();

        });

    }


    private void updateCount() {
        TextView tt = findViewById(R.id.a_fb_img_title);
        int c = strings.size();
        if (!strings.isEmpty() && strings.get(0).isEmpty()) {
            c -= 1;
        }
        tt.setText("上传图片（" + c + "/3）");
    }


    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == Activity.RESULT_OK) {
            //Image Uri will not be null for RESULT_OK
            Uri uri = data.getData();
//            strings.add(selectPos, uri.toString());
//

            if (selectPos == 0 && strings.size() < 3) {
                strings.add(1, uri.toString());
            } else {
                strings.remove(selectPos);
                strings.add(selectPos, uri.toString());
            }
            adapter.notifyDataSetChanged();
            updateCount();

        }
    }

    int senCount = 0;

    private void submit() {
        if (e1.getText().toString().isEmpty()) {
            ToastUtils.showToast("请输入问题描述 ");
            return;
        }
        if (e2.getText().toString().isEmpty()) {
            ToastUtils.showToast("请输入联系方式 ");
            return;
        }


        List<String> sendUrl = new ArrayList<>();
        senCount = 0;
        for (int i = 0; i < strings.size(); i++) {
            if (!strings.get(i).isEmpty()) {
                senCount++;
                OssUtils.sendImg(this, Uri.parse(strings.get(i)), 0, path -> {
                    sendUrl.add(path);
                    if (senCount == sendUrl.size()) {

                        submit2(sendUrl);
                    }
                });
            }
        }
        if (senCount == 0) {
            ToastUtils.showToast("上传错误截图 ");
            return;
        }
    }

    private void submit2(List<String> sendUrl) {

        //{
        //    "feedbackPhone": "04210770092",
        //    "feedbackContent": "eiusmod",
        //    "feedbackImg": "https://loremflickr.com/400/400?lock=102347989991315",
        //    "feedbackStatus": "0"
        //}

        String imgs = "";
        for (int i = 0; i < sendUrl.size(); i++) {
            if (i > 0) {
                imgs += ",";
            }
            imgs += sendUrl.get(i);
        }

        HashMap<String, String> hashMap = new HashMap<>();
        hashMap.put("feedbackContent", e1.getText().toString());
        hashMap.put("feedbackPhone", e2.getText().toString());
        hashMap.put("feedbackImg", imgs);
        addDisposable(RetrofitUtils.getInstace()
                .getApiService()
                .postData(Api.FEEDBACK, hashMap)
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(jsonResult -> {
                    if (jsonResult.getCode() == Api.STATUS_OK) {
                        ToastUtils.showToast("提交成功");
                        finish();

                    } else {
                        RetrofitUtils.showConnError(null, jsonResult.getMsg());
                    }
                }, throwable -> {
                    RetrofitUtils.showConnError((Exception) throwable, null);
                    Log.e("LoginPhone", throwable.toString());
                }));
    }

}