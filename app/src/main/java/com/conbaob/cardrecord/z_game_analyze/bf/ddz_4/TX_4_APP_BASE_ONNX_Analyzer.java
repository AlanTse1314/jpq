package com.conbaob.cardrecord.z_game_analyze.bf.ddz_4;

import android.content.Context;
import android.graphics.Bitmap;

import com.conbaob.cardrecord.beans.ddz.PeoPle_Count;
import com.conbaob.cardrecord.beans.orc.DetectionResult;
import com.conbaob.cardrecord.flow_window.FlowWindowHelper;
import com.conbaob.cardrecord.orc.BitmapCropHelper;
import com.conbaob.cardrecord.orc.TessHelper;
import com.conbaob.cardrecord.utils.ONNXInference;
import com.conbaob.cardrecord.z_game_analyze.bf.ddz_4.base.DDZ_4_BaseAnalyzer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


/**
 * 腾讯 欢乐斗地主 微信小程序
 **/

public class TX_4_APP_BASE_ONNX_Analyzer extends DDZ_4_BaseAnalyzer {

    float top_cp_Y = 0.259f;
    float top_l_X = 0.160f;

    float top_r_X = 0.78f;

    String logs = "";

    FlowWindowHelper helper;
    BitmapCropHelper bcHelper;
    TessHelper th;

    ONNXInference onnxInference;


    List<PeoPle_Count> ddz3CountList = new ArrayList<>();


    @Override
    public  void _dealBitmap(Context context, Bitmap bitmap) {

    }





    Map<Integer, String> logMap = new HashMap<>();

    protected void dealCp(int pos, List<DetectionResult> dList) {
        if (dList .isEmpty()) return;
        String logs = "";

        Collections.sort(dList, (r1, r2) -> Float.compare(r1.getLeft(), r2.getLeft()));

        String tess_cr = DetectionResult.List2Str(dList);
        data.updateSXCard(pos, tess_cr);
        logs += setLog(pos);

//        try {
        logs += " ||exp:" + data.getExpCount().get(pos);
        logs += "|" + tess_cr;



        logMap.put(pos, logs);

    }

    protected String setLog(int pos) {
        String logs = "";
        try {
            switch (pos) {
                case 0:
                    logs += "\n自:";
                    break;
                case 1:
                    logs += "\n上:";
                    break;
                case 2:
                    logs += "\n下:";
                    break;

                case 3:
                    logs += "\n对:";
                    break;
            }
            String sss = "";
            for (int i = 0; i < data.getCpMap().get(pos).size(); i++) {
                sss += data.getCpMap().get(pos).get(i).replaceAll("\n", "") + "·";
            }
            logs += sss;

        } catch (Exception e) {

        }
        return logs;
    }

    @Override
    public void init() {
        super.init();
        data.setResetBack(() -> {
            logMap.clear();
        });

        initDdz3CountList();
    }

    protected void initDdz3CountList() {


    }

}
