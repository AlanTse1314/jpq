package com.conbaob.cardrecord.utils;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Log;
import android.webkit.MimeTypeMap;

import com.alibaba.sdk.android.oss.ClientException;
import com.alibaba.sdk.android.oss.OSSClient;
import com.alibaba.sdk.android.oss.ServiceException;
import com.alibaba.sdk.android.oss.callback.OSSCompletedCallback;
import com.alibaba.sdk.android.oss.common.auth.OSSCredentialProvider;
import com.alibaba.sdk.android.oss.common.auth.OSSStsTokenCredentialProvider;
import com.alibaba.sdk.android.oss.internal.OSSAsyncTask;
import com.alibaba.sdk.android.oss.model.ObjectMetadata;
import com.alibaba.sdk.android.oss.model.PutObjectRequest;
import com.alibaba.sdk.android.oss.model.PutObjectResult;
import com.conbaob.cardrecord.beans.app.User;
import com.conbaob.cardrecord.network.Api;
import com.conbaob.cardrecord.network.JsonResult;
import com.conbaob.cardrecord.network.RetrofitUtils;
import com.google.firebase.crashlytics.buildtools.reloc.org.apache.commons.io.FileUtils;
import com.google.gson.Gson;

import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;

import io.reactivex.Observer;
import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.disposables.Disposable;
import io.reactivex.schedulers.Schedulers;
import okhttp3.MediaType;
import okhttp3.RequestBody;

public class OssUtils {


    public static void sendImg(Context context, Uri uri, int type, OnSendSuccess onSendSuccess) {

        getSTS(type, o -> {
            File file = uriToFileApiQ(context, uri);
            if (!file.exists()) {
//                log.d("找不到该文件");
                return;
            }

            o= o.optJSONObject("credentials");

            String root = "";

            switch (type) {
                case 0:
                    root = "feedback";
                    break;
            }

            String endpoint = "https://oss-cn-beijing.aliyuncs.com";
            // 从STS服务获取的临时访问密钥（AccessKey ID和AccessKey Secret）。
            String accessKeyId = o.optString("accessKeyId");
            String accessKeySecret = o.optString("accessKeySecret");
            // 从STS服务获取的安全令牌（SecurityToken）。
            String securityToken = o.optString("securityToken");
            OSSCredentialProvider credentialProvider = new OSSStsTokenCredentialProvider(accessKeyId, accessKeySecret, securityToken);
            // 创建OSSClient实例。
            OSSClient oss = new OSSClient(context, endpoint, credentialProvider);

            long time = System.currentTimeMillis();
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy/MM/dd/");
            String lo = "prod/" + root + "/" + sdf.format(new Date(time)) + time + ".png";
            PutObjectRequest put = new PutObjectRequest("cb-jipaiqi", lo, uri);
            // 异步上传时可以设置进度回调。

//            String path = "https://shuiyinxiangji.oss-cn-beijing.aliyuncs.com/" + lo;
            String path = "https://cb-jipaiqi.oss-cn-beijing.aliyuncs.com/" + lo;
            ObjectMetadata metadata = new ObjectMetadata();
//            metadata.setContentType("application/json");


//            metadata.setContentType("application/octet-stream");
            put.setMetadata(metadata);
            put.setProgressCallback((request, currentSize, totalSize) -> {
//                    Log.d("PutObject", "currentSize: " + currentSize + " totalSize: " + totalSize);
            });


//            put.setCallbackParam(new HashMap<String, String>() {
//                {
//                    put("callbackUrl", "https://kxgsyxj.congbaoba.cn/prod-api/ossCallback");
//                    put("callbackBody", "filename=${object}&size=${size}&phone=${x:phone}&system=${x:system}&my_var=${x:my_var}&name=${x:name}&upload_type=${x:upload_type}");
//                    put("callbackBodyType", "application/json");
//                }
//            });
            User user = LoginUtils.refreshUser(context);

//            put.setCallbackVars(new HashMap<String, String>() {
//                {
//                    put("x:phone", "android");
//                    put("x:system", "YunOS5.0");
//                    put("my_var", user.getUserId() + "");
//
//                    switch (type) {
//                        case 0:
//                            put("x:upload_type", "avatar");//upload_type： shootingData（模版图片上传）， trademark（品牌图）,avatar(头像)
//                            put("my_var", user.getUserId() + "");
////                            put("name", user.getUserNumber() + "");
//                            break;
//
//                        case 1:
//                            put("x:upload_type", "trademark");
//                            put("x:my_var", user.getUserId() + "");
//                            put("x:name", imgName + "");
//                            break;
//
//                        case 2:
//                            put("upload_type", " shootingData");
//                            break;
//                    }
//
//                }
//            });

            OSSAsyncTask task = oss.asyncPutObject(put, new OSSCompletedCallback<PutObjectRequest, PutObjectResult>() {
                @Override
                public void onSuccess(PutObjectRequest request, PutObjectResult result) {
                    Log.d("PutObject", "UploadSuccess");
                    Log.d("ETag", result.getETag());
                    Log.d("RequestId", result.getRequestId());
                    onSendSuccess.onSuccess(path);
                }

                @Override
                public void onFailure(PutObjectRequest request, ClientException clientExcepion, ServiceException serviceException) {
                    // 请求异常。
                    if (clientExcepion != null) {
                        // 客户端异常，例如网络异常等。
                        clientExcepion.printStackTrace();
                    }
                    if (serviceException != null) {
                        // 服务端异常。
                        Log.e("ErrorCode", serviceException.getErrorCode());
                        Log.e("RequestId", serviceException.getRequestId());
                        Log.e("HostId", serviceException.getHostId());
                        Log.e("RawMessage", serviceException.getRawMessage());
                    }
                }
            });


        });
    }


