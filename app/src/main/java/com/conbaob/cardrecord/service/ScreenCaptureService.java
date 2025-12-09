package com.conbaob.cardrecord.service;

import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ServiceInfo;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.Display;
import android.view.WindowManager;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import com.conbaob.cardrecord.R;
import com.conbaob.cardrecord.activity.MainActivity;
import com.conbaob.cardrecord.beans.GameSetting;
import com.conbaob.cardrecord.flow_window.FlowWindowHelper;
import com.conbaob.cardrecord.utils.SPUtils;
import com.conbaob.cardrecord.z_game_analyze.BaseAnalyzer;

import java.nio.ByteBuffer;

public class ScreenCaptureService extends Service {
    private MediaProjection mMediaProjection;
    private VirtualDisplay mVirtualDisplay;
    private ImageReader mImageReader;

    // 屏幕参数
    private int mScreenWidth;
    private int mScreenHeight;
    private int mScreenDensity;
    private static final String CHANNEL_ID = "ScreecreateNotificationChannelnCaptureChannel";
    private static final int NOTIFICATION_ID = 1;
    private static long TIME_DELAY = 1200;
    private long lastTimeStamp = 0l;
    Handler handler = new Handler();
    Context context = this;

    boolean isRuning = false;

    BaseAnalyzer analyzer; //图片处理器 ，屏幕录制获取到的所有图片放这里面

