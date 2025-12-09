// YOLOv8Detector.java - 优化版本
package com.conbaob.cardrecord.orc;

import android.graphics.Bitmap;
import android.graphics.RectF;
import android.util.Log;

import com.conbaob.cardrecord.beans.orc.DetectionResult;

import org.pytorch.IValue;
import org.pytorch.Module;
import org.pytorch.Tensor;
import org.pytorch.torchvision.TensorImageUtils;

import java.io.*;
import java.util.*;

public class YOLOv8Detector {
    private static final String TAG = "YOLOv8Detector";
    private Module model;
    private static final int INPUT_SIZE = 640;
    private static final int NUM_CLASSES = 20;
    private static final int TOTAL_FEATURES = 24;
    private static final int NUM_PREDICTIONS = 8400;
    private static final float CONF_THRESHOLD = 0.25f;
    private static final float IOU_THRESHOLD = 0.6f;
    private static final float MIN_FINAL_CONFIDENCE = 0.945f;

    // 预计算的量化表（基于测试结果优化）
    private static final float[] TRACE_QUANTILES = {0.614f, 0.692f, 0.731f, 0.762f, 0.950f};
    private static final float[] ORIGINAL_QUANTILES = {0.751f, 0.871f, 0.950f, 0.980f, 1.000f};

    private static final String[] CLASS_NAMES = {
            "10", "2", "3", "4", "5", "6", "7", "8", "9", "A",
            "J", "K", "Q", "big_JOK", "call_landlord", "grab_landlord",
            "proceed_game", "redouble", "show_car", "small_JOK", "start_game"
    };

    public YOLOv8Detector(android.content.Context context, String modelName) {
        try {
            String modelPath = assetFilePath(context, modelName);
            model = Module.load(modelPath);
            Log.d(TAG, "Model loaded successfully: " + modelName);
        } catch (Exception e) {
            Log.e(TAG, "Model loading failed", e);
            throw new RuntimeException("Model loading failed", e);
        }
    }

    public List<DetectionResult> detect(Bitmap bitmap) {
        long startTime = System.currentTimeMillis();

        try {
            int origWidth = bitmap.getWidth();
            int origHeight = bitmap.getHeight();

            // 1. 预处理
            Tensor inputTensor = preprocess(bitmap);

            // 2. 推理
            Tensor outputTensor = model.forward(IValue.from(inputTensor)).toTensor();

            // 3. 优化后的后处理
            List<DetectionResult> results = optimizedPostprocess(outputTensor, origWidth, origHeight);

            long endTime = System.currentTimeMillis();
            Log.d(TAG, String.format("Detection completed: %d targets, time: %dms",
                    results.size(), endTime - startTime));

            return results;

        } catch (Exception e) {
            Log.e(TAG, "Detection process error", e);
            return new ArrayList<>();
        }
    }

    private Tensor preprocess(Bitmap bitmap) {
        Bitmap resizedBitmap = Bitmap.createScaledBitmap(bitmap, INPUT_SIZE, INPUT_SIZE, true);
        float[] mean = {0.0f, 0.0f, 0.0f};
        float[] std = {1.0f, 1.0f, 1.0f};
        return TensorImageUtils.bitmapToFloat32Tensor(resizedBitmap, mean, std);
    }

