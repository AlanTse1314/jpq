package com.conbaob.cardrecord.z_game_analyze.bf.ddz_3;

import android.content.Context;
import android.graphics.Bitmap;
import android.util.Log;

import com.conbaob.cardrecord.beans.ddz.PeoPle_Count;
import com.conbaob.cardrecord.beans.orc.Baseline;
import com.conbaob.cardrecord.beans.orc.CropArea;
import com.conbaob.cardrecord.beans.orc.DetectionResult;
import com.conbaob.cardrecord.flow_window.FlowWindowHelper;
import com.conbaob.cardrecord.orc.BaselineDetector;
import com.conbaob.cardrecord.orc.BitmapCropHelper;
import com.conbaob.cardrecord.orc.ResultCorrector_DD;
import com.conbaob.cardrecord.orc.TessHelper;
import com.conbaob.cardrecord.orc.YOLOv8Detector;
import com.conbaob.cardrecord.z_game_analyze.bf.ddz_3.base.DDZ_3_BaseAnalyzer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


/**
 * 腾讯 欢乐斗地主 微信小程序
 **/

public class XCX_TX_Analyzer extends DDZ_3_BaseAnalyzer {

    float top_cp_Y = 0.259f;
    float top_l_X = 0.160f;

    float top_r_X = 0.78f;

    String logs = "";

    FlowWindowHelper helper;
    BitmapCropHelper bcHelper;
    TessHelper th;


    List<PeoPle_Count> ddz3CountList = new ArrayList<>();