    private BroadcastReceiver stopReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if ("ACTION_STOP_MEDIA_PROJECTION".equals(intent.getAction())) {
                ScreenCaptureService.this.stopSelf();
            }
        }
    };


    @Override
    public void onCreate() {
        super.onCreate();
        IntentFilter filter = new IntentFilter("ACTION_STOP_MEDIA_PROJECTION");
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Android 13 (API 33) 及以上
            registerReceiver(stopReceiver, filter, RECEIVER_EXPORTED);
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // Android 12 (API 31-32)
            registerReceiver(stopReceiver, filter, Context.RECEIVER_EXPORTED);
        } else {
            // Android 11 及以下
            registerReceiver(stopReceiver, filter);
        }
    }


    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(NOTIFICATION_ID, createNotification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);
            } else {
                startForeground(NOTIFICATION_ID, createNotification());
            }

            int resultCode = intent.getIntExtra("resultCode", -1);
            Intent data = intent.getParcelableExtra("data");

            if (resultCode != Activity.RESULT_OK || data == null) {
                Log.e("onStartCommand", "stopSelf");
                stopSelf();
                return START_NOT_STICKY;
            }

            Log.e("onStartCommand", "startScreenCapture");
            startScreenCapture(resultCode, data);


            FlowWindowHelper helper = FlowWindowHelper.getInstance(this);
            helper.showFlowWindow();

            SPUtils.put(context, "isRUN", true);
            Intent stopIntent = new Intent("ACTION_UPDATE_STATUS_3355");
            sendBroadcast(stopIntent);
        }
        return START_STICKY;
    }

    private void startScreenCapture(int resultCode, Intent data) {
        Log.e("startScreenCapture", "startScreenCapture");

        // 1. 获取屏幕参数
        WindowManager windowManager = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
        Display display = windowManager.getDefaultDisplay();
        DisplayMetrics metrics = new DisplayMetrics();
        display.getMetrics(metrics);

        mScreenDensity = metrics.densityDpi;
        mScreenWidth = metrics.widthPixels;
        mScreenHeight = metrics.heightPixels;

        // 可以降低分辨率以提高性能
        int captureWidth = mScreenHeight;  // 降低到一半分辨率
        int captureHeight = mScreenWidth;

        // 2. 获取 MediaProjection 实例
        MediaProjectionManager projectionManager =
                (MediaProjectionManager) getSystemService(Context.MEDIA_PROJECTION_SERVICE);
        mMediaProjection = projectionManager.getMediaProjection(resultCode, data);

        // 3. 创建 ImageReader - 这是获取图片的关键！
        mImageReader = ImageReader.newInstance(
                captureWidth,
                captureHeight,
                PixelFormat.RGBA_8888,  // 格式：RGBA 8888，适合转换为Bitmap
                2                       // 最大图像数量，建议2-3个
        );

        // 4. 设置图像可用监听器 - 当有新帧时会回调
        mImageReader.setOnImageAvailableListener(reader -> {
            // 这个方法是获取图片的核心！
//            Log.e("MediaProjection", " mImageReader.setOnImageAvailableListener");

                processImage(reader);
//                SPUtils.put(context, "save", false);

        }, null); // 第二个参数是Handler，传null使用默认


        // 关键步骤：注册回调监听
        if (mMediaProjection != null) {
            mMediaProjection.registerCallback(new MediaProjection.Callback() {
                @Override
                public void onStop() {
                    super.onStop();
                    // 当投影停止时，清理资源
                    stopSelf();
                    Log.e("MediaProjection", "MediaProjection was stopped by the system or user.");
                }
            }, null); // 第二个参数可以传入自定义的Handler，传null则使用主线程Handler
        }

        mVirtualDisplay = mMediaProjection.createVirtualDisplay(
                "ScreenCapture",
                captureWidth, captureHeight, mScreenDensity,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                mImageReader.getSurface(), null, null);
        // 6. 启动前台服务
//        startForeground(createNotificationId(), createNotification());

        Toast.makeText(this, "屏幕捕获已开始", Toast.LENGTH_SHORT).show();
    }


    /**
     * 处理从ImageReader获取的图像
     */
    private void processImage(ImageReader reader) {


        long t = System.currentTimeMillis();

        if (t - lastTimeStamp < TIME_DELAY) {

            Image skippedImage = reader.acquireLatestImage();
            if (skippedImage != null) {
                skippedImage.close();
            }
            return;
        }
        lastTimeStamp = t;

//        Log.e("processImage", "processImage  " + lastTimeStamp);

        Image image = null;
        try {
            // 获取最新的图像（会丢弃旧的图像）
            image = reader.acquireLatestImage();
            if (image == null) {
//                Log.e("processImage", "processImage  image == null");
                return;
            }

            // 获取图像的Planes（对于RGBA_8888格式，通常只有一个plane）
            Image.Plane[] planes = image.getPlanes();
            if (planes.length > 0) {
//                Log.e("processImage", "processImage  f (planes.length > 0) {");
                Image.Plane plane = planes[0];
                ByteBuffer buffer = plane.getBuffer();

                // 获取图像参数
                int pixelStride = plane.getPixelStride();
                int rowStride = plane.getRowStride();
                int rowPadding = rowStride - pixelStride * mScreenWidth;

                // 将Image转换为Bitmap
                Bitmap bitmap = imageToBitmap(image, plane);

                if (bitmap != null) {
//                    Log.e("processImage", "processImage  bitmap != null");
                    // 在这里处理Bitmap：可以传递给OCR引擎、保存、显示等
                    processBitmapForOCR(bitmap);
                } else {
//                    Log.e("processImage", "processImage  bitmap == null");
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            // 非常重要：必须关闭图像，否则会耗尽资源
            if (image != null) {
                image.close();
            }
        }
    }

    /**
     * 将Image转换为Bitmap的高效方法
     */
    private Bitmap imageToBitmap(Image image, Image.Plane plane) {
        ByteBuffer buffer = plane.getBuffer();
        int width = image.getWidth();
        int height = image.getHeight();
        int pixelStride = plane.getPixelStride();
        int rowStride = plane.getRowStride();
        int rowPadding = rowStride - pixelStride * width;

        // 创建Bitmap
        Bitmap bitmap = Bitmap.createBitmap(width + rowPadding / pixelStride, height, Bitmap.Config.ARGB_8888);
        bitmap.copyPixelsFromBuffer(buffer);

        // 如果存在行填充，需要裁剪掉多余的部分
        if (rowPadding > 0) {
            bitmap = Bitmap.createBitmap(bitmap, 0, 0, width, height);
        }

        return bitmap;
    }

    /**
     * 处理Bitmap用于OCR识别
     */
    private void processBitmapForOCR(Bitmap bitmap) {
//        Log.e("processImage", "processBitmapForOCR  bitmap == null");
//        String tag = "APP_TX";
        GameSetting gameSetting = GameSetting.loadFromSP(context);

        String tag_1 = "DEFAULT_";
        String tag = "3";
        String rs = "ddz_3";
//        if (gameSetting.getGame().contains("欢乐") || gameSetting.getGame().contains("腾讯")) {
//            tag_1 = "TX_";
//        } else
//            if (gameSetting.getGame().contains("途游")) {
//            tag_1 = "TY_";
//        }

        switch (gameSetting.getType()) {
            case 0:
                switch (gameSetting.getPeople()) {
                    case 0:
                        rs = "ddz_2";
                        tag = "2";
                        break;
                    case 2:
                        rs = "ddz_4";
//                        if (gameSetting.getGame().contains("欢乐") || gameSetting.getGame().contains("腾讯")) {
//                            switch (gameSetting.getAppType()) {
//                                case -1:
//                                    tag = "4_TEST";
//                                    break;
//                                case 0:
//                                    tag = "4_XCX";
//                                    break;
//                                case 1:
//                                    tag = "4_APP";
//                                    break;
//                            }
//                            break;
//                        } else

                    {
                        tag = "4";
                    }
                }
                break;
            case 1:
                tag = "PDK";
                rs = "pdk";
                break;
        }


        if (analyzer == null || !analyzer.getTag().equals(tag)) {
            try {
                // 获取类名为"com.example.MyClass"的Class对象
                String name = "com.conbaob.cardrecord.z_game_analyze." + rs + "." + tag_1 + tag + "_Analyzer";
                Log.d("processBitmapForOCR", "name :" + name);
                Class<?> myClass = Class.forName(name);
                // 使用Class对象创建对象实例
                Object instance = myClass.newInstance();
                if (instance instanceof BaseAnalyzer) {
                    analyzer = (BaseAnalyzer) instance;
                    analyzer.setContext(context);
                    analyzer.init();
                    analyzer.setTag(tag);
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        if (analyzer != null) {
            analyzer.dealBitmap(context, bitmap);
        }


    }

    // 在非UI线程中更新UI的辅助方法
    private void runOnUiThread(Runnable action) {
        new Handler(Looper.getMainLooper()).post(action);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        stopScreenCapture();
        if (analyzer != null) {
            analyzer.onDestroy();
            analyzer = null;
        }
        SPUtils.put(context, "isRUN", false);
        Intent stopIntent = new Intent("ACTION_UPDATE_STATUS_3355");
        sendBroadcast(stopIntent);
        FlowWindowHelper flowWindowHelper = FlowWindowHelper.getInstance(context);
        flowWindowHelper.hideAll();

        if (stopReceiver != null) {
            unregisterReceiver(stopReceiver);
        }
    }


    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void stopScreenCapture() {
        if (mVirtualDisplay != null) {
            mVirtualDisplay.release();
            mVirtualDisplay = null;
        }
        if (mMediaProjection != null) {
            mMediaProjection.stop();
            mMediaProjection = null;
        }
        if (mImageReader != null) {
            mImageReader.close();
            mImageReader = null;
        }
        stopForeground(true);
    }

    // 其他辅助方法（createNotification等）与之前相同...
    private int createNotificationId() {
        // 返回一个固定的、在你的应用内唯一的整数值
        // 通常使用一个常量或者R.string中的资源ID
        return 1; // 或者 return R.string.notification_id;
        // 更健壮的做法是使用随机数或时间戳，避免与其他通知冲突
        // return (int) System.currentTimeMillis();
    }

    private Notification createNotification() {
        // 通知渠道ID和名称（用户可以在系统设置中看到这个渠道名称）
        String channelId = "screen_capture_channel";
        String channelName = "屏幕录制服务";

        // 1. 创建通知渠道（对于Android O及以上版本）
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    channelId,
                    channelName,
                    NotificationManager.IMPORTANCE_LOW // 重要性级别：低，不会发出声音
            );
            channel.setDescription("用于持续进行屏幕录制和OCR识别");
            channel.setShowBadge(false); // 不在应用图标上显示角标

            NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }

        // 2. 创建点击通知后打开的Intent（通常打开应用的主Activity）
        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        // 3. 构建通知
        return new NotificationCompat.Builder(this, channelId)
                .setContentTitle("屏幕OCR识别中") // 通知标题
                .setContentText("正在实时识别屏幕内容...") // 通知内容
                .setSmallIcon(R.mipmap.ic_launcher) // 小图标（必须设置）
//                .setColor(ContextCompat.getColor(this, R.color.notification_color)) // 小图标颜色
                .setContentIntent(pendingIntent) // 点击通知后的行为
                .setPriority(NotificationCompat.PRIORITY_LOW) // 优先级
                .setOngoing(true) // 设置为持续通知，用户无法手动清除
                .setAutoCancel(false) // 点击后不自动清除
                .setWhen(System.currentTimeMillis()) // 设置时间
                // 可选：添加停止录制的操作按钮
//                .addAction(R.drawable.ic_stop, "停止", createStopActionPendingIntent())
                .build();
    }


}