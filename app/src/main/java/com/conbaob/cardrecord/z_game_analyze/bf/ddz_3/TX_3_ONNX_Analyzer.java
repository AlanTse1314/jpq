package com.conbaob.cardrecord.z_game_analyze.bf.ddz_3;

import android.content.Context;
import android.graphics.Bitmap;

import com.conbaob.cardrecord.beans.ddz.PeoPle_Count;
import com.conbaob.cardrecord.beans.orc.Baseline;
import com.conbaob.cardrecord.beans.orc.CropArea;
import com.conbaob.cardrecord.beans.orc.DetectionResult;
import com.conbaob.cardrecord.flow_window.FlowWindowHelper;
import com.conbaob.cardrecord.orc.BitmapCropHelper;
import com.conbaob.cardrecord.orc.TessHelper;
import com.conbaob.cardrecord.utils.ONNXInference;
import com.conbaob.cardrecord.z_game_analyze.bf.ddz_3.base.DDZ_3_BaseAnalyzer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


/**
 * 腾讯 欢乐斗地主 微信小程序
 **/

public class TX_3_ONNX_Analyzer extends DDZ_3_BaseAnalyzer {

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


            for (int i = 0; i < ddz3CountList.size(); i++) {
                ddz3CountList.get(i).cropBitmap(bcHelper, bitmap);
            }

//            ///TODO : 处理出牌的数据
//            CPData cpData_L = dealCpInTread(1, topLeftList, bitmap);
//            CPData cpData_R = dealCpInTread(2, topRightList, bitmap);

            handler.post(() -> {

                int rightI = -1;
                logs = "";
                for (int i = 0; i < ddz3CountList.size(); i++) {
                    try {
                        PeoPle_Count dc = ddz3CountList.get(i);
                        String s_c_s = th.TessBitmap_Number(dc.getB_s());
                        String s_c_x = th.TessBitmap_Number(dc.getB_x());
                        if (data.setCount(s_c_s, s_c_x)) {
                            dc.setRecTimes(dc.getRecTimes() + 1);
                        }
                        ;
                        logs += " | " + s_c_s + "  " + s_c_x + " | ";
                        if (dc.getRecTimes() > 3) {
                            rightI = i;
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }

//                if (rightI!=-1&&ddz3CountList.)
                String s_mine = DetectionResult.List2Str(bottomList);


                String cs = s_mine;
                logs += cs;
//                logs = ("tess：" + s_mine + "  cr:" + cs).replaceAll("\n", "/");
                data.updateMineCard(cs);
                dealCp(1,topLeftList);
                dealCp(2,topRightList);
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
                } catch (Exception e) {
                }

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
