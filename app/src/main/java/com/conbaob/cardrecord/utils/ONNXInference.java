package com.conbaob.cardrecord.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.RectF;
import android.util.Log;


import com.conbaob.cardrecord.beans.orc.DetectionResult;

import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtSession;

public class ONNXInference {
    private static final String TAG = "ONNXInference";

    private OrtEnvironment environment;
    private OrtSession session;
    private OrtSession.SessionOptions sessionOptions;

    // 模型配置 - 根据你的best.onnx模型调整这些参数
    private static final int INPUT_SIZE = 640;
    private static final int NUM_CLASSES = 28; // 根据你的data.yaml调整
    private static final float CONFIDENCE_THRESHOLD = 0.25f;
    private static final float IOU_THRESHOLD = 0.45f;

    // 类别名称 - 根据你的data.yaml填写
    private static final String[] CLASS_NAMES = {
            "10", "2", "3", "4", "5", "6", "7", "8", "9",
            "A", "J", "K", "Q",
            "again_game", "applet", "big_JOK", "call_landlord",
            "grab_landlord", "match_start", "next_round", "proceed_game",
            "ready", "redouble", "redouble_bo", "redouble_no",
            "show_car", "small_JOK", "start_game"
    };

    public ONNXInference(Context context) {
        try {
            environment = OrtEnvironment.getEnvironment();
            sessionOptions = new OrtSession.SessionOptions();

            // 可选：设置优化级别
            sessionOptions.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT);

            // 可选：启用CPU优化
            sessionOptions.setCPUArenaAllocator(true);

            // 从assets加载模型
            InputStream modelStream = context.getAssets().open("best251209.onnx");
            byte[] modelData = new byte[modelStream.available()];
            modelStream.read(modelData);
            modelStream.close();

            session = environment.createSession(modelData, sessionOptions);

            Log.i(TAG, "ONNX模型加载成功");
            Log.i(TAG, "输入名称: " + session.getInputInfo().keySet().iterator().next());
            Log.i(TAG, "输出名称: " + session.getOutputInfo().keySet().iterator().next());

        } catch (Exception e) {
            Log.e(TAG, "ONNX模型加载失败", e);
        }
    }

    /**
     * 预处理图像
     */
    private FloatBuffer preprocessImage(Bitmap bitmap) {
        Bitmap resizedBitmap = Bitmap.createScaledBitmap(bitmap, INPUT_SIZE, INPUT_SIZE, true);

        // 分配缓冲区 [1, 3, 640, 640]
        FloatBuffer inputBuffer = ByteBuffer.allocateDirect(1 * 3 * INPUT_SIZE * INPUT_SIZE * 4)
                .order(ByteOrder.nativeOrder())
                .asFloatBuffer();

        int[] pixels = new int[INPUT_SIZE * INPUT_SIZE];
        resizedBitmap.getPixels(pixels, 0, INPUT_SIZE, 0, 0, INPUT_SIZE, INPUT_SIZE);

        // 转换为CHW格式并归一化
        for (int i = 0; i < INPUT_SIZE * INPUT_SIZE; i++) {
            int pixel = pixels[i];

            // 提取RGB通道并归一化到[0,1]
            float r = ((pixel >> 16) & 0xff) / 255.0f;
            float g = ((pixel >> 8) & 0xff) / 255.0f;
            float b = (pixel & 0xff) / 255.0f;

            // CHW格式: 先所有R, 然后所有G, 然后所有B
            inputBuffer.put(i, r);
            inputBuffer.put(i + INPUT_SIZE * INPUT_SIZE, g);
            inputBuffer.put(i + 2 * INPUT_SIZE * INPUT_SIZE, b);
        }

        return inputBuffer;
    }


    /**
     * 运行推理
     */
    public List<DetectionResult> runInference(Bitmap bitmap) {
        if (session == null) {
            Log.e(TAG, "ONNX会话未初始化");
            return new ArrayList<>();
        }

        try {
            // 1. 预处理图像
            FloatBuffer inputBuffer = preprocessImage(bitmap);
            long[] shape = {1, 3, INPUT_SIZE, INPUT_SIZE};

            // 2. 创建输入tensor
            OnnxTensor inputTensor = OnnxTensor.createTensor(environment, inputBuffer, shape);

            // 3. 运行推理
            String inputName = session.getInputInfo().keySet().iterator().next();
            OrtSession.Result results = session.run(Collections.singletonMap(inputName, inputTensor));

            // 4. 获取输出
            OnnxTensor outputTensor = (OnnxTensor) results.get(0);
            float[][][] outputData = (float[][][]) outputTensor.getValue();

            // 5. 解析YOLOv8输出
            List<com.conbaob.cardrecord.beans.orc.DetectionResult> detections =
                    parseYOLOv8Output3D(outputData, bitmap.getWidth(), bitmap.getHeight());

            // 6. 清理资源
            inputTensor.close();
            outputTensor.close();

//            Log.i(TAG, "检测到 " + detections.size() + " 个目标");
            return detections;

        } catch (Exception e) {
            Log.e(TAG, "推理失败", e);
            return new ArrayList<>();
        }
    }

    /**
     * 解析YOLOv8输出
     */
    private List<com.conbaob.cardrecord.beans.orc.DetectionResult> parseYOLOv8Output3D(
            float[][][] outputData3D, int originalWidth, int originalHeight) {

        List<com.conbaob.cardrecord.beans.orc.DetectionResult> detections = new ArrayList<>();

        // YOLOv8输出格式: [1, 84, 8400]
        int numChannels = outputData3D[0].length;    // 84
        int numPredictions = outputData3D[0][0].length; // 8400

//        Log.d(TAG, "输出形状: [1, " + numChannels + ", " + numPredictions + "]");

        for (int i = 0; i < numPredictions; i++) {
            // 提取边界框 (x, y, w, h)
            float x = outputData3D[0][0][i];
            float y = outputData3D[0][1][i];
            float w = outputData3D[0][2][i];
            float h = outputData3D[0][3][i];

            // 提取类别概率
            float maxConfidence = 0;
            int classId = -1;

            for (int j = 0; j < NUM_CLASSES; j++) {
                float confidence = outputData3D[0][4 + j][i];
                if (confidence > maxConfidence) {
                    maxConfidence = confidence;
                    classId = j;
                }
            }

            // 应用置信度阈值
            if (maxConfidence < CONFIDENCE_THRESHOLD) {
                continue;
            }

            // 转换为像素坐标
             RectF bbox = convertToPixelCoordinates(x, y, w, h, originalWidth, originalHeight);

            // 创建DetectionResult
            String className = classId < CLASS_NAMES.length ? CLASS_NAMES[classId] : "class_" + classId;
            com.conbaob.cardrecord.beans.orc.DetectionResult detection =
                    new com.conbaob.cardrecord.beans.orc.DetectionResult(classId, className, maxConfidence, bbox);

            detections.add(detection);
        }

        // 应用NMS
        return nonMaximumSuppression(detections);
    }

    /**
     * 将归一化坐标转换为像素坐标
     */
    /**
     * 将归一化坐标转换为像素坐标
     */
    private RectF convertToPixelCoordinates(float x, float y, float w, float h,
                                            int originalWidth, int originalHeight) {
        if (x>=1){x=x/640;}
        if (y>=1){y=y/640;}
        if (w>=1){w=w/640;}
        if (h>=1){h=h/640;}

        // YOLOv8输出已经是归一化坐标 [0,1]，直接转换为像素坐标
        // 计算实际像素坐标
        float left = (x - w / 2) ;//* originalWidth;
        float top = (y - h / 2) ;//* originalHeight;
        float right = (x + w / 2); //* originalWidth;
        float bottom = (y + h / 2); //* originalHeight;

        // 确保坐标在图像范围内
        left = Math.max(0, Math.min(originalWidth, left));
        top = Math.max(0, Math.min(originalHeight, top));
        right = Math.max(0, Math.min(originalWidth, right));
        bottom = Math.max(0, Math.min(originalHeight, bottom));

//        Log.d(TAG, String.format("坐标转换: 归一化[%.3f,%.3f,%.3f,%.3f] -> 像素[%.1f,%.1f,%.1f,%.1f]",
//                x, y, w, h, left, top, right, bottom));

        return new RectF(left, top, right, bottom);
    }

    /**
     * 非极大值抑制
     */
    private List<com.conbaob.cardrecord.beans.orc.DetectionResult> nonMaximumSuppression(
            List<com.conbaob.cardrecord.beans.orc.DetectionResult> detections) {

        List<com.conbaob.cardrecord.beans.orc.DetectionResult> results = new ArrayList<>();

        // 按置信度排序
        detections.sort((a, b) -> Float.compare(b.getConfidence(), a.getConfidence()));

        while (!detections.isEmpty()) {
            // 取置信度最高的检测结果
            com.conbaob.cardrecord.beans.orc.DetectionResult best = detections.remove(0);
            results.add(best);

            // 移除与当前最佳结果重叠度高的检测结果
            detections.removeIf(detection -> {
                float iou = calculateIoU(best.bbox, detection.bbox);
                return iou > IOU_THRESHOLD;
            });
        }

        return results;
    }

    /**
     * 计算IoU
     */
    private float calculateIoU(RectF box1, RectF box2) {
        float interLeft = Math.max(box1.left, box2.left);
        float interTop = Math.max(box1.top, box2.top);
        float interRight = Math.min(box1.right, box2.right);
        float interBottom = Math.min(box1.bottom, box2.bottom);

        if (interRight < interLeft || interBottom < interTop) {
            return 0.0f;
        }

        float interArea = (interRight - interLeft) * (interBottom - interTop);
        float area1 = (box1.right - box1.left) * (box1.bottom - box1.top);
        float area2 = (box2.right - box2.left) * (box2.bottom - box2.top);
        float unionArea = area1 + area2 - interArea;

        return interArea / unionArea;
    }

    /**
     * 释放资源
     */
    public void close() {
        try {
            if (session != null) {
                session.close();
            }
            if (sessionOptions != null) {
                sessionOptions.close();
            }
            if (environment != null) {
                environment.close();
            }
        } catch (Exception e) {
            Log.e(TAG, "释放资源失败", e);
        }
    }
}