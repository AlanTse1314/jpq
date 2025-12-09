package com.conbaob.cardrecord.z_game_analyze.bf.ddz_4;

import android.content.Context;
import android.graphics.Bitmap;

import com.conbaob.cardrecord.beans.ddz.PeoPle_Count;
import com.conbaob.cardrecord.beans.orc.DetectionResult;
import com.conbaob.cardrecord.flow_window.FlowWindowHelper;
import com.conbaob.cardrecord.orc.BitmapCropHelper;
import com.conbaob.cardrecord.orc.TessHelper;
import com.conbaob.cardrecord.utils.ONNXInference;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;


/**
 * 腾讯 欢乐斗地主 微信小程序
 **/

public class TX_4_APP_Analyzer extends TX_4_APP_BASE_ONNX_Analyzer {

    @Override
    public void _dealBitmap(Context context, Bitmap bitmap) {
        this.context = context;
        if (th == null)
            th = TessHelper.getInstance(context);
        if (helper == null)
            helper = FlowWindowHelper.getInstance(context);
        if (bcHelper == null)
            bcHelper = BitmapCropHelper.getInstance(context);

        if (onnxInference == null)
            onnxInference = new ONNXInference(context);

        List<DetectionResult> results = onnxInference.runInference(bitmap);


        List<DetectionResult> leftList = new ArrayList<>();
        List<DetectionResult> rightList = new ArrayList<>();
        List<DetectionResult> bottomList = new ArrayList<>();
        List<DetectionResult> topList = new ArrayList<>();
        for (DetectionResult d : results) {
            if (d.bbox.top > 0.6) {
                if (d.bbox.right < 0.9) {
                    bottomList.add(d);
                }
            } else if (d.bbox.left > 0.5 && d.bbox.left < 0.85 && d.bbox.top > 0.361 && d.bbox.top < 0.4) {
                float width = d.bbox.right - d.bbox.left;
                if (width > 0.012 && width < 0.04) {//width > 0.021 &&
//                    if (d.confidence > 0.947) {
                    rightList.add(d);
//                    }
                }
            } else if (d.bbox.left > 0.14 && d.bbox.left < 0.5 && d.bbox.top > 0.361 && d.bbox.top < 0.4) {
                float width = d.bbox.right - d.bbox.left;
//                if (width > 0.021 && width < 0.025) {
                if (width > 0.012 && width < 0.04) {
                    leftList.add(d);
                }
            } else if (d.bbox.left > 0.14 && d.bbox.left < 0.85 && d.bbox.top < 0.361 && d.bbox.top > 0.158) {
                float width = d.bbox.right - d.bbox.left;
//                if (width > 0.021 && width < 0.025) {
                if (width > 0.012 && width < 0.04) {
                    topList.add(d);
                }
            }
        }


        if (!bottomList.isEmpty()) {
            Collections.sort(bottomList, (r1, r2) -> Float.compare(r1.getLeft(), r2.getLeft()));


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
                        String s_c_d = th.TessBitmap_Number(dc.getB_d());
                        data.setCount(s_c_s, s_c_x, s_c_d);
                        logs += " | " + s_c_s + "  " + s_c_x + "  " + s_c_d + " | ";
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }


                String s_mine = DetectionResult.List2Str(bottomList);

                String cs = s_mine;
                logs += cs;
//                logs = ("tess：" + s_mine + "  cr:" + cs).replaceAll("\n", "/");
                data.updateMineCard(cs);
                dealCp(1,leftList);
                dealCp(2,rightList);
                dealCp(3,topList);

                logMap.put(0, setLog(0));
                for (int i : logMap.keySet()) {
                    logs += logMap.get(i);
                }
//                if (cpData_L != null) {
//                    helper.changeData(cpData_L.b_lc);
//                }
                helper.changeData(logs);

//                dealCp(2, topRightList, bitmap);
                helper.changeData(data);
                bitmap.recycle();
            });
        }
    }




    @Override
    public void initDdz3CountList() {
        ddz3CountList.add(new PeoPle_Count("hlddz_4_app"));
    }
}
