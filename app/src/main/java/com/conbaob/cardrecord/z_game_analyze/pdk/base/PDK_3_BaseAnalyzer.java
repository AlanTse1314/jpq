package com.conbaob.cardrecord.z_game_analyze.pdk.base;

import com.conbaob.cardrecord.z_game_analyze.BaseAnalyzer;
import com.conbaob.cardrecord.z_game_analyze.BaseBean;
import com.conbaob.cardrecord.z_game_analyze.ddz_3.databean.DDZ_3_DATA;
import com.conbaob.cardrecord.z_game_analyze.pdk.databean.PDK_3_DATA;

public abstract class PDK_3_BaseAnalyzer extends BaseAnalyzer {

//   protected   DDZSetting ddzSetting;

    protected BaseBean data = new PDK_3_DATA();



    @Override
    public void reSet() {
        data.reSet();
    }

    @Override
    public void init() {
        super.init();
    }
}
