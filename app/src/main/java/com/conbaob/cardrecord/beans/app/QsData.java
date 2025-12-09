package com.conbaob.cardrecord.beans.app;

import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@Data
public class QsData {
    private Object createBy;
    private String createTime;
    private Object updateBy;
    private String updateTime;
    private Object remark;
    private String delFlag;
    private int id;
    private String helptextTitle;
    private String helptextContent;


    boolean isOpen = false;
}
