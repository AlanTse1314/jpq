package com.conbaob.cardrecord.base;

import android.os.Bundle;
import android.os.Handler;
import android.view.Menu;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.conbaob.cardrecord.R;

import io.reactivex.disposables.CompositeDisposable;
import io.reactivex.disposables.Disposable;


public abstract class BaseActivity extends AppCompatActivity {
    public CompositeDisposable mCompositeDisposable;

    boolean clickBreak = false;
    Handler handler = new Handler();


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(initContentView());

        //执行子类的操作
        initOptions();

        //初始化Toolbar
    }


    @Override
    protected void onResume() {
        super.onResume();

    }


    /**
     * 添加订阅
     */
    public void addDisposable(Disposable mDisposable) {
        if (mCompositeDisposable == null) {
            mCompositeDisposable = new CompositeDisposable();
        }
        mCompositeDisposable.add(mDisposable);
    }

    /**
     * 取消所有订阅
     */
    public void clearDisposable() {
        if (mCompositeDisposable != null) {
            mCompositeDisposable.clear();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        clearDisposable();

    }


    protected void finshActiviy() {
        finish();
    }

    /**
     * 具体的布局
     */
    protected abstract int initContentView();

    /**
     * 具体的业务逻辑，由子类实现
     */
    protected abstract void initOptions();

    protected Toolbar mBaseToolbar;

    /**
     * 对toolbar进行设置
     */
    public void initToolbar(String title) {
        mBaseToolbar = findViewById(R.id.base_toolbar);
        TextView mBaseToolbarTitle = findViewById(R.id.base_toolbar_title);
        mBaseToolbar.setTitle("");
        mBaseToolbarTitle.setText(title);
//        setSupportActionBar(mBaseToolbar);
        //设置返回键可用
        mBaseToolbar.setNavigationOnClickListener(v -> finish());
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        updateOptionsMenu(menu);
        return false;
    }


    /**
     * 子类可以根据需要动态的更改菜单
     * 先获取  getMenuInflater().inflate(R.menu.menu_main, menu);
     * 再设置  menu.findItem(R.id.action_add).setVisible(true);
     *
     * @param menu
     */
    protected void updateOptionsMenu(Menu menu) {

    }


//    VIPDialog vipDialog;
//
//    public void showVipDialog() {
//        if (vipDialog == null) {
//            vipDialog = new VIPDialog(this, () -> {
//                startActivity(new Intent(this, VipActivity.class));
//            });
//        }
//        vipDialog.show();
//    }
//
//    public boolean showVipDialogWithCheck() {
//        User user = CommonUtils.getUser(this);
//        if (user != null && (!user.getVipType().equals("1") && !user.getVipType().equals("3"))) {
//            showVipDialog();
//            return false;
//        } else {
//            return true;
//        }
//
//    }


}
