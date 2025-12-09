package com.conbaob.cardrecord.orc;

import android.content.Context;
import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.util.Log;

import com.googlecode.tesseract.android.TessBaseAPI;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.Map;

public class TessHelper {
    private static String TAG = "TessHelper";
    private Context context;

    private TessHelper(Context context) {
        this.context = context;
    }

    private static TessHelper helper;

    private TessBaseAPI tessBaseAPI;
    private TessBaseAPI tessBaseAPI_Number;

    public static TessHelper getInstance(Context context) {
        if (helper == null) {
            helper = new TessHelper(context);
        }
        return helper;
    }

    private void init() {
        copyTessDataToStorage("eng.traineddata", "chi_sim.traineddata", "cc4.traineddata");
        tessBaseAPI = new TessBaseAPI();
        tessBaseAPI_Number = new TessBaseAPI();
        // 初始化 Tesseract4Android
        // 指定数据文件路径，通常为应用内部存储的某个目录
        String dataPath = new File(context.getFilesDir(), "tesseract").getAbsolutePath();
        File dataPathFile = new File(dataPath);
        if (!dataPathFile.exists()) {
            if (!dataPathFile.mkdirs()) {
                Log.e("TAG", "无法创建目录: " + dataPathFile.getAbsolutePath());
                return;
            }
        }
        if (dataPathFile.exists()) {
            Log.d("TAG", "目录存在: " + dataPathFile.getAbsolutePath());
        } else {
            Log.e("TAG", "目录仍然不存在");
        }
        // 选择 OCR 引擎模式 :cite[1]
        @TessBaseAPI.OcrEngineMode int ocrEngineMode = TessBaseAPI.OEM_TESSERACT_LSTM_COMBINED; // 例如，使用 LSTM 引擎

        // 创建配置 Map，用于设置高级参数
        Map<String, String> configMap = new HashMap<>();
        // 将您的 configStr 中的键值对解析并放入这个 Map 中
        // 例如，设置白名单 :cite[1]
//        configMap.put("tessedit_char_whitelist", "23456789JQKASG");

        /**
         * 模式常量	PSM 值	适用场景
         * PSM_OSD_ONLY	0	进行方向和脚本检测，但不执行识别。
         * PSM_AUTO_OSD	1	全自动页面分割，并带有方向和脚本检测。
         * PSM_SINGLE_BLOCK	6	图像是统一的文本块。适用于截取的一段文字。
         * PSM_SINGLE_LINE	7	图像是单行文本。
         * PSM_SINGLE_WORD	8	图像中是单个单词。
         * PSM_SPARSE_TEXT	11	识别图像中稀疏分布的文本。
         * PSM_RAW_LINE	13	将图像视为单行文本，不使用任何特定规则分割。*/

//        configMap.put("tessedit_pageseg_mode", "13"); // 使用 PSM 数值
        // 提高识别精度配置
        configMap.put("tessedit_pageseg_mode", "6"); // PSM_SINGLE_CHAR
        configMap.put("classify_bln_numeric_mode", "0");

        // 初始化 API，使用英文语言包
        if (!tessBaseAPI.init(dataPath, "cc4", ocrEngineMode, configMap)) { // 可指定多种语言，如 "eng+deu+fra"
            // 初始化失败处理
            tessBaseAPI.recycle();
        }


        configMap.put("tessedit_char_whitelist", "0123456789");
        // 初始化 API，使用英文语言包
        if (!tessBaseAPI_Number.init(dataPath, "eng", ocrEngineMode, configMap)) { // 可指定多种语言，如 "eng+deu+fra"
            // 初始化失败处理
            tessBaseAPI_Number.recycle();
        }
    }


    public void copyTessDataToStorage(String... tessDataFiles) {
        String tessDataDirPath = new File(context.getFilesDir(), "tesseract").getAbsolutePath() + "/tessdata/";

        File tessDataDir = new File(tessDataDirPath);
        if (!tessDataDir.exists()) {
            tessDataDir.mkdirs();
        }
        AssetManager assetManager = context.getAssets();
        for (String fileName : tessDataFiles) {
            File outFile = new File(tessDataDirPath + fileName);
            if (outFile.exists()) continue;
            try (InputStream in = assetManager.open("tessdata/" + fileName);
                 OutputStream out = new FileOutputStream(outFile)) {
                byte[] buffer = new byte[1024];
                int read;
                while ((read = in.read(buffer)) != -1) {
                    out.write(buffer, 0, read);
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }


    public String TessBitmap(Bitmap bitmap) {
        if (bitmap == null) {
            return "";
        }

        if (tessBaseAPI == null) {
            init();
        }
        String result = "";

        try {
            tessBaseAPI.setImage(bitmap);
            result = tessBaseAPI.getUTF8Text();

//            if (bitmap != null) {
//                bitmap.recycle();
//                bitmap = null;
//            }

        } catch (Exception e) {

        }
        return result;
    }


    public String TessBitmap_Number(Bitmap bitmap) {
        if (tessBaseAPI_Number == null) {
            init();
        }
        String result = "";

        try {
            tessBaseAPI_Number.setImage(bitmap);
            result = tessBaseAPI_Number.getUTF8Text();

            if (bitmap != null) {
                bitmap.recycle();
                bitmap = null;
            }

        } catch (Exception e) {

        }
        return result;
    }


}
