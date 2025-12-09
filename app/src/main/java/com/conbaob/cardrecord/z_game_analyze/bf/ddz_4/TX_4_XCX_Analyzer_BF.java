package com.conbaob.cardrecord.z_game_analyze.bf.ddz_4;

import android.content.Context;
import android.graphics.Bitmap;

import com.conbaob.cardrecord.beans.ddz.PeoPle_Count;
import com.conbaob.cardrecord.beans.orc.Baseline;
import com.conbaob.cardrecord.beans.orc.CropArea;
import com.conbaob.cardrecord.beans.orc.DetectionResult;
import com.conbaob.cardrecord.flow_window.FlowWindowHelper;
import com.conbaob.cardrecord.orc.BaselineDetector;
import com.conbaob.cardrecord.orc.BitmapCropHelper;
import com.conbaob.cardrecord.orc.TessHelper;
import com.conbaob.cardrecord.orc.YOLOv8Detector;

import java.util.ArrayList;
import java.util.List;


/**
 * 腾讯 欢乐斗地主 微信小程序
 **/

public class TX_4_XCX_Analyzer_BF extends TX_4_Base_Analyzer {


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
        YOLOv8Detector detector = new YOLOv8Detector(context, "yolov8_stable_trace.pt");
        List<DetectionResult> results = detector.detect(bitmap);


        List<DetectionResult> leftList = new ArrayList<>();
        List<DetectionResult> rightList = new ArrayList<>();
        List<DetectionResult> bottomList = new ArrayList<>();
        List<DetectionResult> topList = new ArrayList<>();
        for (DetectionResult d : results) {
            if (d.bbox.top > 0.5) {
                if (d.bbox.right < 0.9) {
                    bottomList.add(d);
                }
            } else if (d.bbox.left > 0.5 && d.bbox.left < 0.85 && d.bbox.top > 0.311 && d.bbox.top < 0.4) {
                float width = d.bbox.right - d.bbox.left;
                if (width > 0.012 && width < 0.035) {//width > 0.021 &&
//                    if (d.confidence > 0.947) {
                    rightList.add(d);
//                    }
                }
            } else if (d.bbox.left > 0.14 && d.bbox.left < 0.5 && d.bbox.top > 0.311 && d.bbox.top < 0.4) {
                float width = d.bbox.right - d.bbox.left;
//                if (width > 0.021 && width < 0.025) {
                if (width > 0.012 && width < 0.035) {
                    leftList.add(d);
                }
            } else if (d.bbox.left > 0.242 && d.bbox.left < 0.75 && d.bbox.top < 0.311 && d.bbox.top > 0.158) {
                float width = d.bbox.right - d.bbox.left;
//                if (width > 0.021 && width < 0.025) {
                if (width > 0.012 && width < 0.035) {
                    topList.add(d);
                }
            }
        }

//        bottomList = BaselineDetector.removeTooCloseAll(bottomList);
        Baseline line = BaselineDetector.detectPrimaryBaseline(bottomList);
        if (line != null) {
            CropArea mineCA = getCardArea(line, 1f);
            CropArea mineCA_BF = getCardAreaBF(line, 1f);

            Bitmap b_c1 = bcHelper.cropBitmapByPercent(bitmap, mineCA);


            for (int i = 0; i < ddz3CountList.size(); i++) {
                ddz3CountList.get(i).cropBitmap(bcHelper, bitmap);
            }


            ///TODO : 处理出牌的数据
            CPData cpData_L = dealCpInTread(1, leftList, bitmap);
            CPData cpData_R = dealCpInTread(2, rightList, bitmap);
            CPData cpData_T = dealCpInTread(3, topList, bitmap);

            handler.post(() -> {

                logs = "";
                for (int i = 0; i < ddz3CountList.size(); i++) {
                    try {
                        PeoPle_Count dc = ddz3CountList.get(i);
                        String s_c_s = th.TessBitmap_Number(dc.getB_s());
                        String s_c_x = th.TessBitmap_Number(dc.getB_x());
                        String s_c_d = th.TessBitmap_Number(dc.getB_d());
                        data.setCount(s_c_s, s_c_x, s_c_d);
                        logs += " | " + s_c_s + "  " + s_c_x + "  " + s_c_d + " | ";
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }


                String s_mine = th.TessBitmap(b_c1);

                if (data.getMineMap().isEmpty() && s_mine.length() < line.detections.size() - 10) { //！
                    Bitmap b_c1_B = bcHelper.cropBitmapByPercent(bitmap, mineCA_BF);
                    s_mine = th.TessBitmap(b_c1_B);
                }
                String cs = "";
//                String cs = line == null ? "" : ResultCorrector_DD3.correctResults(line.detections, s_mine);
                logs += cs;
//                logs = ("tess：" + s_mine + "  cr:" + cs).replaceAll("\n", "/");
                data.updateMineCard(cs);
                dealCp(cpData_L);
                dealCp(cpData_R);
                dealCp(cpData_T);
                logMap.put(0, setLog(0));
                for (int i : logMap.keySet()) {
                    logs += logMap.get(i);
                }
                if (cpData_T != null) {
                    helper.changeData(cpData_T.b_lc);
                }
                helper.changeData(logs);

                helper.changeData(data);
                bitmap.recycle();
            });
        }
    }

    @Override
    public void initDdz3CountList() {
        ddz3CountList.add(new PeoPle_Count("hlddz_4_xcx"));
    }
}
