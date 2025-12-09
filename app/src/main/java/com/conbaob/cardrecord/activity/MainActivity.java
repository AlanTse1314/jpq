package com.conbaob.cardrecord.activity;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.provider.Settings;
import android.util.Log;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.conbaob.cardrecord.R;
import com.conbaob.cardrecord.activity.login.LoginActivity;
import com.conbaob.cardrecord.activity.setting.FlowWindouLocationSetActivity;
import com.conbaob.cardrecord.activity.user.AboutActivity;
import com.conbaob.cardrecord.activity.user.AccountActivity;
import com.conbaob.cardrecord.activity.user.FeedBackActivity;
import com.conbaob.cardrecord.activity.vip.VipActivity;
import com.conbaob.cardrecord.adapter.GameNameAdapter;
import com.conbaob.cardrecord.adapter.QsAdapter;
import com.conbaob.cardrecord.beans.GameSetting;
import com.conbaob.cardrecord.beans.app.QsData;
import com.conbaob.cardrecord.beans.app.User;
import com.conbaob.cardrecord.flow_window.FlowWindowHelper;
import com.conbaob.cardrecord.network.JsonResult;
import com.conbaob.cardrecord.network.RetrofitUtils;
import com.conbaob.cardrecord.service.ScreenCaptureService;
import com.conbaob.cardrecord.utils.DialogUtil;
import com.conbaob.cardrecord.utils.LoginUtils;
import com.conbaob.cardrecord.utils.SPUtils;
import com.conbaob.cardrecord.utils.ShareUtil;
import com.conbaob.cardrecord.utils.ToastUtils;
import com.conbaob.cardrecord.z_game_analyze.BaseAnalyzer;
import com.conbaob.cardrecord.z_game_analyze.ddz_3.ResultCorrector_DDZ_CP;

import java.util.ArrayList;
import java.util.List;

import io.reactivex.Observer;
import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.disposables.Disposable;
import io.reactivex.schedulers.Schedulers;


public class MainActivity extends AppCompatActivity implements View.OnClickListener {

    Activity context = this;
    GameSetting gameSetting;
    int page = 0;
    DialogUtil dialogUtil = new DialogUtil();
    GameNameAdapter adapter;

    List<QsData> qsDataList = new ArrayList<>();
    boolean isRuning = false;

