// BaselineDetector.java - 使用top坐标版本
package com.conbaob.cardrecord.z_game_analyze.bf.ddz_4.base;

import android.util.Log;

import com.conbaob.cardrecord.beans.orc.Baseline;
import com.conbaob.cardrecord.beans.orc.DetectionResult;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BaselineDetector_DDZ_4 {
    private static final String TAG = "BaselineDetector";

    // 基准线检测参数
    private static final float BASELINE_TOLERANCE = 0.01f;
    private static final int MIN_BASELINE_COUNT = 2;
    private static final float CONFIDENCE_THRESHOLD = 0.5f;

    /**
     * 基准线信息
     */


    public static Baseline detectPrimaryBaseline(List<DetectionResult> detections) {
        return detectPrimaryBaseline(detections, BASELINE_TOLERANCE);
    }

    /**
     * 直接检测基准线 - 使用top坐标
     */
    public static Baseline detectPrimaryBaseline(List<DetectionResult> detections_, float BASELINE_TOLERANCE) {
        return detectPrimaryBaseline(detections_, BASELINE_TOLERANCE, 1f);
    }

    public static Baseline detectPrimaryBaseline(List<DetectionResult> detections_, float BASELINE_TOLERANCE, float sca) {

        if (detections_ == null || detections_.isEmpty()) {
            Log.d(TAG, "No detections to analyze");
            return null;
        }
        List<DetectionResult> detections = new ArrayList<>();
        for (int i = 0; i < detections_.size(); i++) {
            detections.add(detections_.get(i).clone());
        }


        //按左侧重排
        Collections.sort(detections, (r1, r2) -> Float.compare(r1.getLeft(), r2.getLeft()));

        Log.d(TAG, "Starting baseline detection on " + detections.size() + " detections (using TOP coordinates)");

        // 1. 收集所有top Y坐标
        List<Float> allTopY = new ArrayList<>();
        for (DetectionResult det : detections) {
            if (det.confidence >= CONFIDENCE_THRESHOLD) {
                allTopY.add(det.bbox.top);
            }
        }

        if (allTopY.isEmpty()) {
            Log.d(TAG, "No detections meet confidence threshold");
            return null;
        }

        // 2. 创建top Y坐标直方图（分组到0.001精度）
        Map<Float, Integer> histogram = new HashMap<>();
        for (float y : allTopY) {
            float roundedY = Math.round(y * 1000) / 1000.0f; // 四舍五入到0.001
            histogram.put(roundedY, histogram.getOrDefault(roundedY, 0) + 1);
        }

        // 3. 找到出现次数最多的top Y值
        float bestY = 0;
        int maxCount = 0;

        for (Map.Entry<Float, Integer> entry : histogram.entrySet()) {
            if (entry.getValue() > maxCount) {
                maxCount = entry.getValue();
                bestY = entry.getKey();
            }
        }

        Log.d(TAG, "Most frequent TOP Y: " + bestY + " with " + maxCount + " detections");

        // 4. 检查是否满足最小数量要求
        if (maxCount < MIN_BASELINE_COUNT) {
            Log.d(TAG, "Insufficient detections for baseline: " + maxCount + " < " + MIN_BASELINE_COUNT);
//            return null;
            Collections.sort(detections, (a, b) -> Float.compare(b.confidence, a.confidence));
            bestY = detections.get(0).bbox.top;
            BASELINE_TOLERANCE = 0.002f;
//            List<DetectionResult> baselineDetections =new ArrayList<>();
//            baselineDetections.add( detections.get(0));
//            Baseline baseline = new Baseline(bestY, 1, baselineDetections);
//            return baseline;
        }

        // 5. 获取该基准线上的所有检测
        List<DetectionResult> baselineDetections = sortByLeftAscending(
                getDetectionsNearTopY(detections, bestY, BASELINE_TOLERANCE));


        baselineDetections = removeTooClose(baselineDetections, sca);


        Baseline baseline = new Baseline(bestY, baselineDetections.size(), baselineDetections);
        Log.d(TAG, "Primary baseline detected: " + baseline.toString());
//        logBaselineDetails(baseline);

        return baseline;
    }

    /**
     * 获取指定top Y坐标附近的检测
     */
    private static List<DetectionResult> getDetectionsNearTopY(
            List<DetectionResult> detections, float targetTopY, float tolerance) {

        List<DetectionResult> result = new ArrayList<>();

        for (DetectionResult detection : detections) {
            float topY = detection.bbox.top;
            if (Math.abs(topY - targetTopY) <= tolerance) {
                result.add(detection);
            }
        }

        return result;
    }

    /**
     * 记录基准线详细信息
     */
    private static void logBaselineDetails(Baseline baseline) {
        if (baseline == null || baseline.detections == null) return;

        Log.d(TAG, "=== Baseline Details (TOP Y) ===");
        Log.d(TAG, "Baseline TOP Y: " + baseline.y);
        Log.d(TAG, "Detection count: " + baseline.count);

        // 按X坐标排序
        List<DetectionResult> sorted = new ArrayList<>(baseline.detections);
        sorted.sort((a, b) -> Float.compare(a.bbox.left, b.bbox.left));

        // 统计类别分布
        Map<String, Integer> classCount = new HashMap<>();
        for (DetectionResult det : sorted) {
            classCount.put(det.className, classCount.getOrDefault(det.className, 0) + 1);
        }

        Log.d(TAG, "Class distribution: " + classCount);

        // 输出前10个检测的详细信息（包含top和bottom坐标）
        Log.d(TAG, "Detections on baseline (first 10, showing TOP coordinates):");
        for (int i = 0; i < Math.min(10, sorted.size()); i++) {
            DetectionResult det = sorted.get(i);
            Log.d(TAG, String.format("  %d. %s %.3f [%.3f,%.3f,%.3f,%.3f] (top=%.3f)",
                    i + 1, det.className, det.confidence,
                    det.bbox.left, det.bbox.top, det.bbox.right, det.bbox.bottom,
                    det.bbox.top));
        }
    }

    /**
     * 筛选主要基准线上的检测
     */
    public static List<DetectionResult> filterByPrimaryBaseline(
            List<DetectionResult> detections) {

        Baseline baseline = detectPrimaryBaseline(detections);

        if (baseline != null && baseline.count >= MIN_BASELINE_COUNT) {
            // 按X坐标排序
            List<DetectionResult> filtered = new ArrayList<>(baseline.detections);
            filtered.sort((a, b) -> Float.compare(a.bbox.left, b.bbox.left));

            Log.d(TAG, String.format("Baseline filtering applied: %d -> %d detections",
                    detections.size(), filtered.size()));

            return filtered;
        } else {
            Log.d(TAG, "No suitable baseline found, returning all detections");
            return detections;
        }
    }

    /**
     * 调试方法：分析所有可能的基准线（使用top坐标）
     */
    public static void analyzeAllBaselines(List<DetectionResult> detections) {
        if (detections == null || detections.isEmpty()) {
            Log.d(TAG, "No detections to analyze");
            return;
        }

        Log.d(TAG, "=== Complete Baseline Analysis (TOP Coordinates) ===");
        Log.d(TAG, "Total detections: " + detections.size());

        // 收集所有top Y坐标
        List<Float> allTopY = new ArrayList<>();
        for (DetectionResult det : detections) {
            allTopY.add(det.bbox.top);
        }

        // 创建详细的直方图
        Map<Float, Integer> histogram = new HashMap<>();
        for (float y : allTopY) {
            float roundedY = Math.round(y * 1000) / 1000.0f;
            histogram.put(roundedY, histogram.getOrDefault(roundedY, 0) + 1);
        }

        // 按频率排序
        List<Map.Entry<Float, Integer>> sorted = new ArrayList<>(histogram.entrySet());
        sorted.sort((a, b) -> b.getValue().compareTo(a.getValue()));

        Log.d(TAG, "TOP Y coordinate frequency distribution:");
        for (int i = 0; i < Math.min(20, sorted.size()); i++) {
            Map.Entry<Float, Integer> entry = sorted.get(i);
            Log.d(TAG, String.format("  TOP Y=%.3f: %d detections", entry.getKey(), entry.getValue()));
        }

        // 检测主要基准线
        Baseline primary = detectPrimaryBaseline(detections);
        if (primary != null) {
            Log.d(TAG, "PRIMARY BASELINE FOUND: " + primary.toString());
        } else {
            Log.d(TAG, "NO PRIMARY BASELINE FOUND");
        }

        // 显示所有检测的top Y坐标
        Log.d(TAG, "All detection TOP Y coordinates:");
        for (DetectionResult det : detections) {
            Log.d(TAG, String.format("  %s: TOP Y=%.3f, BOTTOM Y=%.3f",
                    det.className, det.bbox.top, det.bbox.bottom));
        }
    }

    /**
     * 手动指定基准线进行筛选（使用top坐标）
     */
    public static List<DetectionResult> filterByManualBaseline(
            List<DetectionResult> detections, float manualBaselineTopY) {

        List<DetectionResult> filtered =
                getDetectionsNearTopY(detections, manualBaselineTopY, BASELINE_TOLERANCE);

        // 按X坐标排序
        filtered.sort((a, b) -> Float.compare(a.bbox.left, b.bbox.left));

        Log.d(TAG, String.format("Manual baseline filtering (TOP Y=%.3f): %d -> %d detections",
                manualBaselineTopY, detections.size(), filtered.size()));

        return filtered;
    }

    /**
     * 同时分析top和bottom坐标，找出最佳基准线
     */
    public static void analyzeBothCoordinates(List<DetectionResult> detections) {
        if (detections == null || detections.isEmpty()) return;

        Log.d(TAG, "=== Dual Coordinate Analysis ===");

        // 分析top坐标
        Map<Float, Integer> topHistogram = new HashMap<>();
        Map<Float, Integer> bottomHistogram = new HashMap<>();

        for (DetectionResult det : detections) {
            float topY = Math.round(det.bbox.top * 1000) / 1000.0f;
            float bottomY = Math.round(det.bbox.bottom * 1000) / 1000.0f;

            topHistogram.put(topY, topHistogram.getOrDefault(topY, 0) + 1);
            bottomHistogram.put(bottomY, bottomHistogram.getOrDefault(bottomY, 0) + 1);
        }

        // 找到top坐标的最佳基准线
        float bestTopY = 0;
        int bestTopCount = 0;
        for (Map.Entry<Float, Integer> entry : topHistogram.entrySet()) {
            if (entry.getValue() > bestTopCount) {
                bestTopCount = entry.getValue();
                bestTopY = entry.getKey();
            }
        }

        // 找到bottom坐标的最佳基准线
        float bestBottomY = 0;
        int bestBottomCount = 0;
        for (Map.Entry<Float, Integer> entry : bottomHistogram.entrySet()) {
            if (entry.getValue() > bestBottomCount) {
                bestBottomCount = entry.getValue();
                bestBottomY = entry.getKey();
            }
        }

        Log.d(TAG, "Top coordinate analysis: Y=" + bestTopY + " with " + bestTopCount + " detections");
        Log.d(TAG, "Bottom coordinate analysis: Y=" + bestBottomY + " with " + bestBottomCount + " detections");

        // 选择检测数量更多的作为主要基准线
        if (bestTopCount >= bestBottomCount) {
            Log.d(TAG, "Using TOP coordinates for baseline (more consistent)");
        } else {
            Log.d(TAG, "Using BOTTOM coordinates for baseline (more consistent)");
        }
    }

    public static List<DetectionResult> sortByLeftAscending(List<DetectionResult> results) {
        if (results == null || results.size() <= 1) {
            return results;
        }

        List<DetectionResult> sorted = new ArrayList<>(results);
        Collections.sort(sorted, new Comparator<DetectionResult>() {
            @Override
            public int compare(DetectionResult a, DetectionResult b) {
                return Float.compare(a.bbox.left, b.bbox.left);
            }
        });

        return sorted;
    }

    //    public static List<DetectionResult> removeTooClose(List<DetectionResult> results){
//        return removeTooClose(results,1f);
//    }
//
    public static List<DetectionResult> removeTooClose(List<DetectionResult> results, float sca) {
        if (results == null || results.size() <= 1) {
            return results;
        }


        Collections.sort(results, (r1, r2) -> Float.compare(r1.getLeft(), r2.getLeft()));

        float withCount = 0f;
        for (int i = 0; i < results.size(); i++) {
            withCount += results.get(i).getWidth();
        }
        float pjWith = withCount / results.size();
        pjWith = pjWith * 4 / 3;

        for (int i = results.size() - 1; i > 0; i--) {
            DetectionResult d = results.get(i);
            DetectionResult pd = results.get(i - 1);
            if (Math.abs(d.bbox.left - pd.bbox.left) < 0.014 * sca) {

                if (d.confidence > pd.confidence && (d.getWidth() < pd.getWidth() || d.getWidth() < pjWith)) {
                    results.remove(pd);
                    d.className += ";" + pd.className;

                } else {
                    results.remove(d);
                    pd.className += ";" + d.className;

                }
            }
        }

        Collections.sort(results, (r1, r2) -> Float.compare(r1.getRight(), r2.getRight()));
        for (int i = results.size() - 1; i > 0; i--) {
            DetectionResult d = results.get(i);
            DetectionResult pd = results.get(i - 1);
            if (Math.abs(d.bbox.right - pd.bbox.right) < 0.014 * sca) {
                float dleft = Math.min(d.getLeft(), pd.getLeft());

                if (d.confidence > pd.confidence && (d.getWidth() < pd.getWidth() || d.getWidth() < pjWith)) {
                    results.remove(pd);
                    d.className += ";" + pd.className;
                    d.setLeft(dleft);
                } else {
                    results.remove(d);
                    pd.className += ";" + d.className;
                    pd.setLeft(dleft);

                }
            }
        }


        return results;
    }


    public static List<DetectionResult> removeTooCloseAll(List<DetectionResult> results) {
        if (results == null || results.size() <= 1) {
            return results;
        }

        for (int i = results.size() - 1; i > 0; i--) {
            DetectionResult d = results.get(i);
            if (d.getWidth() > 0.033 || d.getWidth() < 0.021 * 0.8) {
                results.remove(d);
            }
        }

        Collections.sort(results, (r1, r2) -> Float.compare(r1.getLeft(), r2.getLeft()));

        for (int i = results.size() - 1; i > 0; i--) {
            DetectionResult d = results.get(i);
            DetectionResult pd = results.get(i - 1);
            if (Math.abs(d.bbox.left - pd.bbox.left) < 0.015 && Math.abs(d.bbox.top - pd.bbox.top) < 0.015) {
                if (d.confidence > pd.confidence) {
                    results.remove(pd);
                    d.className += ";" + pd.className;
                } else {
                    results.remove(d);
                    pd.className += ";" + d.className;
                }
            }
        }


        Collections.sort(results, (r1, r2) -> Float.compare(r1.getTop(), r2.getTop()));

        for (int i = results.size() - 1; i > 0; i--) {
            DetectionResult d = results.get(i);
            DetectionResult pd = results.get(i - 1);
            if (Math.abs(d.bbox.left - pd.bbox.left) < 0.015 && Math.abs(d.bbox.top - pd.bbox.top) < 0.015) {
                if (d.confidence > pd.confidence) {
                    results.remove(pd);
                    d.className += ";" + pd.className;

                } else {
                    results.remove(d);
                    pd.className += ";" + d.className;

                }

            }
        }


        Collections.sort(results, (r1, r2) -> Float.compare(r2.getConfidence(), r1.getConfidence()));
        return results;
    }

    public static List<DetectionResult> removeTooCloseAllCP(List<DetectionResult> results) {
        if (results == null || results.size() <= 1) {
            return results;
        }

        for (int i = results.size() - 1; i > 0; i--) {
            DetectionResult d = results.get(i);
            if (d.getWidth() > 0.030 || d.getWidth() < 0.021 * 0.7) {
                results.remove(d);
            }
        }

        Collections.sort(results, (r1, r2) -> Float.compare(r1.getLeft(), r2.getLeft()));

        for (int i = results.size() - 1; i > 0; i--) {
            DetectionResult d = results.get(i);
            DetectionResult pd = results.get(i - 1);
            if (Math.abs(d.bbox.left - pd.bbox.left) < 0.015 && Math.abs(d.bbox.top - pd.bbox.top) < 0.015) {
                if (d.confidence > pd.confidence) {
                    results.remove(pd);
                    d.className += ";" + pd.className;
                } else {
                    results.remove(d);
                    pd.className += ";" + d.className;
                }
            }
        }


        Collections.sort(results, (r1, r2) -> Float.compare(r1.getTop(), r2.getTop()));

        for (int i = results.size() - 1; i > 0; i--) {
            DetectionResult d = results.get(i);
            DetectionResult pd = results.get(i - 1);
            if (Math.abs(d.bbox.left - pd.bbox.left) < 0.015 && Math.abs(d.bbox.top - pd.bbox.top) < 0.015) {
                if (d.confidence > pd.confidence) {
                    results.remove(pd);
                    d.className += ";" + pd.className;

                } else {
                    results.remove(d);
                    pd.className += ";" + d.className;

                }

            }
        }


        Collections.sort(results, (r1, r2) -> Float.compare(r2.getConfidence(), r1.getConfidence()));
        return results;
    }


}