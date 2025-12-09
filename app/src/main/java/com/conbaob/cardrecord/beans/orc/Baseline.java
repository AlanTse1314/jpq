package com.conbaob.cardrecord.beans.orc;

import java.util.List;

public  class Baseline {
    public float y;                    // 基准线Y坐标（使用top）
    public int count;                 // 该基准线上的检测数量
    public List<DetectionResult> detections; // 该基准线上的检测

    public Baseline(float y, int count, List<DetectionResult> detections) {
        this.y = y;
        this.count = count;
        this.detections = detections;
    }

    @Override
    public String toString() {
//            String s = String.format("Baseline[y=%.3f, count=%d]", y, detections.size());
        String s = "";
        for (DetectionResult d : detections) {
            s += "|" + d.className;
        }
        return s;
    }
    public String toStringOnlyBest() {
//            String s = String.format("Baseline[y=%.3f, count=%d]", y, detections.size());
        String s = "";
        for (DetectionResult d : detections) {


            s += d.className.split(";")[0];
        }
        return s;
    }

}