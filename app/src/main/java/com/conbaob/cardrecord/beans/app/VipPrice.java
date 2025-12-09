package com.conbaob.cardrecord.beans.app;

import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@Data
public class VipPrice {

    private String createBy;
    private String createTime;
    private String updateBy;
    private String updateTime;
    private String remark;
    private String delFlag;
    private int id;
    private String vipName;
    private double vipAmount;
    private String buyStatus;
    private int monthNum;
    private String vipTagStatus;
    private String vipTag;
    private String limitBuyStatus;
    private int limitBuyNum;
    private String applePayKey;
    private int sort;
    private float vipDiscountAmount;
}
