package com.conbaob.cardrecord.flow_window;

import static android.content.Context.WINDOW_SERVICE;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.Build;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TableRow;
import android.widget.TextView;

import com.conbaob.cardrecord.R;
import com.conbaob.cardrecord.beans.GameSetting;
import com.conbaob.cardrecord.utils.SPUtils;
import com.conbaob.cardrecord.z_game_analyze.BaseBean;

import java.util.Map;

import lombok.Getter;

public class FlowWindowHelper {
    private Context context;

    private FlowWindowHelper(Context context) {
        this.context = context;
    }

    private static FlowWindowHelper helper;

    public static FlowWindowHelper getInstance(Context context) {
        if (helper == null) {
            helper = new FlowWindowHelper(context);
        }
        return helper;
    }

    private WindowManager windowManager;
    @Getter
    private View floatView;

    @Getter
    private View floatView_log;
    private WindowManager.LayoutParams params;

    long timeClick = 0l;

    public void initFlowWindow() {
        try {
            if (floatView == null) {
                floatView = LayoutInflater.from(context).inflate(R.layout.flow_window, null);
                int type;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
                    type = WindowManager.LayoutParams.TYPE_PHONE;
                } else {
                    type = WindowManager.LayoutParams.TYPE_TOAST;
                }
                windowManager = (WindowManager) context.getSystemService(WINDOW_SERVICE);
                params = new WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT, type, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
                // 初始位置
                params.gravity = Gravity.START | Gravity.TOP;
                params.x = 0;
                params.y = 0;

                floatView.setOnTouchListener(new View.OnTouchListener() {
                    private int lastX, lastY;
                    private float startX, startY;

                    @Override
                    public boolean onTouch(View v, MotionEvent event) {
                        switch (event.getAction()) {
                            case MotionEvent.ACTION_DOWN:
                                lastX = (int) event.getRawX();
                                lastY = (int) event.getRawY();
                                startX = event.getX();
                                startY = event.getY();
                                return true;
                            case MotionEvent.ACTION_MOVE:
                                params.x += (int) (event.getRawX() - lastX);
                                params.y += (int) (event.getRawY() - lastY);
                                windowManager.updateViewLayout(floatView, params);
                                lastX = (int) event.getRawX();
                                lastY = (int) event.getRawY();
                                return true;
                            case MotionEvent.ACTION_UP:
                                // 吸附逻辑
                                // ...
                                return true;
                        }
                        return false;
                    }
                });
                windowManager.addView(floatView, params);
//                floatView.findViewById(R.id.flow_card).setVisibility(View.GONE);

//                floatView.findViewById(R.id.f_w_t_hide).setOnClickListener(v -> {
//                    View c = floatView.findViewById(R.id.f_w_t_content);
//                    if (c.getVisibility() == View.VISIBLE) {
//                        c.setVisibility(View.GONE);
//                        c.setBackgroundResource(R.mipmap.f_w_show);
//                    } else {
//                        c.setVisibility(View.VISIBLE);
//                        c.setBackgroundResource(R.mipmap.f_w_hide);
//                    }
//                });
                floatView.findViewById(R.id.f_w_t_hide).setOnTouchListener(new View.OnTouchListener() {
                    private int lastX, lastY;
                    private float startX, startY;
                    long t = 0l;

                    @Override
                    public boolean onTouch(View v, MotionEvent event) {
                        switch (event.getAction()) {
                            case MotionEvent.ACTION_DOWN:
                                lastX = (int) event.getRawX();
                                lastY = (int) event.getRawY();
                                startX = event.getX();
                                startY = event.getY();
                                t = System.currentTimeMillis();
                                return true;
                            case MotionEvent.ACTION_MOVE:
                                params.x += (int) (event.getRawX() - lastX);
                                params.y += (int) (event.getRawY() - lastY);
                                windowManager.updateViewLayout(floatView, params);
                                lastX = (int) event.getRawX();
                                lastY = (int) event.getRawY();
                                return true;
                            case MotionEvent.ACTION_UP:
                                // 吸附逻辑
                                // ...
                                if (System.currentTimeMillis() - t < 800) {
                                    View c = floatView.findViewById(R.id.f_w_t_content);
                                    if (c.getVisibility() == View.VISIBLE) {
                                        c.setVisibility(View.GONE);
                                        v.setBackgroundResource(R.mipmap.f_w_show);
                                    } else {
                                        c.setVisibility(View.VISIBLE);
                                        v.setBackgroundResource(R.mipmap.f_w_hide);
                                    }
                                }

                                return true;
                        }
                        return false;
                    }
                });
                TextView ck = floatView.findViewById(R.id.f_w_t_save);
//                ck.setChecked((boolean) SPUtils.get(context, "save", false));
//                ck.setOnCheckedChangeListener((buttonView, isChecked) -> {
//                    SPUtils.put(context, "save", true);
//                });
                ck.setOnClickListener(v -> {
                    SPUtils.put(context, "save", true);
                });

            } else {
                floatView.setVisibility(View.VISIBLE);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

    }


    public void initLogFlowWindow() {
        try {

            if (floatView_log == null) {
                floatView_log = LayoutInflater.from(context).inflate(R.layout.flow_window_log, null);
                int type;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
                    type = WindowManager.LayoutParams.TYPE_PHONE;
                } else {
                    type = WindowManager.LayoutParams.TYPE_TOAST;
                }
                windowManager = (WindowManager) context.getSystemService(WINDOW_SERVICE);
                WindowManager.LayoutParams params = new WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT, type, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
                // 初始位置
                params.gravity = Gravity.START | Gravity.TOP;
                params.x = 0;
                params.y = 500;

                floatView_log.setOnTouchListener(new View.OnTouchListener() {
                    private int lastX, lastY;
                    private float startX, startY;

                    @Override
                    public boolean onTouch(View v, MotionEvent event) {
                        switch (event.getAction()) {
                            case MotionEvent.ACTION_DOWN:
                                lastX = (int) event.getRawX();
                                lastY = (int) event.getRawY();
                                startX = event.getX();
                                startY = event.getY();
                                return true;
                            case MotionEvent.ACTION_MOVE:
                                params.x += (int) (event.getRawX() - lastX);
                                params.y += (int) (event.getRawY() - lastY);
                                windowManager.updateViewLayout(floatView_log, params);
                                lastX = (int) event.getRawX();
                                lastY = (int) event.getRawY();
                                return true;
                            case MotionEvent.ACTION_UP:
                                // 吸附逻辑
                                // ...
                                return true;
                        }
                        return false;
                    }
                });
                windowManager.addView(floatView_log, params);
//                floatView_log.findViewById(R.id.flow_card).setVisibility(View.GONE);


            } else {
                floatView_log.setVisibility(View.VISIBLE);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

    }

    public void showFlowWindow() {
        try {

            initFlowWindow();
            floatView.findViewById(R.id.f_w_notice).setVisibility(View.VISIBLE);
//            initTableRow();
//            GameSetting gameSetting = GameSetting.loadFromSP(context);
            initCpView(0);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void changeData(String s) {
        try {
            if (floatView_log == null) {
                initLogFlowWindow();
            }
            ((TextView) floatView_log.findViewById(R.id.f_w_t_1)).setText(s);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void changeData(Bitmap s) {
//        try {
//            if (floatView_log == null) {
//                initLogFlowWindow();
//            }
//            ImageView iv = floatView_log.findViewById(R.id.f_w_i_1);
//            Glide.with(context).load(s).into(iv);
//
//        } catch (Exception e) {
//            e.printStackTrace();
//        }
    }


    public void changeData(BaseBean data) {
        try {
            if (floatView == null) {
                initFlowWindow();
            }
            floatView.findViewById(R.id.f_w_notice).setVisibility(View.GONE);
            initTableRow();
            TableRow row2 = floatView.findViewById(R.id.f_w_row_2);
            GameSetting gameSetting = GameSetting.loadFromSP(context);
            int i = 0;
            for (String k : data.getCardMap().keySet()) {
                int c = data.getCardMap().get(k);
                ((TextView) row2.getChildAt(i)).setText(c + "");
                String cs = "#ffffff";
                if (c == 0) {
                    cs = "#666666";
                }
                if (k.equals("G") && c >= 2 && gameSetting.getPeople() != 2) {
                    cs = "#FF9B00";
                }

                if (c >= 4) {
                    cs = "#FF9B00";
                }
                ((TextView) row2.getChildAt(i)).setTextColor(Color.parseColor(cs));
                i++;
            }
            LinearLayout layout = floatView.findViewById(R.id.f_w_t_content_2);
            initCpView(Math.max(2, gameSetting.getPeople() + 2));
            Map<Integer, String> resMap = data.getCPString();
            setCPView(layout.getChildAt(0), 1, resMap.get(1));
            setCPView(layout.getChildAt(1), 0, resMap.get(0));
            setCPView(layout.getChildAt(2), 2, resMap.get(2));
            setCPView(layout.getChildAt(3), 3, resMap.get(3));

        } catch (Exception e) {
            e.printStackTrace();
        }
    }


    public void initTableRow() {
        if (floatView == null) {
            initFlowWindow();
        }
        TableRow row1 = floatView.findViewById(R.id.f_w_row_1);
        TableRow row2 = floatView.findViewById(R.id.f_w_row_2);
        if (row1.getChildCount() < 14 || row2.getChildCount() < 14) {
            row1.removeAllViews();
            row2.removeAllViews();
            String s = "王2AKQJS9876543";
            GameSetting gs = GameSetting.loadFromSP(context);

            for (int i = 0; i < 14; i++) {
                LayoutInflater inflater = LayoutInflater.from(context);
                TextView t = (TextView) inflater.inflate(R.layout.flow_window_item_text_top, null);
                t.setId(View.generateViewId());
                String name = s.charAt(i) + "";
                if (name.equals("S")) {
                    name = "10";
                }
                t.setText(name);
                row1.addView(t);


                TextView t1 = (TextView) inflater.inflate(R.layout.flow_window_item_text, null);
                t1.setId(View.generateViewId());
                if (i == 0) {
                    t1.setText(gs.getPeople() == 2 ? "4" : "2");
                } else {
                    t1.setText(gs.getPeople() == 2 ? "8" : "4");
                }
                row2.addView(t1);
            }
        }
    }

    private void initCpView(int count) {
        LinearLayout layout = floatView.findViewById(R.id.f_w_t_content_2);
        if (layout.getChildCount() != count) {
            layout.removeAllViews();

            for (int i = 0; i < count; i++) {
                LayoutInflater inflater = LayoutInflater.from(context);
                View t = inflater.inflate(R.layout.flow_window_item_cp, null);
                t.setId(View.generateViewId());
                layout.addView(t);
                TextView t1 = t.findViewById(R.id.fl_cp_t_1);
                switch (i) {
                    case 0:
                        t1.setText("我");
                        break;
                    case 1:
                        t1.setText("上");
                        break;
                    case 2:
                        t1.setText("下");
                        break;
                    case 3:
                        t1.setText("对");
                        break;
                }
            }

        }
    }


    private void setCPView(View v, int pos, String s) {


        try {
            TextView t1 = v.findViewById(R.id.fl_cp_t_1);
            TextView t2 = v.findViewById(R.id.fl_cp_t_2);
            switch (pos) {
                case 0:
                    t1.setText("我");
                    break;
                case 1:
                    t1.setText("上");
                    break;
                case 2:
                    t1.setText("下");
                    break;
                case 3:
                    t1.setText("对");
                    break;
            }

            t2.setText(s.replaceAll("G", "王").replaceAll("S", "10"));

        } catch (Exception e) {
        }
    }


    public void hideAll() {
        if (floatView != null) {
            floatView.setVisibility(View.GONE);
        }
    }

}
