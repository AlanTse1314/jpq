package com.conbaob.cardrecord.beans.orc;

import lombok.Data;

@Data
public class CropArea {
    float x;
    float y;
    float width;
    float height;

    public CropArea(float x, float y, float w, float h) {
        this.x = x;
        this.y = y;
        this.width = w;
        this.height = h;
    }


}
