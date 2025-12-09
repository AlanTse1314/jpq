package com.conbaob.cardrecord.z_game_analyze.ddz_3.area;

import com.conbaob.cardrecord.beans.orc.DetectionResult;
import com.conbaob.cardrecord.z_game_analyze.ddz_3.base.DDZ_3_BASE_AREA;

public class HX_3_AREA extends DDZ_3_BASE_AREA {

    {
        deliverLine = 0.5f;

    }


    @Override
    public boolean isBottom(DetectionResult d) {
        return d.bbox.right < 0.9;
    }

    @Override
    public boolean isLeft(DetectionResult d) {
        return d.bbox.left > 0.14 && d.bbox.left < 0.5 && d.bbox.top > 0.22 && d.bbox.top < 0.4;
    }

    @Override
    public boolean isRight(DetectionResult d) {
        return d.bbox.left > 0.5 && d.bbox.left < 0.85 && d.bbox.top > 0.22 && d.bbox.top < 0.4;
    }
    @Override
    public boolean cpSize(DetectionResult d) {
        float width = d.bbox.right - d.bbox.left;
        return width > 0.012 && width < 0.04;
    }
}
