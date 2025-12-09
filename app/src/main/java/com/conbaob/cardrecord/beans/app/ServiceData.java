package com.conbaob.cardrecord.beans.app;

import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@Data
public class ServiceData {
    private Object createBy;
    private String createTime;
    private Object updateBy;
    private Object updateTime;
    private Object remark;
    private String delFlag;
    private String id;
    private String contactWay;
    private String staffName;
    private String status;
}
