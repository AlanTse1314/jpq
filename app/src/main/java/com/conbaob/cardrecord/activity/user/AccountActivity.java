package com.conbaob.cardrecord.activity.user;

import android.content.Intent;
import android.view.View;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.conbaob.cardrecord.R;
import com.conbaob.cardrecord.activity.login.AfterLogin;
import com.conbaob.cardrecord.activity.login.WelcomeActivity;
import com.conbaob.cardrecord.base.BaseActivity;
import com.conbaob.cardrecord.beans.app.User;
import com.conbaob.cardrecord.contants.Constant_SP;
import com.conbaob.cardrecord.dialog.NoticeTowBtnDialog;
import com.conbaob.cardrecord.dialog.UnRegisterDialog;
import com.conbaob.cardrecord.network.Api;
import com.conbaob.cardrecord.network.JsonResult;
import com.conbaob.cardrecord.network.RetrofitUtils;
import com.conbaob.cardrecord.utils.CommonUtils;
import com.conbaob.cardrecord.utils.LoginUtils;
import com.conbaob.cardrecord.utils.SPUtils;
import com.github.dhaval2404.imagepicker.ImagePicker;
import com.google.gson.Gson;

import java.util.HashMap;

import io.reactivex.Observer;
import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.disposables.Disposable;
import io.reactivex.schedulers.Schedulers;


public class AccountActivity extends BaseActivity {
    AccountActivity context = this;

    TextView nickNameText;

    @Override
    protected int initContentView() {
        return R.layout.a_account;
    }

    User user;

    @Override
    protected void initOptions() {
        initToolbar("个人中心");
//        ImageView iv = findViewById(R.id.activity_account_img);
        user = LoginUtils.refreshUser(this);
//        if (user.getAvatar() != null) {
//            Glide.with(iv.getContext())
//                    .load(user.getAvatar())
//                    .error(R.mipmap.ic_logo_single)
//                    .into(iv);
//        }

        nickNameText = findViewById(R.id.activity_account_nick_name);
        if (user.getNickName() != null)
            nickNameText.setText(user.getNickName());


        findViewById(R.id.btn_log_out).setOnClickListener(v -> {
            showDeleteDialog();
        });

        findViewById(R.id.btn_unregister).setOnClickListener(v -> {
            unRegisterDialog();
        });


//        findViewById(R.id.activity_account_l_1).setOnClickListener(v -> {
////            showSelectImgDialog();
//        });

//        findViewById(R.id.activity_about_l_2).setOnClickListener(v -> {
//            showEditNickName();
//        });

        findViewById(R.id.activity_about_l_4).setOnClickListener(v -> {

        });

        TextView textView = findViewById(R.id.activity_account_id);
        textView.setText(user.getUserId());

        findViewById(R.id.activity_account_img_1).setOnClickListener(v -> changeAvt(1));
        findViewById(R.id.activity_account_img_2).setOnClickListener(v -> changeAvt(2));

        updateAvt();
    }

    ActivityResultLauncher<String> permissionLauncher = registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
        if (isGranted) {
            // 权限被授予
            ImagePicker.with(context)
                    .cameraOnly()    //User can only select image from Gallery
                    .crop(1, 1)
                    .start(1157);
        } else {
            // 权限被拒绝，引导用户到设置页面或提供其他选项
//                                findViewById(R.id.main_permission_lay).setVisibility(View.VISIBLE);
//                                SPUtils.put(context, "get_cam_per", true);
        }
    });


    NoticeTowBtnDialog deleteDialog;

    private void showDeleteDialog() {
        if (deleteDialog == null) {
            deleteDialog = new NoticeTowBtnDialog(context, "您确认要退出当前登录账户吗？", () -> {
                SPUtils.remove(context, Constant_SP.USERINFO, SPUtils.FILE_NAME);
                SPUtils.remove(context, Constant_SP.AUTHORIZATION, SPUtils.FILE_NAME);
//                SPUtils.clearAll(context);

                finish();

            });
            deleteDialog.setText("取消", "确认");
        }
        deleteDialog.show();
    }


    UnRegisterDialog unRegisterDialog;

    private void unRegisterDialog() {
        if (unRegisterDialog == null) {
            unRegisterDialog = new UnRegisterDialog(context, "注销后，您的个人信息会员状态\n" +
                    "都将清空。是否确认注销", () -> {
//                SPUtils.remove(context, Constant.SP.USERINFO, SPUtils.FILE_NAME);
//                SPUtils.remove(context, Constant.SP.AUTHORIZATION, SPUtils.FILE_NAME);
//                SPUtils.clearAll(context);
                logoff();
//                startActivity(new Intent(AccountActivity.this, LoginActivity.class)
//                        .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK)
//                );
            });
        }
        unRegisterDialog.show();

    }


    public void updateAvatar(String avatar) {

        HashMap<String, String> hashMap = new HashMap<>();

        hashMap.put("avatar", avatar);
        RetrofitUtils.getInstace()
                .getApiService()
                .postData(Api.UPDATE_NICKNAME, hashMap)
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
                            try {
                                AfterLogin.getUser(AccountActivity.this, false);
                            } catch (Exception e) {
                                e.printStackTrace();
                            }
                        } else {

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

    public void logoff() {
        HashMap<String, String> hashMap = new HashMap<>();
        RetrofitUtils.getInstace()
                .getApiService()
                .logoff()
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(new Observer<JsonResult<Object>>() {
                    @Override
                    public void onSubscribe(Disposable d) {
                    }

                    @Override
                    public void onNext(JsonResult<Object> jsonResult) {
                        try {
                            if (jsonResult.getCode() == 200) {
                                SPUtils.remove(context, Constant_SP.USERINFO, SPUtils.FILE_NAME);
                                SPUtils.remove(context, Constant_SP.AUTHORIZATION, SPUtils.FILE_NAME);
                                SPUtils.clearAll(context);
                                startActivity(new Intent(AccountActivity.this, WelcomeActivity.class)
                                        .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK)
                                );
                            }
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

    private void changeAvt(int i) {
        user.setAvatar(i + "");
        updateAvatar(i + "");
        updateAvt();
    }

    private void updateAvt() {
        View h1 = findViewById(R.id.a_account_img_1_hook);
        View h2 = findViewById(R.id.a_account_img_2_hook);

        if (user.getAvatar() != null && user.getAvatar().equals("2")) {
            h1.setVisibility(View.GONE);
            h2.setVisibility(View.VISIBLE);
        } else {
            h1.setVisibility(View.VISIBLE);
            h2.setVisibility(View.GONE);
        }
    }

}