    @Override
    public void _dealBitmap(Context context, Bitmap bitmap) {
        this.context = context;
//        ddzSetting = DDZSetting.AreaSetting("hlddz_app");
//        ddzSetting = DDZSetting.AreaSetting("hlddz_xcx");
        if (th == null)
            th = TessHelper.getInstance(context);
        if (helper == null)
            helper = FlowWindowHelper.getInstance(context);
        if (bcHelper == null)
            bcHelper = BitmapCropHelper.getInstance(context);

        final String[] s = {""};// ptHelper.predictAndParseToJSON(bitmap);


        YOLOv8Detector detector = new YOLOv8Detector(context, "yolov8_stable_trace.pt");
        List<DetectionResult> results = detector.detect(bitmap);
//        results = BaselineDetector.removeTooCloseAll(results);
        List<DetectionResult> topLeftList = new ArrayList<>();
        List<DetectionResult> topRightList = new ArrayList<>();
        List<DetectionResult> bottomList = new ArrayList<>();

        for (DetectionResult d : results) {
            if (d.bbox.top > 0.5) {
                if (d.bbox.right < 0.9) {
                    bottomList.add(d);
                }
            } else if (d.bbox.left > 0.5 && d.bbox.left < 0.85 && d.bbox.top > 0.16 && d.bbox.top < 0.4) {
                float width = d.bbox.right - d.bbox.left;
                if (width > 0.012 && width < 0.035) {//width > 0.021 &&
//                    if (d.confidence > 0.947) {
                    topRightList.add(d);
//                    }
                }
            } else if (d.bbox.left > 0.14 && d.bbox.left < 0.5 && d.bbox.top > 0.16 && d.bbox.top < 0.4) {
                float width = d.bbox.right - d.bbox.left;
//                if (width > 0.021 && width < 0.025) {
                if (width > 0.012 && width < 0.035) {
                    topLeftList.add(d);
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
            CPData cpData_L = dealCpInTread(1, topLeftList, bitmap);
            CPData cpData_R = dealCpInTread(2, topRightList, bitmap);


            handler.post(() -> {

                int rightI= -1;
                logs = "";
                for (int i = 0; i < ddz3CountList.size(); i++) {
                    try {
                        PeoPle_Count dc = ddz3CountList.get(i);
                        String s_c_s = th.TessBitmap_Number(dc.getB_s());
                        String s_c_x = th.TessBitmap_Number(dc.getB_x());
                        if (data.setCount(s_c_s, s_c_x)){
                            dc.setRecTimes(dc.getRecTimes()+1);
                        };
                        logs += " | " + s_c_s + "  " + s_c_x + " | ";
                        if (dc.getRecTimes()>3){
                            rightI =i;
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }

//                if (rightI!=-1&&ddz3CountList.)



                String s_mine = th.TessBitmap(b_c1);

                if (data.getMineMap().isEmpty() && s_mine.length() < line.detections.size() - 10) { //！
                    Bitmap b_c1_B = bcHelper.cropBitmapByPercent(bitmap, mineCA_BF);
                    s_mine = th.TessBitmap(b_c1_B);
                }

                String cs = line == null ? "" : ResultCorrector_DD.correctResults(line.detections, s_mine);
                logs += cs;
//                logs = ("tess：" + s_mine + "  cr:" + cs).replaceAll("\n", "/");
                data.updateMineCard(cs);
                dealCp(cpData_L);
                dealCp(cpData_R);
                logMap.put(0, setLog(0));

                for (int i : logMap.keySet()) {
                    logs += logMap.get(i);
                }
//                if (cpData_L != null) {
//                    helper.changeData(cpData_L.b_lc);
//                }

//                helper.changeData(finalB_cs);
                try {
//                    helper.changeData(ddz3CountList.get(0).getB_x());
                }catch (Exception e){}

                helper.changeData(logs);

//                dealCp(2, topRightList, bitmap);
                helper.changeData(data);
                bitmap.recycle();


            });
        }
    }


    private CropArea getCardArea(Baseline line, float size) {
        if (line == null) return null;
        Collections.sort(line.detections, (r1, r2) -> Float.compare(r1.getLeft(), r2.getLeft()));
        return new CropArea(line.detections.get(0).bbox.left, line.y - 0.011f,
                line.detections.get(line.detections.size() - 1).bbox.right - line.detections.get(0).bbox.left,
                0.094f * size
        );
    }

    private CropArea getCardAreaBF(Baseline line, float size) {
        if (line == null) return null;
        Collections.sort(line.detections, (r1, r2) -> Float.compare(r1.getLeft(), r2.getLeft()));
        return new CropArea(line.detections.get(0).bbox.left + 0.01f, line.y - 0.015f,
                line.detections.get(line.detections.size() - 1).bbox.right - line.detections.get(0).bbox.left,
                0.11f * size
        );
    }

    private CropArea getCardAreaNSub(Baseline line, float size) {
        if (line == null) return null;
        if (line.detections.isEmpty()) return null;

        float defHeight = 0.1f;
        float defPaddingLeft = 0f;

        if (line.detections.get(0).className.equals("10")) {
//            line.detections.get(0).bbox.left =line.detections.get(0).bbox.left+0.005f;
            defPaddingLeft = 0.003f;
        }

        return new CropArea(line.detections.get(0).bbox.left + defPaddingLeft, line.y - 0.005f,
                line.detections.get(line.detections.size() - 1).bbox.right - line.detections.get(0).bbox.left,
                defHeight * size
        );
    }

    private CPData dealCpInTread(int pos, List<DetectionResult> dList, Bitmap bitmap) {
        if (dList.isEmpty()) {
            return null;
        }

        Collections.sort(dList, (r1, r2) -> Float.compare(r1.getLeft(), r2.getLeft()));
        float ll = 0;
        float lastRight = 0;
        for (int i = 0; i < dList.size(); i++) {
            float dl = dList.get(i).getLeft() - ll;
            float dr = dList.get(i).getLeft() - lastRight;
            String s = String.format("左左差：: %.5f  左右差: %.5f ", dl, dr);
            Log.d("dealCpInTread", s + dList.get(i).toString());
            ll = dList.get(i).getLeft();
            lastRight = dList.get(i).getRight();
        }
//        dList = BaselineDetector.removeTooCloseAllCP(dList);

        //按左侧重排
        Collections.sort(dList, (r1, r2) -> Float.compare(r1.getLeft(), r2.getLeft()));

        for (int i = 0; i < dList.size(); i++) {
            float dl = dList.get(i).getLeft() - ll;
            float dr = dList.get(i).getLeft() - lastRight;

            String s = String.format("重排 左左差：: %.5f  左右差: %.5f ", dl, dr);
            Log.d("dealCpInTread", s + dList.get(i).toString());

            ll = dList.get(i).getLeft();
            lastRight = dList.get(i).getRight();
            if (dl > 0.0295f) {
                int count = dList.size();
                for (int j = i; j < count; j++) {
                    dList.remove(i);
                }
                Log.d("dealCpInTread", "尾项差距较大 ,移除");
                break;
            }
        }


        Baseline line = BaselineDetector.detectPrimaryBaseline(dList, 0.06f);

        if (line.count < 3 && dList.size() > 10) {// 数据差距太大 ,去前置信度的 重新取线

            Collections.sort(dList, (r1, r2) -> Float.compare(r2.getConfidence(), r1.getConfidence()));
            dList = dList.subList(0, 9);
            line = BaselineDetector.detectPrimaryBaseline(dList, 0.06f);
        }

        int expCount = 0;//0;
        int cc = 0;
        if (data.getExpCount().containsKey(pos)) {
            expCount = data.getExpCount().get(pos);
        }
        if (data.getCardCount().containsKey(pos)) {
            cc = data.getCardCount().get(pos);
        }

        Log.d("dealCpInTread", "cardCount  : " + cc);
        Log.d("dealCpInTread", "expCount  : " + expCount);

        if (line == null) { //单张识别不出基准线 || expCount == 0
            return null;
        }

        CropArea lCA = getCardAreaNSub(line, 0.7f);
        top_l_X = line.detections.get(0).bbox.left;
        top_cp_Y = line.y;

        Bitmap b_lc = bcHelper.cropBitmapByPercent(bitmap, lCA);
        return new CPData(pos, b_lc, line);
    }

    class CPData {
        CPData(int pos, Bitmap b_lc, Baseline line) {
            this.pos = pos;
            this.b_lc = b_lc;
            this.line = line;
        }

        int pos;
        Bitmap b_lc;
        Baseline line;
    }


    Map<Integer, String> logMap = new HashMap<>();

    private void dealCp(CPData cpData) {
        String logs = "";

        if (cpData == null) return;
        String tess = th.TessBitmap(cpData.b_lc);
        String tess_cr = cpData.line == null ? tess : ResultCorrector_DDZ_CP.correctResults(cpData.line.detections, tess);
        data.updateSXCard(cpData.pos, tess_cr);
        logs += setLog(cpData.pos);

//        try {
        logs += " ||exp:" + data.getExpCount().get(cpData.pos);
        logs += " res: " + tess.replaceAll("\n", "/");
        logs += "|" + tess_cr;

//            logs += " line: " + cpData.line.toStringOnlyBest();
//        } catch (Exception w) {
//            w.printStackTrace();
//        }

        logMap.put(cpData.pos, logs);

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
        });

        ddz3CountList.add(new PeoPle_Count("hlddz_app"));
        ddz3CountList.add(new PeoPle_Count("hlddz_xcx"));
    }


    @Override
    public void reSet() {
        super.reSet();
        ddz3CountList.clear();
        ddz3CountList.add(new PeoPle_Count("hlddz_app"));
        ddz3CountList.add(new PeoPle_Count("hlddz_xcx"));
    }
}
