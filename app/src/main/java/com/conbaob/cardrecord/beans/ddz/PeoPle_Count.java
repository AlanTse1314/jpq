package com.conbaob.cardrecord.beans.ddz;

import android.graphics.Bitmap;

import com.conbaob.cardrecord.orc.BitmapCropHelper;

import lombok.Data;

@Data
public class PeoPle_Count {
    DDZSetting ddzSetting;
    Bitmap b_s;
    Bitmap b_x;
    Bitmap b_d;

    int recTimes = 0;

    public PeoPle_Count(String s) {
        this.ddzSetting = DDZSetting.AreaSetting(s);
    }

    public void cropBitmap(BitmapCropHelper bcHelper, Bitmap bitmap) {
        b_s = bcHelper.cropBitmapByPercent(bitmap, this.ddzSetting.getAreaList().get(0));
        b_s = bcHelper.toGrayscaleWithColorMatrix(b_s);
        if (ddzSetting.getAreaList().size() > 1) {
            b_x = bcHelper.cropBitmapByPercent(bitmap, this.ddzSetting.getAreaList().get(1));
            b_x = bcHelper.toGrayscaleWithColorMatrix(b_x);
        }
        if (ddzSetting.getAreaList().size() > 2) {
            b_d = bcHelper.cropBitmapByPercent(bitmap, this.ddzSetting.getAreaList().get(2));
            b_d = bcHelper.toGrayscaleWithColorMatrix(b_d);
        }

    }

}
