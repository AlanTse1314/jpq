package com.conbaob.cardrecord.z_game_analyze.ddz_3.base;

import com.conbaob.cardrecord.beans.orc.DetectionResult;

import lombok.Getter;

public abstract class DDZ_3_BASE_AREA {
    @Getter
    protected float deliverLine =0.6f;
    public abstract boolean isBottom(DetectionResult d);
   public abstract boolean isLeft(DetectionResult d);
   public abstract  boolean isRight(DetectionResult d);
    public abstract  boolean cpSize(DetectionResult d);
}