    public interface OnSendSuccess {
        void onSuccess(String path);
    }

    public interface OnSendProgress {
        void onProgress(int i);
    }


    private static RequestBody toRequestBody(String value) {
        RequestBody requestBody = RequestBody.create(MediaType.parse("text/plain"), value);
        return requestBody;
    }

    public static void getSTS(int type, OnGetFinish onGetFinish) {
        HashMap<String, String> hashMap = new HashMap<>();
        switch (type) {
            case 0:
                hashMap.put("uploadType", "avatar");
                break;

            case 1:
                hashMap.put("uploadType", "trademark");
                break;

            case 3:
                hashMap.put("uploadType", " shootingData");
                break;
        }

        RetrofitUtils.getInstace()
                .getApiService()
                .getData(Api.GET_STS, hashMap)
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(new Observer<JsonResult>() {
                    @Override
                    public void onSubscribe(Disposable d) {


                    }

                    @Override
                    public void onNext(JsonResult jsonResult) {
                        try {
                            Gson gson = new Gson();
                            JSONObject jsonObject = new JSONObject(gson.toJson(jsonResult.getData()));
                            onGetFinish.onSuccess(jsonObject);

                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }

                    @Override
                    public void onError(Throwable e) {
                    }

                    @Override
                    public void onComplete() {
                    }
                });
    }


    interface OnGetFinish {
        void onSuccess(JSONObject object);
    }


    // 通过Uri获取真实路径
    public static File getFileFromUri(Context context, Uri uri) {
        String filePath = null;
        String[] filePathColumn = {MediaStore.Images.Media.DATA};

        Cursor cursor = context.getContentResolver().query(uri, filePathColumn, null, null, null);
        if (cursor != null) {
            cursor.moveToFirst();
            int columnIndex = cursor.getColumnIndex(filePathColumn[0]);
            filePath = cursor.getString(columnIndex);
            cursor.close();
        }

        return new File(filePath);
    }

    public static File uriToFileApiQ(Context context, Uri uri) {
        File file = null;
        if (uri == null) return file;
        //android10以上转换
        if (uri.getScheme().equals(ContentResolver.SCHEME_FILE)) {
            file = new File(uri.getPath());
        } else if (uri.getScheme().equals(ContentResolver.SCHEME_CONTENT)) {
            //把文件复制到沙盒目录
            ContentResolver contentResolver = context.getContentResolver();
            String displayName = System.currentTimeMillis() + Math.round((Math.random() + 1) * 1000)
                    + "." + MimeTypeMap.getSingleton().getExtensionFromMimeType(contentResolver.getType(uri));

//            注释掉的方法可以获取到原文件的文件名，但是比较耗时
//            Cursor cursor = contentResolver.query(uri, null, null, null, null);
//            if (cursor.moveToFirst()) {
//                String displayName = cursor.getString(cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME));}

            try {
                InputStream is = contentResolver.openInputStream(uri);
                File cache = new File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES).getAbsolutePath(), displayName);
                FileOutputStream fos = new FileOutputStream(cache);
//                Log.e("uriToFileApiQ","进入=");
//                FileUtils.copy(is, fos);//有的手机会崩溃
                FileUtils.copyInputStreamToFile(is, cache);
//                Log.e("uriToFileApiQ","来了=");
                file = cache;
                fos.close();
                is.close();
            } catch (IOException e) {
//                Log.e("uriToFileApiQ","报错="+e.getMessage());
                e.printStackTrace();
            }
        }


        return file;
    }


}
