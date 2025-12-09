package com.conbaob.cardrecord.adapter;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.bumptech.glide.Glide;
import com.chad.library.adapter4.BaseQuickAdapter;
import com.chad.library.adapter4.viewholder.QuickViewHolder;
import com.conbaob.cardrecord.R;

import lombok.Getter;
import lombok.Setter;

public class ImageAdapter extends BaseQuickAdapter<String, QuickViewHolder> {
    @Getter
    @Setter
    String select = "";


    @NonNull
    @Override
    protected QuickViewHolder onCreateViewHolder(@NonNull Context context, @NonNull ViewGroup viewGroup, int i) {
        return new QuickViewHolder(R.layout.a_feedback_img_item, viewGroup);
    }

    @SuppressLint("NotifyDataSetChanged")
    @Override
    protected void onBindViewHolder(@NonNull QuickViewHolder quickViewHolder
            , @SuppressLint("RecyclerView") int i, @Nullable String s) {
        ImageView iv = quickViewHolder.getView(R.id.a_fb_img);
        View xV = quickViewHolder.getView(R.id.a_fb_x);

        if (s.isEmpty()) {
            iv.setImageResource(R.mipmap.ic_img_add);
            xV.setVisibility(View.GONE);


        } else {
            Glide.with(iv).load(s).into(iv);
            xV.setVisibility(View.VISIBLE);
            xV.setOnClickListener(v -> {
                remove(s);
                if (getItemCount() <= 2 && !getItem(0).isEmpty()) {
                    add(0, "");
                }

                if (onDelete != null) {
                    onDelete.onDelete();
                }
            });
        }
    }

    @Setter
    OnDelete onDelete;

  public   interface OnDelete {
        void onDelete();
    }

}