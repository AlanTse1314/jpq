package com.conbaob.cardrecord.utils;

import android.content.Context;
import android.content.Intent;
import android.util.Log;

import org.json.JSONObject;

public class ShareUtil {
    public static void shareWXText(Context context,String s) {
        try {
            String text = s;
            Intent shareIntent = new Intent();
            shareIntent.setAction(Intent.ACTION_SEND);
            shareIntent.putExtra(Intent.EXTRA_TEXT, text);
            shareIntent.setType("text/plain");
            // 启动分享选择器
           context.startActivity(Intent.createChooser(shareIntent, "链接分享"));
        } catch (Exception e) {
            e.printStackTrace();
        }

    }


    public static void shareWXCard(JSONObject options) {
        try {
//            String pushUrl =  options.getString("pushUrl");
//            IWXAPI api = WXAPIFactory.createWXAPI(getActivity(), APP_ID, true);
//            // 将应用的appId注册到微信
//            api.registerApp(APP_ID);
//
//            //初始化一个 WXTextObject 对象，填写分享的文本内容
//            WXWebpageObject webpage = new WXWebpageObject();
//            webpage.webpageUrl = pushUrl;
//            Log.e("pushUrl "," : " + pushUrl);
//            WXMediaMessage msg = new WXMediaMessage(webpage);
//            msg.title = options.getString("title");
//            msg.description = options.getString("description");;                    // 特定情况下可能不展示
////            Bitmap thumbBmp = BitmapFactory.decodeResource( R.mipmap.logo_img);                    // 特定情况下可能不展示
////            try {
////                msg.thumbData = getMipmapAsByteArraySafe(getActivity(), R.mipmap.logo_img);
//            msg.thumbData =convertMipmapForWeChat(getActivity(), R.mipmap.logo_img, 32);
//            Log.e(" msg.thumbData ",  msg.thumbData.toString());
//
////            }catch (Exception e){}
//
//            //构造一个Req
//            SendMessageToWX.Req req = new SendMessageToWX.Req();
//            req.transaction = buildTransaction("webpage");
//            req.message = msg;
//            req.scene = SendMessageToWX.Req.WXSceneSession;
//            req.userOpenId = APP_ID;
//
////调用api接口，发送数据到微信
//            api.sendReq(req);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }


}
