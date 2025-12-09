package com.conbaob.cardrecord.orc;

import android.content.ContentValues;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Log;

import com.conbaob.cardrecord.beans.orc.CropArea;

import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

public class BitmapCropHelper {

    private static String TAG = "BitmapCropHelper";
    private Context context;

    private BitmapCropHelper(Context context) {
        this.context = context;
    }

    private static BitmapCropHelper helper;


    public static BitmapCropHelper getInstance(Context context) {
        if (helper == null) {
            helper = new BitmapCropHelper(context);
        }
        return helper;
    }


    public Bitmap cropBitmap(Bitmap sourceBitmap, int x, int y, int width, int height) {
        if (sourceBitmap == null) {
            return null;
        }

        // 检查裁剪区域是否超出原图范围
        if (x < 0) x = 0;
        if (y < 0) y = 0;
        if (x + width > sourceBitmap.getWidth()) {
            width = sourceBitmap.getWidth() - x;
        }
        if (y + height > sourceBitmap.getHeight()) {
            height = sourceBitmap.getHeight() - y;
        }

        try {
            return Bitmap.createBitmap(sourceBitmap, x, y, width, height);
        } catch (IllegalArgumentException e) {
            Log.e("BitmapCrop", "裁剪参数错误: " + e.getMessage());
            return null;
        }
    }

    public Bitmap cropBitmapByPercent(Bitmap sourceBitmap,  CropArea ca) {
        if (ca == null) return null;

        return cropBitmapByPercent(sourceBitmap,ca.getX(), ca.getY(), ca.getWidth(), ca.getHeight());
    }


    public Bitmap cropBitmapByPercent(Bitmap sourceBitmap,  float xf, float yf, float widthf, float heightf) {
        if (sourceBitmap == null) {
            return null;
        }
        int x = (int) (sourceBitmap.getWidth() * Math.min(1f, xf));
        int y = (int) (sourceBitmap.getHeight() * Math.min(1f, yf));
        int width = (int) (sourceBitmap.getWidth() * Math.min(1f - xf, widthf));
        int height = (int) (sourceBitmap.getHeight() * Math.min(1f - yf, heightf));
        // 检查裁剪区域是否超出原图范围
        if (x < 0) x = 0;
        if (y < 0) y = 0;
        if (x + width > sourceBitmap.getWidth()) {
            width = sourceBitmap.getWidth() - x;
        }
        if (y + height > sourceBitmap.getHeight()) {
            height = sourceBitmap.getHeight() - y;
        }

        try {
            Bitmap cropped = Bitmap.createBitmap(sourceBitmap, x, y, width, height);

//            Bitmap compatibleBitmap = cropped.copy(Bitmap.Config.ARGB_8888, false);
//            return cropped;
//            return  toGrayscaleWithColorMatrix(cropped);
            return cropped;
//            return filterColorsInRange(cropped, color, 10);

        } catch (IllegalArgumentException e) {
            Log.e("BitmapCrop", "裁剪参数错误: " + e.getMessage());
            return null;
        }
    }


    public static Bitmap rotateBitmap90(Bitmap original) {
        if (original == null) return null;

        try {
            Matrix matrix = new Matrix();
            matrix.postRotate(90); // 旋转90度

            // 创建旋转后的Bitmap
            Bitmap rotatedBitmap = Bitmap.createBitmap(original, 0, 0,
                    original.getWidth(), original.getHeight(), matrix, true);

            return rotatedBitmap;

        } catch (Exception e) {
            Log.e("ROTATE", "Matrix旋转失败", e);
            return null;
        }
    }