    @SuppressLint("MissingInflatedId")
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.a_main_lay);
        initData();
        initViews();
        initClick();
        SPUtils.put(this, "isRUN", false);
        boolean isFirstShowNoticeDialog = (boolean) SPUtils.get(this, "isFirstShowNoticeDialog", true);
        if (isFirstShowNoticeDialog) {
            dialogUtil.showNoticeDialog(context);
            SPUtils.put(this, "isFirstShowNoticeDialog", false);
        }

        IntentFilter filter = new IntentFilter("ACTION_UPDATE_STATUS_3355");
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Android 13 (API 33) 及以上
            registerReceiver(updateStatuReceiver, filter, RECEIVER_EXPORTED);
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // Android 12 (API 31-32)
            registerReceiver(updateStatuReceiver, filter, Context.RECEIVER_EXPORTED);
        } else {
            // Android 11 及以下
            registerReceiver(updateStatuReceiver, filter);
        }
    }


    @Override
    protected void onResume() {
        super.onResume();
        checkStatus();
    }

    private BroadcastReceiver updateStatuReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if ("ACTION_UPDATE_STATUS_3355".equals(intent.getAction())) {
                checkStatus();
            }
        }
    };


    @Override

    protected void onDestroy() {
        super.onDestroy();
        if (updateStatuReceiver != null) {
            unregisterReceiver(updateStatuReceiver);
        }
    }

    private void checkStatus() {
        isRuning = (boolean) SPUtils.get(context, "isRUN", false);
        TextView tv = findViewById(R.id.submitBtn);
        View iv =findViewById(R.id.submitBtn_img);
        if (isRuning) {
            tv.setText("关闭记牌");
            iv.setBackgroundResource(R.mipmap.ic_x_round_white);
        } else {
            tv.setText("开始记牌");
            iv.setBackgroundResource(R.mipmap.ic_play);
        }
    }

    private void initData() {
        gameSetting = GameSetting.loadFromSP(context);
    }

    private void initViews() {
        getWindow().setStatusBarColor(getResources().getColor(R.color.white));
        initTab();
        findViewById(R.id.test_1).setOnClickListener(v -> {
            EditText e = findViewById(R.id.test_e);
            ResultCorrector_DDZ_CP.findErrorPoint_test(e.getText().toString());
        });
        findViewById(R.id.test_2).setOnClickListener(v -> {
            TextView tv = findViewById(R.id.submitBtn);
            if (tv.getText().equals("关闭记牌")) {
                Intent stopIntent = new Intent("ACTION_STOP_MEDIA_PROJECTION");
                sendBroadcast(stopIntent);
            } else {
                openService();
            }
        });
        findViewById(R.id.test_3).setOnClickListener(v -> {
            testTess();
        });
    }

    private void initTab() {
        RadioGroup rg = findViewById(R.id.main_tab);
        rg.check(rg.getChildAt(page).getId());
        initPage1();
        initPage2();
        initPage3();
        initPage();

        rg.setOnCheckedChangeListener((group, checkedId) -> {
            for (int i = 0; i < rg.getChildCount(); i++) {
                if (checkedId == rg.getChildAt(i).getId()) {
                    page = i;
                    break;
                }
            }
            initPage();
        });
    }

    private void initPage() {
        if (page <= 1) {
            findViewById(R.id.main_header).setVisibility(View.VISIBLE);
        } else {
            findViewById(R.id.main_header).setVisibility(View.GONE);
        }
        View p0 = findViewById(R.id.page_0);
        View p1 = findViewById(R.id.page_1);
        View p2 = findViewById(R.id.page_2);
        switch (page) {
            case 0:
                setPage1();
                p0.setVisibility(View.VISIBLE);
                p1.setVisibility(View.GONE);
                p2.setVisibility(View.GONE);
                break;
            case 1:
                p0.setVisibility(View.GONE);
                p1.setVisibility(View.VISIBLE);
                p2.setVisibility(View.GONE);
                break;
            case 2:
                p0.setVisibility(View.GONE);
                p1.setVisibility(View.GONE);
                p2.setVisibility(View.VISIBLE);
                setPage3();
                break;
        }
    }


    private void initPage1() {
        RadioGroup rg1 = findViewById(R.id.main_rg_1);
        RadioGroup rg2 = findViewById(R.id.main_rg_2);
        RadioGroup rg3 = findViewById(R.id.main_rg_3);
        RadioGroup rg4 = findViewById(R.id.main_rg_4);

        rg1.setOnCheckedChangeListener((group, checkedId) -> {
            for (int i = 0; i < group.getChildCount(); i++) {
                if (group.getChildAt(i).getId() == checkedId) {
                    gameSetting.setType(i);
                    gameSetting.saveToSp(context);
                    break;
                }
            }
        });

        rg2.setOnCheckedChangeListener((group, checkedId) -> {
            for (int i = 0; i < group.getChildCount(); i++) {
                if (group.getChildAt(i).getId() == checkedId) {
                    gameSetting.setKind(i);
                    gameSetting.saveToSp(context);
                    break;
                }
            }
        });

        rg3.setOnCheckedChangeListener((group, checkedId) -> {
            for (int i = 0; i < group.getChildCount(); i++) {
                if (group.getChildAt(i).getId() == checkedId) {
                    gameSetting.setPeople(i);
                    gameSetting.saveToSp(context);
                    break;
                }
            }
        });
        rg4.setOnCheckedChangeListener((group, checkedId) -> {
            for (int i = 0; i < group.getChildCount(); i++) {
                if (group.getChildAt(i).getId() == checkedId) {
                    gameSetting.setCardSet(i);
                    gameSetting.saveToSp(context);
                    break;
                }
            }
        });


        RecyclerView rec = findViewById(R.id.main_name_rec);
        LinearLayoutManager lm = new LinearLayoutManager(context);
        lm.setOrientation(RecyclerView.HORIZONTAL);
        rec.setLayoutManager(lm);
        adapter = new GameNameAdapter(gameSetting);
        adapter.setOnItemClickListener((baseQuickAdapter, view, i) -> {
            gameSetting.setGame(gameSetting.getGameList().get(i));
            gameSetting.saveToSp(context);
            adapter.refresh();
        });
        adapter.setCn(this::setNameView);
        rec.setAdapter(adapter);
    }

    private void setPage1() {
        RadioGroup rg1 = findViewById(R.id.main_rg_1);
        rg1.check(rg1.getChildAt(gameSetting.getType()).getId());
        RadioGroup rg2 = findViewById(R.id.main_rg_2);
        rg2.check(rg2.getChildAt(gameSetting.getKind()).getId());
        RadioGroup rg3 = findViewById(R.id.main_rg_3);
        rg3.check(rg3.getChildAt(gameSetting.getPeople()).getId());
        RadioGroup rg4 = findViewById(R.id.main_rg_4);
        rg4.check(rg4.getChildAt(gameSetting.getCardSet()).getId());
        setNameView();
    }


    private void initPage2() {
        RecyclerView qsRec = findViewById(R.id.main_question_rec);
        qsRec.setLayoutManager(new LinearLayoutManager(context));
        QsAdapter qsAdapter = new QsAdapter();
        qsAdapter.setItems(qsDataList);
        qsRec.setAdapter(qsAdapter);

        RetrofitUtils.getInstace()
                .getApiService()
                .getHelpText()
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(new Observer<JsonResult<QsData>>() {
                    @Override
                    public void onSubscribe(Disposable d) {
                    }

                    @Override
                    public void onNext(JsonResult<QsData> jsonResult) {
                        try {
                            List<QsData> dataList = jsonResult.getRows();
                            qsDataList.clear();
                            qsDataList.addAll(dataList);
                            qsAdapter.notifyDataSetChanged();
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


    private void initPage3() {
        CheckBox checkBox_3 = findViewById(R.id.activity_mine_setting_lay_3_c);
        CheckBox checkBox_4 = findViewById(R.id.activity_mine_setting_lay_4_c);

        checkBox_3.setChecked(gameSetting.isOpenLastCard());
        checkBox_4.setChecked(gameSetting.isOpenAutoRest());

        checkBox_3.setOnCheckedChangeListener((buttonView, isChecked) -> {
            gameSetting.setOpenLastCard(isChecked);
            gameSetting.saveToSp(context);
        });

        checkBox_4.setOnCheckedChangeListener((buttonView, isChecked) -> {
            gameSetting.setOpenAutoRest(isChecked);
            gameSetting.saveToSp(context);
        });

    }

    public void setPage3() {
        User user = LoginUtils.refreshUser(context);
        View avt_v = findViewById(R.id.user_avt);
        TextView tv1 = findViewById(R.id.user_info_t_1);
        TextView tv2 = findViewById(R.id.user_info_t_2);
        View v3 = findViewById(R.id.user_info_t_3);

        View banner = findViewById(R.id.user_banner);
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
        v3.setVisibility(View.VISIBLE);

        tv1.setText(user.getNickName());
        tv2.setText("ID:" + user.getUserId());


        if (user.isVip()) {
            banner.setBackgroundResource(R.mipmap.ic_q_header_vip);
        } else {
            banner.setBackgroundResource(R.mipmap.ic_q_header);
        }
    }


    private void setNameView() {
        if (gameSetting.getGameList().isEmpty()) {
            findViewById(R.id.main_name_edit).setVisibility(View.VISIBLE);
        } else {
            findViewById(R.id.main_name_edit).setVisibility(View.GONE);
        }
    }


    private void initClick() {
        setOnclick(new int[]{
                R.id.a_main_service,
                R.id.main_name_edit,
                R.id.main_name_edit_2,
                R.id.usr_to_login,
                R.id.user_info_t_3,
                R.id.user_banner,
                R.id.activity_mine_setting_lay_1,
                R.id.activity_mine_setting_lay_2,
                R.id.activity_mine_setting_lay_3,
                R.id.activity_mine_setting_lay_4,
                R.id.activity_mine_setting_lay_5,
                R.id.activity_mine_setting_lay_6,
                R.id.activity_mine_setting_lay_7,
        });
    }

    public void setOnclick(int[] ids) {
        for (int i = 0; i < ids.length; i++) {
            View v = findViewById(ids[i]);
            if (v != null) {
                v.setOnClickListener(this);
            }
        }
    }


    public void onClick(View v) {
        if (v.getId() == R.id.main_name_edit || v.getId() == R.id.main_name_edit_2) {
            dialogUtil.showEditDialog(context, s -> {
                gameSetting.setGame(s);
                if (!gameSetting.getGameList().contains(s)) {
                    gameSetting.getGameList().add(0, s);
                }
                gameSetting.saveToSp(context);
                if (adapter != null) adapter.refresh();
                setNameView();
            });
        } else if (v.getId() == R.id.activity_mine_setting_lay_1) {
            if (LoginUtils.getUser(context) != null) {
                startActivity(new Intent(context, VipActivity.class));
            } else {
                toLogin();
            }
        } else if (v.getId() == R.id.activity_mine_setting_lay_2) {
            startActivity(new Intent(context, FlowWindouLocationSetActivity.class));
        } else if (v.getId() == R.id.activity_mine_setting_lay_3) {
            CheckBox checkBox = findViewById(R.id.activity_mine_setting_lay_3_c);
            checkBox.setChecked(!checkBox.isChecked());
        } else if (v.getId() == R.id.activity_mine_setting_lay_4) {
            CheckBox checkBox = findViewById(R.id.activity_mine_setting_lay_4_c);
            checkBox.setChecked(!checkBox.isChecked());
        } else if (v.getId() == R.id.activity_mine_setting_lay_5) {
            ShareUtil.shareWXText(context, "https://jipaiqi.congbaoba.cn/web/download");
        } else if (v.getId() == R.id.activity_mine_setting_lay_6) {
            startActivity(new Intent(context, AboutActivity.class));
        } else if (v.getId() == R.id.activity_mine_setting_lay_7) {
            startActivity(new Intent(context, FeedBackActivity.class));
        } else if (v.getId() == R.id.usr_to_login) {
            if (LoginUtils.refreshUser(context) == null) {
                startActivity(new Intent(context, LoginActivity.class));
            } else {
                startActivity(new Intent(context, AccountActivity.class));
            }
        } else if (v.getId() == R.id.a_main_service) {
            getService();

        } else if (v.getId() == R.id.user_info_t_3) {
            if (LoginUtils.getUser(context) != null) {
                ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                ClipData clip = ClipData.newPlainText("label", LoginUtils.getUser(context).getUserId() + "");
                clipboard.setPrimaryClip(clip);
                ToastUtils.showToast("已复制");
            }
        } else if (v.getId() == R.id.user_banner) {
            if (LoginUtils.getUser(context) != null) {
                startActivity(new Intent(context, VipActivity.class));
            } else {
                toLogin();
            }
        }
    }

    private void getService() {
        dialogUtil.showServiceDialog(context, new ArrayList<>());
    }


    private void toLogin() {
        Handler handler = new Handler();
        handler.postDelayed(() -> {
            startActivity(new Intent(this, LoginActivity.class));
        }, 1000);
    }


    private void showWindow() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (!Settings.canDrawOverlays(context)) {
                // 权限未被授予
                // 引导用户去设置页面授权
                Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + "com.conbaob.cardrecord"));
                startActivityForResult(intent, 1100);
            } else {
                // 权限已被授予
                FlowWindowHelper helper = FlowWindowHelper.getInstance(this);
                helper.showFlowWindow();
            }
        }
    }

    MediaProjectionManager mProjectionManager;

    private void openService() {
        gameSetting.saveToSp(context);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (!Settings.canDrawOverlays(context)) {
                // 权限未被授予
                // 引导用户去设置页面授权
                Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + "com.conbaob.cardrecord"));
                startActivityForResult(intent, 1100);
            } else {
                // 权限已被授予
//                FlowWindowHelper helper = FlowWindowHelper.getInstance(this);
//                helper.showFlowWindow();
                mProjectionManager = (MediaProjectionManager)
                        getSystemService(Context.MEDIA_PROJECTION_SERVICE);
                Intent captureIntent = mProjectionManager.createScreenCaptureIntent();

                startActivityForResult(captureIntent, 111);


            }
        }
    }


    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 111) {
//            loadImg(resultCode, data);
            // 3. 用户授权成功，启动服务并传递授权结果
            Intent serviceIntent = new Intent(this, ScreenCaptureService.class);
            serviceIntent.putExtra("resultCode", resultCode);
            serviceIntent.putExtra("data", data);

            // 启动服务（Android 8.0+ 必须使用startForegroundService）
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(serviceIntent);
                Log.e("onActivityResult", "startForegroundService");
            } else {
                startService(serviceIntent);
                Log.e("onActivityResult", "startService");
            }
        }
    }

    BaseAnalyzer analyzer;

    private void testTess() {

        Bitmap bitmap = BitmapFactory.decodeResource(getResources(), R.drawable.test_all_6);
        String tag = "XCX_TX";
        if (analyzer == null || !analyzer.getTag().equals(tag)) {
            try {
                // 获取类名为"com.example.MyClass"的Class对象
                Class<?> myClass = Class.forName("com.conbaob.cardrecord.z_game_analyze.ddz_3." + tag + "_Analyzer");
                // 使用Class对象创建对象实例
                Object instance = myClass.newInstance();
                if (instance instanceof BaseAnalyzer) {
                    analyzer = (BaseAnalyzer) instance;
                    analyzer.setContext(context);
                    analyzer.init();
                    analyzer.setTag(tag);
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        if (analyzer != null) {
            analyzer.dealBitmap(context, bitmap);
        }
    }


}


