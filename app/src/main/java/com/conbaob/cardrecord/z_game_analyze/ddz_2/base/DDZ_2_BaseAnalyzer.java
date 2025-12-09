package com.conbaob.cardrecord.z_game_analyze.ddz_2.base;

import com.conbaob.cardrecord.z_game_analyze.BaseAnalyzer;
import com.conbaob.cardrecord.z_game_analyze.BaseBean;
import com.conbaob.cardrecord.z_game_analyze.ddz_2.databean.DDZ_2_DATA;

public abstract class DDZ_2_BaseAnalyzer extends BaseAnalyzer {

//   protected   DDZSetting ddzSetting;

    protected BaseBean data = new DDZ_2_DATA();



    @Override
    public void reSet() {
        data.reSet();
    }

    @Override
    public void init() {
        super.init();
    }
}
