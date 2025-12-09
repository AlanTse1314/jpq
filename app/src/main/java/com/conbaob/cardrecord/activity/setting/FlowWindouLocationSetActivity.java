package com.conbaob.cardrecord.activity.setting;

import android.widget.ImageView;

import com.conbaob.cardrecord.R;
import com.conbaob.cardrecord.base.BaseActivity;
import com.conbaob.cardrecord.beans.GameSetting;


public class FlowWindouLocationSetActivity extends BaseActivity {
    @Override
    protected int initContentView() {
        return R.layout.a_fl_set;
    }

    GameSetting gs;

    @Override
    protected void initOptions() {
        gs = GameSetting.loadFromSP(this);
        initToolbar("浮现显示");

        findViewById(R.id.a_f_l_1).setOnClickListener(v ->
                {
                    chenge(0);
                }
        );

        findViewById(R.id.a_f_l_2).setOnClickListener(v ->
                {
                    chenge(1);
                }
        );
        changeShow();

    }


    private void chenge(int i) {
        gs.setLoc(i);
        gs.saveToSp(this);
        changeShow();
    }


    private void changeShow() {
        ImageView iv1 = findViewById(R.id.a_f_l_1_i);
        ImageView iv2 = findViewById(R.id.a_f_l_2_i);

        if (gs.getLoc() == 0) {
            iv1.setImageResource(R.mipmap.ic_radio_checked);
            iv2.setImageResource(R.mipmap.ic_ridao_uncheck);
        } else {
            iv2.setImageResource(R.mipmap.ic_radio_checked);
            iv1.setImageResource(R.mipmap.ic_ridao_uncheck);
        }

    }
}