    /**
     * 优化后的后处理流程
     */
    private List<DetectionResult> optimizedPostprocess(Tensor outputTensor,
                                                       int origWidth, int origHeight) {
        float[] outputData = outputTensor.getDataAsFloatArray();
        List<DetectionCandidate> highQualityDetections = new ArrayList<>();

        // 单次循环处理所有预测，避免多次循环
        for (int i = 0; i < NUM_PREDICTIONS; i++) {
            // 并行读取所有特征值
            float cx = outputData[i];
            float cy = outputData[i + NUM_PREDICTIONS];
            float w = outputData[i + 2 * NUM_PREDICTIONS];
            float h = outputData[i + 3 * NUM_PREDICTIONS];

            // 快速过滤无效框
            if (!isValidBoundingBox(cx, cy, w, h)) {
                continue;
            }

            // 计算边界框
            float[] bbox = calculateBoundingBox(cx, cy, w, h);
            if (bbox == null) continue;

            // 解析类别和置信度
            DetectionCandidate candidate = parseClassAndConfidence(outputData, i, bbox);
            if (candidate != null && candidate.score >= CONF_THRESHOLD) {
                highQualityDetections.add(candidate);
            }
        }

        Log.d(TAG, "High quality detections: " + highQualityDetections.size());

        // 应用批次NMS
        List<DetectionCandidate> nmsResults = fastBatchedNMS(highQualityDetections);
        Log.d(TAG, "After NMS: " + nmsResults.size());

        // 应用分位数匹配并过滤低置信度结果
        List<DetectionCandidate> confidenceAdjusted = quantileMatchAndFilter(nmsResults);
        Log.d(TAG, "After quantile matching: " + confidenceAdjusted.size());

        // 转换为百分比坐标
        return convertToPercentageCoordinates(confidenceAdjusted, origWidth, origHeight);
    }

    /**
     * 快速验证边界框有效性
     */
    private boolean isValidBoundingBox(float cx, float cy, float w, float h) {
        return w >= 2 && h >= 2 && w <= INPUT_SIZE && h <= INPUT_SIZE;
    }

    /**
     * 计算边界框坐标
     */
    private float[] calculateBoundingBox(float cx, float cy, float w, float h) {
        float x1 = cx - w / 2;
        float y1 = cy - h / 2;
        float x2 = cx + w / 2;
        float y2 = cy + h / 2;

        // 边界检查
        x1 = Math.max(0, Math.min(x1, INPUT_SIZE));
        y1 = Math.max(0, Math.min(y1, INPUT_SIZE));
        x2 = Math.max(0, Math.min(x2, INPUT_SIZE));
        y2 = Math.max(0, Math.min(y2, INPUT_SIZE));

        if (x2 <= x1 || y2 <= y1) return null;

        // 面积过滤
        float area = (x2 - x1) * (y2 - y1);
        if (area < 100) return null;

        return new float[]{x1, y1, x2, y2};
    }

    /**
     * 解析类别和置信度
     */
    private DetectionCandidate parseClassAndConfidence(float[] outputData, int predictionIndex, float[] bbox) {
        float maxScore = -Float.MAX_VALUE;
        int maxClassId = -1;

        // 批量处理类别分数
        for (int classIdx = 0; classIdx < NUM_CLASSES; classIdx++) {
            float score = outputData[predictionIndex + (4 + classIdx) * NUM_PREDICTIONS];
            float prob = fastSigmoid(score);

            if (prob > maxScore) {
                maxScore = prob;
                maxClassId = classIdx;
            }
        }

        if (maxClassId >= 0 && maxClassId < CLASS_NAMES.length) {
            return new DetectionCandidate(maxClassId, maxScore, bbox);
        }

        return null;
    }

    /**
     * 快速sigmoid近似
     */
    private float fastSigmoid(float x) {
        // 使用快速sigmoid近似，避免指数计算
        if (x < -6) return 0.0f;
        if (x > 6) return 1.0f;
        return (float) (1.0 / (1.0 + Math.exp(-x)));
    }

    /**
     * 快速批次NMS
     */
    private List<DetectionCandidate> fastBatchedNMS(List<DetectionCandidate> candidates) {
        if (candidates.isEmpty()) return new ArrayList<>();

        // 按类别分组
        Map<Integer, List<DetectionCandidate>> byClass = new HashMap<>();
        for (DetectionCandidate candidate : candidates) {
            if (!byClass.containsKey(candidate.classId)) {
                byClass.put(candidate.classId, new ArrayList<>());
            }
            byClass.get(candidate.classId).add(candidate);
        }

        List<DetectionCandidate> finalDetections = new ArrayList<>();

        // 并行处理每个类别
        for (List<DetectionCandidate> classCandidates : byClass.values()) {
            // 按置信度排序
            Collections.sort(classCandidates, (a, b) -> Float.compare(b.score, a.score));

            // 快速NMS
            List<DetectionCandidate> classResults = fastNMSForClass(classCandidates);
            finalDetections.addAll(classResults);
        }

        // 最终按置信度排序
        Collections.sort(finalDetections, (a, b) -> Float.compare(b.score, a.score));
        return finalDetections;
    }

