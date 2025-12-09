package com.conbaob.cardrecord.beans.orc;

import android.graphics.RectF;

import androidx.annotation.NonNull;

import java.util.List;

public class DetectionResult implements Cloneable {
    public int classId;
    public String className;
    public float confidence;
    public RectF bbox;

    public DetectionResult(int classId, String className, float confidence, RectF bbox) {
        this.classId = classId;
        this.className = className;
        this.confidence = confidence;
        this.bbox = bbox;
    }

    @Override
    public String toString() {
        return String.format("%s %.6f [l: %.3f,t: %.3f,r: %.3f,b: %.3f] 高：%.4f 宽：%.4f",
                className, confidence,
                bbox.left, bbox.top, bbox.right, bbox.bottom, bbox.bottom - bbox.top, bbox.right - bbox.left);
    }

    public float getCenterX() {
        return (bbox.left + bbox.right) / 2.0f;
    }

    public float getCenterY() {
        return (bbox.top + bbox.bottom) / 2.0f;
    }

    public float getLeft() {
        return bbox.left;
    }

    public void setLeft(float f) {
        bbox.left = f;
    }

    public float getRight() {
        return bbox.right;
    }

    public float getTop() {
        return bbox.top;
    }

    public float getConfidence() {
        return confidence;
    }

    public float getWidth() {
        return bbox.right - bbox.left;
    }

    public float getHeight() {
        return bbox.bottom - bbox.top;
    }


    public static String List2Str(List<DetectionResult> detectionResults) {
        StringBuilder res = new StringBuilder();
        if (detectionResults == null) return res.toString();

//        float topSum = 0;
        float maxtop = 0f;
        float minTop = 0f;

        for (int i = 0; i < detectionResults.size(); i++) {
            String sn = detectionResults.get(i).className;
            float top = detectionResults.get(i).getTop();
            if (i == 0) {
                maxtop = top;
                minTop = top;

            } else {
                maxtop = Math.max(top, maxtop);
                minTop = Math.min(top, minTop);
            }


//            Log.d("List2Str", sn.toString());
//                x, y, w, h, left, top, right, bottom));
            if (sn.equals("10")) sn = "S";
            if (sn.equals("small_JOK")) sn = "G";
            if (sn.equals("big_JOK")) sn = "G";
            if ("G2AKQJS9876543".contains(sn)) {
                res.append(sn);
            }
        }

        float bt = (maxtop + minTop) / detectionResults.size();
        boolean is2Line = false;

        for (int i = 0; i < detectionResults.size(); i++) {
            float t = detectionResults.get(i).getTop();
            if (Math.abs(t - bt) > 0.005f) {
                is2Line = true;
            }
        }

        if (!is2Line) {
            return res.toString();
        } else {
            res = new StringBuilder();
            StringBuilder subres = getStringBuilder(detectionResults, bt, res);
            res.append(subres);
        }
        return res.toString();
    }

    private static @NonNull StringBuilder getStringBuilder(List<DetectionResult> detectionResults, float bt, StringBuilder res) {
        StringBuilder subres = new StringBuilder();
        for (int i = 0; i < detectionResults.size(); i++) {
            String sn = detectionResults.get(i).className;

            if (sn.equals("10")) sn = "S";
            if (sn.equals("small_JOK")) sn = "G";
            if (sn.equals("big_JOK")) sn = "G";
            if ("G2AKQJS9876543".contains(sn)) {
                if (detectionResults.get(i).getTop() > bt) {
                    res.append(sn);
                } else {
                    subres.append(sn);
                }
            }
        }
        return subres;
    }


    @Override
    public DetectionResult clone() {
        try {
            DetectionResult clone = (DetectionResult) super.clone();
            // TODO: copy mutable state here, so the clone can't change the internals of the original
            return clone;
        } catch (CloneNotSupportedException e) {
            throw new AssertionError();
        }
    }
}