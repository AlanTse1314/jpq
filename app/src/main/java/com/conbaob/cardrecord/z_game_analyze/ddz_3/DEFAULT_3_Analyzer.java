package com.conbaob.cardrecord.z_game_analyze.ddz_3;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.net.Uri;
import android.util.Log;

import com.conbaob.cardrecord.beans.orc.DetectionResult;
import com.conbaob.cardrecord.flow_window.FlowWindowHelper;
import com.conbaob.cardrecord.orc.BitmapCropHelper;
import com.conbaob.cardrecord.orc.TessHelper;
import com.conbaob.cardrecord.utils.CommonUtils;
import com.conbaob.cardrecord.utils.ONNXInference;
import com.conbaob.cardrecord.utils.SPUtils;
import com.conbaob.cardrecord.utils.ToastUtils;
import com.conbaob.cardrecord.z_game_analyze.ddz_3.area.DEFAULT_3_AREA;
import com.conbaob.cardrecord.z_game_analyze.ddz_3.area.HX_3_AREA;
import com.conbaob.cardrecord.z_game_analyze.ddz_3.base.DDZ_3_BASE_AREA;
import com.conbaob.cardrecord.z_game_analyze.ddz_3.base.DDZ_3_BaseAnalyzer;
import com.conbaob.cardrecord.z_game_analyze.ddz_3.databean.DDZ_3_DEFAULT_DATA;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


/**
 * 腾讯 欢乐斗地主 微信小程序
 **/

public class DEFAULT_3_Analyzer extends DDZ_3_BaseAnalyzer {
    private static final String TAG = "Analyzer";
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

        if (onnxInference == null)
            onnxInference = new ONNXInference(context);

        if ((boolean) SPUtils.get(context, "save", true)) {

            try {
//                Bitmap result = Bitmap.createBitmap(bitmap.getWidth(), bitmap.getHeight(), bitmap.getConfig());
                Bitmap resizedBitmap = Bitmap.createScaledBitmap(bitmap, 640, 640, true);
//                Canvas canvas = new Canvas(result);
//                canvas.drawBitmap(bitmap, 0, 0, null); // 首先绘制原图
//                CommonUtils.drawView(context, helper.getFloatView(), canvas, bitmap.getWidth(), bitmap.getHeight(), 1f,0);
//                CommonUtils.drawView(context, helper.getFloatView_log(), canvas, bitmap.getWidth(), bitmap.getHeight(), 1f,600);
                Uri uri = CommonUtils.saveImageToGallery(context, resizedBitmap, System.currentTimeMillis() + "");
                SPUtils.put(context, "save", false);
                resizedBitmap.recycle();
            } catch (Exception e) {
            }

            handler.post(() -> {
                ToastUtils.showToast("已保存");
            });

        }


        List<DetectionResult> results = onnxInference.runInference(bitmap);
        List<DetectionResult> topLeftList = new ArrayList<>();
        List<DetectionResult> topRightList = new ArrayList<>();
        List<DetectionResult> bottomList = new ArrayList<>();

        DDZ_3_BASE_AREA area ;

        if (gameSetting != null && gameSetting.getGame().contains("欢喜")) {
            area =new  HX_3_AREA();

        }else {
             area = new DEFAULT_3_AREA();
        }


        for (DetectionResult d : results) {
            if (d.bbox.top > area.getDeliverLine()) {
                if (area.isBottom(d)) {
                    bottomList.add(d);
                }
            } else if (area.isRight(d)) {
                if (area.cpSize(d)) {//width > 0.021 &&
                    topRightList.add(d);
                }
            } else if (area.isLeft(d)) {
                if (area.cpSize(d)) {
                    topLeftList.add(d);
                }
            }
        }
        Log.i(TAG, "检测到 " + results.size()
                + " 个目标, bottomList "+bottomList.size()
                + " 个目标, topRightList "+topRightList.size()
                + " 个目标, topLeftList "+topLeftList.size());


        if (!bottomList.isEmpty()) {
            Collections.sort(bottomList, (r1, r2) -> Float.compare(r1.getLeft(), r2.getLeft()));
            handler.post(() -> {
                logs = "";
                String cs = DetectionResult.List2Str(bottomList);
                cs = ResultCorrector_DD3.correctResults(cs);
                logs += cs + "  " + cs.length();
                data.updateMineCard(cs);
                dealCp(1, topLeftList);
                dealCp(2, topRightList);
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
        if (dList.isEmpty()) return;
        String logs = "";

        Collections.sort(dList, (r1, r2) -> Float.compare(r1.getLeft(), r2.getLeft()));

        String tess_cr = DetectionResult.List2Str(dList);
        tess_cr = ResultCorrector_DD3_CP.correctResults(tess_cr, data);
        data.updateSXCard(pos, tess_cr);
        logs += setLog(pos);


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
            this.data = new DDZ_3_DEFAULT_DATA();

        });

        this.data = new DDZ_3_DEFAULT_DATA();
    }

}
