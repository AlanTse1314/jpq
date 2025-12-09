package com.conbaob.cardrecord.activity.vip;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.chad.library.adapter4.BaseQuickAdapter;
import com.chad.library.adapter4.viewholder.QuickViewHolder;
import com.conbaob.cardrecord.R;
import com.conbaob.cardrecord.beans.app.VipPrice;

import java.text.DecimalFormat;
import java.util.List;

import lombok.Setter;

public class VipAdapter extends BaseQuickAdapter<VipPrice, QuickViewHolder> {


    private Context mContext;

    @Setter
    Integer selectPrice = 0;

    DecimalFormat df = new DecimalFormat("###,###,##0.##");


    public VipAdapter(Context mContext, List<VipPrice> data) {
        setItems(data);
        this.mContext = mContext;
    }


    @NonNull
    @Override
    protected QuickViewHolder onCreateViewHolder(@NonNull Context context, @NonNull ViewGroup viewGroup, int i) {
        return new QuickViewHolder(R.layout.a_vip_item, viewGroup);
    }

    @Override
    protected void onBindViewHolder(@NonNull QuickViewHolder helper, int i, @Nullable VipPrice info) {
        TextView t1 = helper.getView(R.id.a_v_1_1_1);
        TextView t2 = helper.getView(R.id.a_v_1_1_2_y);
        TextView t3 = helper.getView(R.id.a_v_1_1_2);
        TextView t4 = helper.getView(R.id.a_v_1_1_3);
        TextView t5 = helper.getView(R.id.a_v_1_1_4);
        TextView t6 = helper.getView(R.id.a_v_1_1_5);
        View bg1 = helper.findView(R.id.a_v_item_bg_s);
        View bg2 = helper.findView(R.id.a_v_item_bg_us);

        t1.setText(info.getVipName());
        t3.setText(df.format(info.getVipDiscountAmount() ));
        t4.setText("￥"+df.format(info.getVipAmount()) + "");
        t4.getPaint().setFlags(Paint. STRIKE_THRU_TEXT_FLAG); //中划线

        if (info.getVipTag() != null) {
            t5.setText(info.getVipTag());
            t6.setText(info.getVipTag());
            t5.setVisibility(View.VISIBLE);
            t6.setVisibility(View.VISIBLE);
        } else {
            t5.setVisibility(View.GONE);
            t6.setVisibility(View.GONE);
        }


        if (selectPrice == i) {
            bg1.setVisibility(View.VISIBLE);
            bg2.setVisibility(View.GONE);
            t1.setTextColor(Color.parseColor("#000000"));
            t2.setTextColor(Color.parseColor("#000000"));
            t3.setTextColor(Color.parseColor("#000000"));
            t4.setTextColor(Color.parseColor("#000000"));
        } else {

            bg1.setVisibility(View.GONE);
            bg2.setVisibility(View.VISIBLE);
            t1.setTextColor(Color.parseColor("#999999"));
            t2.setTextColor(Color.parseColor("#999999"));
            t3.setTextColor(Color.parseColor("#999999"));
            t4.setTextColor(Color.parseColor("#999999"));
        }
    }
}