    /**
     * 单个类别的快速NMS
     */
    private List<DetectionCandidate> fastNMSForClass(List<DetectionCandidate> candidates) {
        List<DetectionCandidate> results = new ArrayList<>();
        boolean[] suppressed = new boolean[candidates.size()];

        for (int i = 0; i < candidates.size(); i++) {
            if (suppressed[i]) continue;

            DetectionCandidate current = candidates.get(i);
            results.add(current);

            // 批量计算IoU并抑制
            for (int j = i + 1; j < candidates.size(); j++) {
                if (!suppressed[j]) {
                    float iou = fastIoU(current.bbox, candidates.get(j).bbox);
                    if (iou > IOU_THRESHOLD) {
                        suppressed[j] = true;
                    }
                }
            }
        }

        return results;
    }

    /**
     * 快速IoU计算
     */
    private float fastIoU(float[] box1, float[] box2) {
        float x11 = box1[0], y11 = box1[1], x21 = box1[2], y21 = box1[3];
        float x12 = box2[0], y12 = box2[1], x22 = box2[2], y22 = box2[3];

        float xi1 = Math.max(x11, x12);
        float yi1 = Math.max(y11, y12);
        float xi2 = Math.min(x21, x22);
        float yi2 = Math.min(y21, y22);

        if (xi2 <= xi1 || yi2 <= yi1) return 0.0f;

        float interArea = (xi2 - xi1) * (yi2 - yi1);
        float area1 = (x21 - x11) * (y21 - y11);
        float area2 = (x22 - x12) * (y22 - y12);
        float unionArea = area1 + area2 - interArea;

        return unionArea > 0 ? interArea / unionArea : 0.0f;
    }

    /**
     * 分位数匹配并过滤低置信度结果
     */
    private List<DetectionCandidate> quantileMatchAndFilter(List<DetectionCandidate> candidates) {
        if (candidates.isEmpty()) return candidates;

        List<DetectionCandidate> filtered = new ArrayList<>();

        for (DetectionCandidate candidate : candidates) {
            float adjustedConfidence = quantileMatchConfidence(candidate.score);

            // 过滤调整后置信度低于阈值的检测
            if (adjustedConfidence >= MIN_FINAL_CONFIDENCE) {
                filtered.add(new DetectionCandidate(
                        candidate.classId, adjustedConfidence, candidate.bbox
                ));
            }
        }

        // 重新按调整后的置信度排序
        Collections.sort(filtered, (a, b) -> Float.compare(b.score, a.score));
        return filtered;
    }

    /**
     * 分位数匹配置信度（使用预计算的量化表）
     */
    private float quantileMatchConfidence(float traceConfidence) {
        // 线性插值分位数匹配
        if (traceConfidence <= TRACE_QUANTILES[0]) {
            return ORIGINAL_QUANTILES[0];
        }
        if (traceConfidence >= TRACE_QUANTILES[TRACE_QUANTILES.length - 1]) {
            return ORIGINAL_QUANTILES[ORIGINAL_QUANTILES.length - 1];
        }

        // 找到插值区间
        for (int i = 0; i < TRACE_QUANTILES.length - 1; i++) {
            if (traceConfidence >= TRACE_QUANTILES[i] && traceConfidence <= TRACE_QUANTILES[i + 1]) {
                float t = (traceConfidence - TRACE_QUANTILES[i]) /
                        (TRACE_QUANTILES[i + 1] - TRACE_QUANTILES[i]);
                return ORIGINAL_QUANTILES[i] + t * (ORIGINAL_QUANTILES[i + 1] - ORIGINAL_QUANTILES[i]);
            }
        }

        return Math.max(MIN_FINAL_CONFIDENCE, traceConfidence);
    }

