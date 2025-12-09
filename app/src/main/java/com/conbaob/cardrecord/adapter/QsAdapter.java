package com.conbaob.cardrecord.adapter;

import android.annotation.SuppressLint;
import android.content.Context;
import android.text.Html;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.chad.library.adapter4.BaseQuickAdapter;
import com.chad.library.adapter4.viewholder.QuickViewHolder;
import com.conbaob.cardrecord.R;
import com.conbaob.cardrecord.beans.GameSetting;
import com.conbaob.cardrecord.beans.app.QsData;

import lombok.Getter;
import lombok.Setter;

public class QsAdapter extends BaseQuickAdapter<QsData, QuickViewHolder> {
    @Getter
    @Setter
    String select = "";



    @NonNull
    @Override
    protected QuickViewHolder onCreateViewHolder(@NonNull Context context, @NonNull ViewGroup viewGroup, int i) {
        return new QuickViewHolder(R.layout.a_main_p_1_item, viewGroup);
    }

    @SuppressLint("NotifyDataSetChanged")
    @Override
    protected void onBindViewHolder(@NonNull QuickViewHolder quickViewHolder
            , @SuppressLint("RecyclerView") int i, @Nullable QsData s) {
        View v = quickViewHolder.getView(R.id.q_item_t_arr);
        v.setBackgroundResource(s.isOpen() ? R.mipmap.ic_arr_up : R.mipmap.ic_arr_down);


        TextView tv = quickViewHolder.getView(R.id.q_item_t_1);
        TextView tv2 = quickViewHolder.getView(R.id.q_item_t_2);

        tv.setText(s.getHelptextTitle());
        tv2.setText(Html.fromHtml(s.getHelptextContent()));
        tv2.setVisibility(s.isOpen()?View.VISIBLE:View.GONE);

        quickViewHolder.getView(R.id.q_item_lay).setOnClickListener(v1 -> {
            s.setOpen(!s.isOpen());
            notifyItemChanged(i);
        });


    }



}