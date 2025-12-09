package com.conbaob.cardrecord.z_game_analyze.bf.ddz_3.base;

import com.conbaob.cardrecord.z_game_analyze.BaseAnalyzer;
import com.conbaob.cardrecord.z_game_analyze.bf.ddz_3.databean.DDZ_3_DATA;

public abstract class DDZ_3_BaseAnalyzer extends BaseAnalyzer {

//   protected   DDZSetting ddzSetting;

    protected DDZ_3_DATA data = new DDZ_3_DATA();



    @Override
    public void reSet() {
        data.reSet();
    }

    @Override
    public void init() {
        super.init();
    }
}
