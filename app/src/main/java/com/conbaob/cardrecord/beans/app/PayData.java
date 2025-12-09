package com.conbaob.cardrecord.beans.app;

import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@NoArgsConstructor
@Data
@Getter
@Setter
public class PayData {

    private String appid;
    private String partnerid;
    private String prepayid;
    private String package1;
    private String noncestr;
    private String timestamp;
    private String sign;
}
