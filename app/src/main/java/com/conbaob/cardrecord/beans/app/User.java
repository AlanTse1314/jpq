package com.conbaob.cardrecord.beans.app;

import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@Data
public class User {

    private int id;
    private String userId;
    private String userShowId;
    private String avatar;
    private String nickName;
    private String phonenumber;
    private String email;
    private String vipExpirationTime;
    private String vipExpirationDate;
    private boolean isVip;
    private int vipRemainingDays;
    private int lastBuyVipId;
    private String vipDiscountAmount;
    private String vipName;
    private String vipAmount;
    private int vipMonthNum;
    private String status;
    private String loginType;
    private String applyOpenid;
    private String createTime;
    private String updateTime;
    private String remark;
}