    public static Bitmap toGrayscale(Bitmap bmpOriginal) {
        // 获取图片的长宽
        int width, height;
        height = bmpOriginal.getHeight();
        width = bmpOriginal.getWidth();

        // 创建同大小的ARGB_8888位图
        Bitmap bmpGrayscale = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmpGrayscale);
        Paint paint = new Paint();
        ColorMatrix  colorMatrix = new ColorMatrix();
        colorMatrix.setSaturation(0); // 设置饱和度为0即为灰度图
        ColorMatrixColorFilter filter = new ColorMatrixColorFilter(colorMatrix);
        paint.setColorFilter(filter);
        c.drawBitmap(bmpOriginal, 0, 0, paint);
        return bmpGrayscale;
    }

    public Bitmap toGrayscaleWithColorMatrix(Bitmap original) {
        return toGrayscaleWithColorMatrix(original, 200); // 默认阈值为128
    }

    public Bitmap toGrayscaleWithColorMatrix(Bitmap original, int threshold) {
        if (original == null) return null;

        try {
            Bitmap grayscaleBitmap = Bitmap.createBitmap(original.getWidth(), original.getHeight(), Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(grayscaleBitmap);
            Paint paint = new Paint();

            // 创建灰度 ColorMatrix
            ColorMatrix colorMatrix = new ColorMatrix();
            colorMatrix.setSaturation(0); // 0 表示完全灰度

            ColorMatrixColorFilter filter = new ColorMatrixColorFilter(colorMatrix);
            paint.setColorFilter(filter);
            canvas.drawBitmap(original, 0, 0, paint);

            // 添加颜色筛选：将蓝色或绿色突出的像素置为白色
            Bitmap colorFilteredBitmap = filterBlueGreenDominant(grayscaleBitmap);
            if (colorFilteredBitmap != grayscaleBitmap) {
                grayscaleBitmap.recycle();
                grayscaleBitmap = colorFilteredBitmap;
            }

            // 二值化处理
            Bitmap binaryBitmap = binarizeBitmap(grayscaleBitmap, threshold);
            // 如果不是同一个bitmap，回收灰度bitmap
            if (binaryBitmap != grayscaleBitmap) {
                grayscaleBitmap.recycle();
            }
            return binaryBitmap;

        } catch (Exception e) {
            Log.e("GRAYSCALE", "ColorMatrix转换失败", e);
            return null;
        }
    }

    /**
     * 将灰度图二值化
     *
     * @param grayscaleBitmap 灰度位图
     * @param threshold       阈值 (0-255)
     * @return 二值化位图
     */
    private Bitmap binarizeBitmap(Bitmap grayscaleBitmap, int threshold) {
        if (grayscaleBitmap == null) return null;

        try {
            int width = grayscaleBitmap.getWidth();
            int height = grayscaleBitmap.getHeight();

            Bitmap binaryBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);

            // 获取所有像素
            int[] pixels = new int[width * height];
            grayscaleBitmap.getPixels(pixels, 0, width, 0, 0, width, height);

            // 处理每个像素
            for (int i = 0; i < pixels.length; i++) {
                int pixel = pixels[i];

                // 获取RGB值
                int r = (pixel >> 16) & 0xff;
                int g = (pixel >> 8) & 0xff;
                int b = pixel & 0xff;

                // 计算灰度值（由于已经是灰度图，RGB值相等，取任一即可）
                int gray = r; // 或者使用 (r + g + b) / 3

                // 根据阈值进行二值化
                int binaryValue = (gray > threshold) ? 255 : 0;

                // 设置二值化后的像素（黑白）
                int binaryPixel = 0xff000000 | (binaryValue << 16) | (binaryValue << 8) | binaryValue;
                pixels[i] = binaryPixel;
            }

            // 将处理后的像素设置到位图中
            binaryBitmap.setPixels(pixels, 0, width, 0, 0, width, height);

            return binaryBitmap;

        } catch (Exception e) {
            Log.e("BINARIZE", "二值化处理失败", e);
            return grayscaleBitmap; // 失败时返回原灰度图
        }
    }


    private Bitmap filterBlueGreenDominant(Bitmap bitmap) {
        if (bitmap == null) return null;

        try {
            int width = bitmap.getWidth();
            int height = bitmap.getHeight();

            Bitmap filteredBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);

            // 获取所有像素
            int[] pixels = new int[width * height];
            bitmap.getPixels(pixels, 0, width, 0, 0, width, height);

            // 处理每个像素
            for (int i = 0; i < pixels.length; i++) {
                int pixel = pixels[i];

                // 获取RGB值
                int a = (pixel >> 24) & 0xff; // Alpha通道
                int r = (pixel >> 16) & 0xff;
                int g = (pixel >> 8) & 0xff;
                int b = pixel & 0xff;

                // 检查蓝色是否突出：b比r和g都大30以上
                boolean isBlueDominant = (b - r > 30) && (b - g > 30);

                // 检查绿色是否突出：g比r和b都大30以上
                boolean isGreenDominant = (g - r > 30) && (g - b > 30);

                // 如果蓝色或绿色突出，将该像素置为白色
                if (isBlueDominant || isGreenDominant) {
                    pixels[i] = 0xff000000 | (255 << 16) | (255 << 8) | 255; // 白色
                }
                // 否则保持原像素值不变
            }

            // 将处理后的像素设置到位图中
            filteredBitmap.setPixels(pixels, 0, width, 0, 0, width, height);

            return filteredBitmap;

        } catch (Exception e) {
            Log.e("COLOR_FILTER", "颜色过滤处理失败", e);
            return bitmap; // 失败时返回原图
        }
    }


    public Bitmap filterColorsInRange(Bitmap original, String colorRanges, int tolerance) {
        if (original == null || colorRanges == null || colorRanges.isEmpty()) {
            return null;
        }

        try {
            // 解析输入的颜色字符串
            List<Integer> targetColors = parseColorRanges(colorRanges);
            if (targetColors.isEmpty()) {
                return createWhiteBitmap(original.getWidth(), original.getHeight());
            }

            int width = original.getWidth();
            int height = original.getHeight();

            Bitmap resultBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            int[] pixels = new int[width * height];

            // 获取所有像素
            original.getPixels(pixels, 0, width, 0, 0, width, height);

            // 处理每个像素
            for (int i = 0; i < pixels.length; i++) {
                int pixel = pixels[i];

                // 检查像素是否在目标颜色范围内
                if (isColorInRange(pixel, targetColors, tolerance)) {
                    // 在范围内：置为黑色
                    pixels[i] = 0xFF000000;
                } else {
                    // 不在范围内：置为白色
                    pixels[i] = 0xFFFFFFFF;
                }
            }

            resultBitmap.setPixels(pixels, 0, width, 0, 0, width, height);
            return resultBitmap;

        } catch (Exception e) {
            Log.e("COLOR_FILTER", "颜色过滤处理失败", e);
            return null;
        }
    }

    /**
     * 解析颜色范围字符串
     *
     * @param colorRanges 逗号分隔的颜色字符串，如 "#334433,#556688"
     * @return 颜色值列表
     */
    private List<Integer> parseColorRanges(String colorRanges) {
        List<Integer> colors = new ArrayList<>();

        try {
            String[] colorArray = colorRanges.split(",");
            for (String colorStr : colorArray) {
                colorStr = colorStr.trim();
                if (!colorStr.isEmpty()) {
                    int color = Color.parseColor(colorStr);
                    colors.add(color);
                }
            }
        } catch (Exception e) {
            Log.e("COLOR_PARSE", "颜色解析失败: " + colorRanges, e);
        }

        return colors;
    }

    /**
     * 检查像素颜色是否在目标颜色范围内
     *
     * @param pixel        待检查的像素
     * @param targetColors 目标颜色列表
     * @param tolerance    容差范围 (0-255)
     * @return 是否在范围内
     */
    private boolean isColorInRange(int pixel, List<Integer> targetColors, int tolerance) {
        int r = (pixel >> 16) & 0xff;
        int g = (pixel >> 8) & 0xff;
        int b = pixel & 0xff;


        for (int targetColor : targetColors) {
            int targetR = (targetColor >> 16) & 0xff;
            int targetG = (targetColor >> 8) & 0xff;
            int targetB = targetColor & 0xff;

            // 计算RGB分量的差值
            int deltaR = Math.abs(r - targetR);
            int deltaG = Math.abs(g - targetG);
            int deltaB = Math.abs(b - targetB);

            // 如果所有分量都在容差范围内，则认为匹配
            if (deltaR <= tolerance && deltaG <= tolerance && deltaB <= tolerance) {
//                if (isColorInGradientRGB(pixel, targetColor, Color.parseColor("#EBEBEB"), 0.1f)) {
                return true;
//                }
            }
        }

        return false;
    }


    public static boolean isColorInGradientRGB(int testColor, int color1, int color2, float tolerance) {
        // 提取RGB分量
        int tr = (testColor >> 16) & 0xff;
        int tg = (testColor >> 8) & 0xff;
        int tb = testColor & 0xff;

        int r1 = (color1 >> 16) & 0xff;
        int g1 = (color1 >> 8) & 0xff;
        int b1 = color1 & 0xff;

        int r2 = (color2 >> 16) & 0xff;
        int g2 = (color2 >> 8) & 0xff;
        int b2 = color2 & 0xff;

        // 计算可能的进度值（分别计算RGB通道）
        float progressR = calculateProgress(tr, r1, r2);
        float progressG = calculateProgress(tg, g1, g2);
        float progressB = calculateProgress(tb, b1, b2);

        // 如果RGB通道的进度值相近（在容差范围内），则认为在渐变中
        float avgProgress = (progressR + progressG + progressB) / 3;

        return Math.abs(progressR - avgProgress) <= tolerance &&
                Math.abs(progressG - avgProgress) <= tolerance &&
                Math.abs(progressB - avgProgress) <= tolerance &&
                avgProgress >= -tolerance && avgProgress <= 1 + tolerance;
    }

    private static float calculateProgress(int value, int start, int end) {
        if (start == end) {
            return value == start ? 0.5f : Float.MAX_VALUE; // 特殊处理相等情况
        }
        return (float) (value - start) / (end - start);
    }


    /**
     * 创建全白的Bitmap
     */
    private Bitmap createWhiteBitmap(int width, int height) {
        Bitmap whiteBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        whiteBitmap.eraseColor(0xFFFFFFFF);
        return whiteBitmap;
    }



}
