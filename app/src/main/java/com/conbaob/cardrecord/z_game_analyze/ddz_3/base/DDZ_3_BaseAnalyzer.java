package com.conbaob.cardrecord.z_game_analyze.ddz_3.base;

import com.conbaob.cardrecord.beans.GameSetting;
import com.conbaob.cardrecord.z_game_analyze.BaseAnalyzer;
import com.conbaob.cardrecord.z_game_analyze.BaseBean;
import com.conbaob.cardrecord.z_game_analyze.ddz_3.databean.DDZ_3_DATA;

public abstract class DDZ_3_BaseAnalyzer extends BaseAnalyzer {

//   protected   DDZSetting ddzSetting;

    protected BaseBean data = new DDZ_3_DATA();


    @Override
    public void reSet() {
        data.reSet();
        gameSetting = GameSetting.loadFromSP(context);
    }

    @Override
    public void init() {
        super.init();
    }
}
