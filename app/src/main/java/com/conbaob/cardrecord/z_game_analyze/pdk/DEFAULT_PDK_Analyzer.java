package com.conbaob.cardrecord.z_game_analyze.pdk;

import android.content.Context;
import android.graphics.Bitmap;

import com.conbaob.cardrecord.beans.orc.DetectionResult;
import com.conbaob.cardrecord.flow_window.FlowWindowHelper;
import com.conbaob.cardrecord.orc.BitmapCropHelper;
import com.conbaob.cardrecord.orc.TessHelper;
import com.conbaob.cardrecord.utils.ONNXInference;
import com.conbaob.cardrecord.z_game_analyze.ddz_3.base.DDZ_3_BaseAnalyzer;
import com.conbaob.cardrecord.z_game_analyze.pdk.databean.PDK_DEFAULT_DATA;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


/**
 * 腾讯 欢乐斗地主 微信小程序
 **/

public class DEFAULT_PDK_Analyzer extends DDZ_3_BaseAnalyzer {

    String logs = "";
    FlowWindowHelper helper;
    BitmapCropHelper bcHelper;
    TessHelper th;

    ONNXInference onnxInference;


//    List<PeoPle_Count> ddz3CountList = new ArrayList<>();


    @Override
    public void _dealBitmap(Context context, Bitmap bitmap) {
        this.context = context;

        if (th == null)
            th = TessHelper.getInstance(context);
        if (helper == null)
            helper = FlowWindowHelper.getInstance(context);
        if (bcHelper == null)
            bcHelper = BitmapCropHelper.getInstance(context);

        final String[] s = {""};// ptHelper.predictAndParseToJSON(bitmap);


//        YOLOv8Detector detector = new YOLOv8Detector(context, "yolov8_stable_trace.pt");
        if (onnxInference == null)
            onnxInference = new ONNXInference(context);

        List<DetectionResult> results = onnxInference.runInference(bitmap);


        List<DetectionResult> topLeftList = new ArrayList<>();
        List<DetectionResult> topRightList = new ArrayList<>();
        List<DetectionResult> bottomList = new ArrayList<>();

        for (DetectionResult d : results) {
            if (d.bbox.top > 0.60) {
                if (d.bbox.right < 0.9) {
                    bottomList.add(d);
                }
            } else if (d.bbox.left > 0.5 && d.bbox.left < 0.85 && d.bbox.top > 0.16 && d.bbox.top < 0.4) {
                float width = d.bbox.right - d.bbox.left;
                if (width > 0.012 && width < 0.04) {//width > 0.021 &&
                    topRightList.add(d);
                }
            } else if (d.bbox.left > 0.14 && d.bbox.left < 0.5 && d.bbox.top > 0.16 && d.bbox.top < 0.4) {
                float width = d.bbox.right - d.bbox.left;
                if (width > 0.012 && width < 0.04) {
                    topLeftList.add(d);
                }
            }
        }


        if (!bottomList.isEmpty()) {
            Collections.sort(bottomList, (r1, r2) -> Float.compare(r1.getLeft(), r2.getLeft()));



            handler.post(() -> {
                logs = "";
                String s_mine = DetectionResult.List2Str(bottomList);
                String cs = s_mine;
                logs += cs;
                data.updateMineCard(cs);
                dealCp(1,topLeftList);
                dealCp(2,topRightList);
                logMap.put(0, setLog(0));

                for (int i : logMap.keySet()) {
                    logs += logMap.get(i);
                }

                try {

                } catch (Exception e) {
                }

                helper.changeData(logs);


                helper.changeData(data);
                bitmap.recycle();


            });
        }
    }





    Map<Integer, String> logMap = new HashMap<>();

    private void dealCp(int pos, List<DetectionResult> dList) {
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

    private String setLog(int pos) {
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
            this.data =new PDK_DEFAULT_DATA();
        });

        this.data =new PDK_DEFAULT_DATA();
    }

}
