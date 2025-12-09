package com.conbaob.cardrecord.network;



import com.conbaob.cardrecord.beans.app.QsData;
import com.conbaob.cardrecord.beans.app.ServiceData;
import com.conbaob.cardrecord.beans.app.VipPrice;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import io.reactivex.Observable;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.http.Body;
import retrofit2.http.Field;
import retrofit2.http.FormUrlEncoded;
import retrofit2.http.GET;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.Part;
import retrofit2.http.PartMap;
import retrofit2.http.Path;
import retrofit2.http.Query;
import retrofit2.http.QueryMap;
import retrofit2.http.Url;

/**
 * @author Jay
 * @date 2019/7/17
 */
public interface Api {

    /**
     * BASE_URL
     */

//    String BASE_URL = "http://192.168.1.219:8080/";
    String BASE_URL =   "https://jipaiqi.congbaoba.cn/prod-api/";

    /**
     * 请求结果状态
     */
    int STATUS_OK = 200;


    @GET
    Observable<JsonResult> getData(@Url String url, @QueryMap HashMap<String, String> hashMap);

    @POST
    Observable<JsonResult> postData(@Url String url, @Body HashMap<String, String> hashMap);

    @Multipart
    @POST
    Observable<String> upLoad(@Url String url, @Part MultipartBody.Part part, @PartMap Map<String, RequestBody> files);


    /**
     * 获取手机验证码
     */
//    String GET_PHONE_LOGIN_CODE = "api/auth/getPhoneAuthCodetest"; //测试接口
    String GET_PHONE_LOGIN_CODE = "api/login/getPhoneAuthCode";
    /**
     * * 手机验证码登录
     */
    String PHONE_LOGIN = "api/login/phoneLogin";

    /**
     * * 微信登录
     */
    String WECHAT_LOGIN = "api/Login/wechatLogin";


    String BUY_VIP = "business/productVip";
    String BUY_VIP_ZFB = "api/alipay/buyVip";
    String GET_STS = "common/oss/getDirectPassSTS";

    String FEEDBACK = "business/feedback";

    String UPDATE_NICKNAME = "/business/userInfo";

    //    @GET("api/user/userInfo")
//    @POST("api/userinfo/getInfo")
//    Observable<JsonResult<Object>> getUser();
    @GET("business/userInfo")
    Observable<JsonResult<Object>> getUser();

    //查询客服列表
    @GET("business/supportStaff/list")
    Observable<JsonResult<ServiceData>> getSupportStaff();


    //查询帮助说明列表
    @GET("business/helptext/list")
    Observable<JsonResult<QsData>> getHelpText();


    ///agrText/selectByKey
    @GET("api/agrText/selectByKey")
    Observable<JsonResult<String>> gettext(@Query("textKey") String textKey);

    @GET("business/productVip/list")
    Observable<JsonResult<VipPrice>> getVipData();

    @POST("api/userAuth/cancelAccount")
    Observable<JsonResult<Object>> logoff();

}
