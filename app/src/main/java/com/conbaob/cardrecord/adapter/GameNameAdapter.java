package com.conbaob.cardrecord.adapter;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.chad.library.adapter4.BaseQuickAdapter;
import com.chad.library.adapter4.viewholder.QuickViewHolder;
import com.conbaob.cardrecord.R;
import com.conbaob.cardrecord.beans.GameSetting;

import lombok.Getter;
import lombok.Setter;

public class GameNameAdapter extends BaseQuickAdapter<String, QuickViewHolder> {
    @Getter
    @Setter
    String select = "";
    GameSetting gameSetting;
    @Setter
    CleanNotice cn;

    public GameNameAdapter(GameSetting gameSetting) {
        this.gameSetting = gameSetting;
        setItems(gameSetting.getGameList());
        select = gameSetting.getGame();
    }

    @NonNull
    @Override
    protected QuickViewHolder onCreateViewHolder(@NonNull Context context, @NonNull ViewGroup viewGroup, int i) {
        return new QuickViewHolder(R.layout.a_main_rec_item, viewGroup);
    }

    @SuppressLint("NotifyDataSetChanged")
    @Override
    protected void onBindViewHolder(@NonNull QuickViewHolder quickViewHolder, @SuppressLint("RecyclerView") int i, @Nullable String s) {
        View v = quickViewHolder.getView(R.id.item_lay);
        v.setSelected(select.equals(s));
        TextView tv = quickViewHolder.getView(R.id.item_text);
        tv.setText(s);
        quickViewHolder.getView(R.id.item_x).setOnClickListener(v1 -> {
            remove(s);
            gameSetting.saveToSp(getContext());
            if (cn != null && gameSetting.getGameList().isEmpty()) {
                cn.cleanNotice();
            }
        });


    }

    @SuppressLint("NotifyDataSetChanged")
    public void refresh() {
        select = gameSetting.getGame();
        notifyDataSetChanged();
    }

    public interface CleanNotice {
        void cleanNotice();
    }

}