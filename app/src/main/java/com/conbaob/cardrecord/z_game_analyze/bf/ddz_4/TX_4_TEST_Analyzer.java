package com.conbaob.cardrecord.z_game_analyze.bf.ddz_4;

import android.content.Context;
import android.graphics.Bitmap;

import com.conbaob.cardrecord.beans.GameSetting;
import com.conbaob.cardrecord.beans.ddz.PeoPle_Count;
import com.conbaob.cardrecord.flow_window.FlowWindowHelper;
import com.conbaob.cardrecord.orc.BitmapCropHelper;
import com.conbaob.cardrecord.orc.TessHelper;
import com.conbaob.cardrecord.z_game_analyze.bf.ddz_4.base.DDZ_4_BaseAnalyzer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


/**
 * 腾讯 欢乐斗地主 微信小程序
 **/

public class TX_4_TEST_Analyzer extends DDZ_4_BaseAnalyzer {
    String logs = "";
    FlowWindowHelper helper;
    BitmapCropHelper bcHelper;
    TessHelper th;

    List<PeoPle_Count> ddz3CountList = new ArrayList<>();

    @Override
    public void _dealBitmap(Context context, Bitmap bitmap) {
        this.context = context;

        if (th == null)
            th = TessHelper.getInstance(context);
        if (helper == null)
            helper = FlowWindowHelper.getInstance(context);
        if (bcHelper == null)
            bcHelper = BitmapCropHelper.getInstance(context);


        for (int i = 0; i < ddz3CountList.size(); i++) {
            ddz3CountList.get(i).cropBitmap(bcHelper, bitmap);
        }

        handler.post(() -> {
            logs = "";
            for (int i = 0; i < ddz3CountList.size(); i++) {
                try {
                    PeoPle_Count dc = ddz3CountList.get(i);
                    String s_c_s = th.TessBitmap_Number(dc.getB_s());
                    String s_c_x = th.TessBitmap_Number(dc.getB_x());
                    String s_c_b = th.TessBitmap_Number(dc.getB_d());
                    if (data.setCount(s_c_s, s_c_x, s_c_b)) {
                        dc.setRecTimes(dc.getRecTimes() + 1);
                    }
                    logs += " | " + s_c_s + "  " + s_c_x + "  " + s_c_b + " | ";
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }


            for (int i = 0; i < ddz3CountList.size(); i++) {
                PeoPle_Count dc = ddz3CountList.get(i);
                logs += ddz3CountList.get(i).getDdzSetting().getKeyWord() + "  " + dc.getRecTimes();
                if (dc.getRecTimes() > 3) {
                    GameSetting gameSetting = GameSetting.loadFromSP(context);
                    gameSetting.setAppType(i);
                    gameSetting.saveToSpWithAppType(context);
                    logs += "切换至 : " + ddz3CountList.get(i).getDdzSetting().getKeyWord();
                }
            }
            helper.initTableRow();
            try {
                helper.changeData(logs);
//                helper.changeData(ddz3CountList.get(0).getB_d());
            } catch (Exception e) {
                e.printStackTrace();
            }


        });

    }


    Map<Integer, String> logMap = new HashMap<>();


    @Override
    public void init() {
        super.init();
        data.setResetBack(() -> {
            logMap.clear();
        });
        ddz3CountList.add(new PeoPle_Count("hlddz_4_xcx"));
        ddz3CountList.add(new PeoPle_Count("hlddz_4_app"));

    }
}