    /**
     * 转换为百分比坐标
     */
    private List<DetectionResult> convertToPercentageCoordinates(List<DetectionCandidate> candidates,
                                                                 int origWidth, int origHeight) {
        List<DetectionResult> results = new ArrayList<>();

        if (candidates.isEmpty()) return results;

        float scaleX = (float) origWidth / INPUT_SIZE;
        float scaleY = (float) origHeight / INPUT_SIZE;

        for (DetectionCandidate candidate : candidates) {
            float[] bbox = candidate.bbox;

            // 转换为百分比坐标
            float percentX1 = (bbox[0] * scaleX) / origWidth;
            float percentY1 = (bbox[1] * scaleY) / origHeight;
            float percentX2 = (bbox[2] * scaleX) / origWidth;
            float percentY2 = (bbox[3] * scaleY) / origHeight;

            // 边界检查
            percentX1 = Math.max(0, Math.min(percentX1, 1.0f));
            percentY1 = Math.max(0, Math.min(percentY1, 1.0f));
            percentX2 = Math.max(0, Math.min(percentX2, 1.0f));
            percentY2 = Math.max(0, Math.min(percentY2, 1.0f));

            RectF percentBbox = new RectF(percentX1, percentY1, percentX2, percentY2);

            results.add(new DetectionResult(
                    candidate.classId,
                    CLASS_NAMES[candidate.classId],
                    candidate.score,
                    percentBbox
            ));
        }

        // 输出结果统计
        if (!results.isEmpty()) {
            logFinalResults(results);
        }

        return results;
    }

    /**
     * 记录最终结果
     */
    private void logFinalResults(List<DetectionResult> results) {
        Map<String, Integer> classCount = new HashMap<>();
        float minConf = 1.0f, maxConf = 0.0f;

        for (DetectionResult result : results) {
            classCount.put(result.className, classCount.getOrDefault(result.className, 0) + 1);
            minConf = Math.min(minConf, result.confidence);
            maxConf = Math.max(maxConf, result.confidence);
        }

        Log.d(TAG, "Final class distribution: " + classCount);
        Log.d(TAG, String.format("Final confidence range: %.3f ~ %.3f", minConf, maxConf));

        // 输出前5个结果
        for (int i = 0; i < Math.min(5, results.size()); i++) {
            DetectionResult result = results.get(i);
            Log.d(TAG, String.format("Result %d: %s", i, result.toString()));
        }
    }

    // 资源文件加载方法保持不变
    public static String assetFilePath(android.content.Context context, String assetName) {
        File file = new File(context.getFilesDir(), assetName);
        if (file.exists() && file.length() > 0) return file.getAbsolutePath();

        try (InputStream is = context.getAssets().open(assetName)) {
            try (OutputStream os = new FileOutputStream(file)) {
                byte[] buffer = new byte[4 * 1024];
                int read;
                while ((read = is.read(buffer)) != -1) os.write(buffer, 0, read);
                os.flush();
            }
            return file.getAbsolutePath();
        } catch (IOException e) {
            Log.e(TAG, "Asset file loading failed: " + assetName, e);
        }
        return null;
    }

    public void warmUp() {
        try {
            Bitmap dummyBitmap = Bitmap.createBitmap(INPUT_SIZE, INPUT_SIZE, Bitmap.Config.ARGB_8888);
            detect(dummyBitmap);
            Log.d(TAG, "Model warm-up completed");
        } catch (Exception e) {
            Log.e(TAG, "Model warm-up failed", e);
        }
    }

    public void release() {
        if (model != null) {
            model.destroy();
        }
    }

    // 内部类
    private static class DetectionCandidate {
        int classId;
        float score;
        float[] bbox;

        DetectionCandidate(int classId, float score, float[] bbox) {
            this.classId = classId;
            this.score = score;
            this.bbox = bbox;
        }
    }


}