package com.conbaob.cardrecord.z_game_analyze.bf.ddz_4.base;

import com.conbaob.cardrecord.z_game_analyze.BaseAnalyzer;
import com.conbaob.cardrecord.z_game_analyze.bf.ddz_4.databean.DDZ_4_DATA;

public abstract class DDZ_4_BaseAnalyzer extends BaseAnalyzer {

//   protected   DDZSetting ddzSetting;

    protected DDZ_4_DATA data = new DDZ_4_DATA();



    @Override
    public void reSet() {
        data.reSet();
    }

    @Override
    public void init() {
        super.init();
    }
}
