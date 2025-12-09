package com.conbaob.cardrecord.network;


import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.widget.Toast;

import androidx.annotation.NonNull;

import com.conbaob.cardrecord.base.App;
import com.conbaob.cardrecord.utils.CommonUtils;
import com.conbaob.cardrecord.utils.SPUtils;

import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.util.concurrent.TimeUnit;

import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import retrofit2.Retrofit;
import retrofit2.adapter.rxjava2.RxJava2CallAdapterFactory;
import retrofit2.converter.gson.GsonConverterFactory;

public class RetrofitUtils {
    private Retrofit mRetrofit;
    private static volatile RetrofitUtils mInstace;
    public static String FROM = Build.MANUFACTURER.toLowerCase();

    public static final String AUTHORIZATION = "AUTHORIZATION_";


    public static RetrofitUtils getInstace() {
        if (mInstace == null) {
            synchronized (RetrofitUtils.class) {
                if (mInstace == null) {
                    mInstace = new RetrofitUtils();
                }
            }
        }
        return mInstace;
    }


    private RetrofitUtils() {
        initRetrofit();
    }


    /**
     * 初始化必要对象和参数
     */
    private void initRetrofit() {
        // 初始化okhttp
        OkHttpClient client = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(50, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
//                .sslSocketFactory(MySSLSocketClient.getSSLSocketFactory())
//                .hostnameVerifier(MySSLSocketClient.getHostnameVerifier())
//                .addInterceptor(new LoggingInterceptor())
                .addInterceptor(new Interceptor() {
                    @NonNull
                    @Override
                    public Response intercept(@NonNull Chain chain) throws IOException {
                        Request original = chain.request();
                        String auth_string = String.valueOf(SPUtils.get(App.getInstance(), AUTHORIZATION, ""));
                        Request.Builder requestBuilder = original.newBuilder()
                                .method(original.method(), original.body());

                        if (!auth_string.isEmpty()) {
                            requestBuilder.header("Authorization", auth_string);
                        }
                        String OAID = CommonUtils.getOAID(App.getInstance());
                        if (OAID == null || OAID.isEmpty()) {

                        } else {
                            requestBuilder.header("imei", OAID);
                        }
                        requestBuilder.header("device", "Android");
                        requestBuilder.header("terminal", FROM);
                        requestBuilder.header("version", getVersionsName());
                        requestBuilder.header("appPackage", getPackageNameName());
                        Request request = requestBuilder.build();
                        return chain.proceed(request);

                    }
                })
                .build();

        // 初始化Retrofit
        mRetrofit = new Retrofit.Builder()
                .addCallAdapterFactory(RxJava2CallAdapterFactory.create())
                .addConverterFactory(GsonConverterFactory.create())
                .client(client)
                .baseUrl(Api.BASE_URL)
                .build();
    }


    public String getVersionsName() {
        String versionName = null;
        try {
            Context context = App.getInstance();
            versionName = context.getPackageManager().getPackageInfo(
                    context.getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException e) {
            e.printStackTrace();
        }
        return versionName;
    }

    public String getPackageNameName() {
        String versionName = null;
        try {
            Context context = App.getInstance();
            versionName = context.getPackageManager().getPackageInfo(
                    context.getPackageName(), 0).packageName;

        } catch (PackageManager.NameNotFoundException e) {
            e.printStackTrace();
        }
        return versionName;
    }

    /**
     * 响应错误提示
     *
     * @param e
     * @param msg
     */
    public static void showConnError(Exception e, @Nullable String msg) {
        msg = msg == null ? "" : msg;
        if (e instanceof SocketTimeoutException) {
//            ToastUtils.showToast(msg + "连接超时");
            Toast.makeText(App.getInstance(), msg + "连接超时", Toast.LENGTH_SHORT).show();
        } else if (e instanceof ConnectException) {
//            ToastUtils.showToast(msg + "连接异常");
            Toast.makeText(App.getInstance(), msg + "连接异常", Toast.LENGTH_SHORT).show();
        } else {
//            ToastUtils.showToast(msg + (e == null ? "" : e.getMessage()));
            Toast.makeText(App.getInstance(), msg + (e == null ? "" : e.getMessage()), Toast.LENGTH_SHORT).show();
        }

    }

    /**
     * 创建API
     */
    public <T> T getApiService(Class<T> clazz) {
        return mRetrofit.create(clazz);
    }

    public Api getApiService() {
        return mRetrofit.create(Api.class);
    }


}
