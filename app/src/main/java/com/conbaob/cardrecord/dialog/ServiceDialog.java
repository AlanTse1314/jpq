package com.conbaob.cardrecord.dialog;


import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.app.Dialog;
import android.app.DialogFragment;
import android.app.FragmentManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.chad.library.adapter4.BaseQuickAdapter;
import com.chad.library.adapter4.viewholder.QuickViewHolder;
import com.conbaob.cardrecord.R;
import com.conbaob.cardrecord.activity.MainActivity;
import com.conbaob.cardrecord.beans.app.ServiceData;
import com.conbaob.cardrecord.contants.Constant_SP;
import com.conbaob.cardrecord.network.JsonResult;
import com.conbaob.cardrecord.network.RetrofitUtils;
import com.conbaob.cardrecord.utils.LoginUtils;
import com.conbaob.cardrecord.utils.SPUtils;
import com.conbaob.cardrecord.utils.ToastUtils;
import com.google.gson.Gson;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import io.reactivex.Observer;
import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.disposables.Disposable;
import io.reactivex.schedulers.Schedulers;
import lombok.Setter;


/**
 * Created by Jack on 2017/2/17.
 */

public class ServiceDialog extends DialogFragment {

    private String mDialogTitle;
    AlertDialog dialog;
    View rootView;
    ItemAdapter adapter;

    List<ServiceData> list = new ArrayList<>();

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {

        if (dialog == null) {
            LayoutInflater inflater = getActivity().getLayoutInflater();
            rootView = inflater.inflate(R.layout.d_service, null);

            RecyclerView recyclerView = rootView.findViewById(R.id.d_service_rec);
            recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
            adapter = new ItemAdapter();
            adapter.setItems(list);
            recyclerView.setAdapter(adapter);


            dialog = new AlertDialog.Builder(getActivity())
                    .setTitle(mDialogTitle)
                    .setView(rootView)
                    .setCancelable(false)
                    .create();


            Window window = dialog.getWindow();
            if (window != null) {
                // 设置全屏窗口的属性
                window.setBackgroundDrawableResource(android.R.color.transparent);
            }
            getData();
        }
        return dialog;
    }

    @SuppressLint("NotifyDataSetChanged")
    public void setData(List<ServiceData> list_) {
        if (adapter != null) {
            list.clear();
            list.addAll(list_);
            adapter.notifyDataSetChanged();
        }
    }


    public void getData(){
        RetrofitUtils.getInstace()
                .getApiService()
                .getSupportStaff()
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(new Observer<JsonResult<ServiceData>>() {
                    @Override
                    public void onSubscribe(Disposable d) {
                    }

                    @Override
                    public void onNext(JsonResult<ServiceData> jsonResult) {
                        try {
                          List<ServiceData> dataList =jsonResult.getRows();
                          setData(dataList);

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


    @Override
    public void show(FragmentManager manager, String tag) {
        if (manager.findFragmentByTag(tag) == null) {
            super.show(manager, tag);
        }
    }


    public class ItemAdapter extends BaseQuickAdapter<ServiceData, QuickViewHolder> {


        @NonNull
        @Override
        protected QuickViewHolder onCreateViewHolder(@NonNull Context context, @NonNull ViewGroup viewGroup, int i) {
            return new QuickViewHolder(R.layout.d_service_item, viewGroup);
        }

        @SuppressLint("NotifyDataSetChanged")
        @Override
        protected void onBindViewHolder(@NonNull QuickViewHolder quickViewHolder, @SuppressLint("RecyclerView") int i, @Nullable ServiceData s) {

            TextView textView = quickViewHolder.getView(R.id.item_text);
            textView.setText("客服微信："+s.getStaffName());

            quickViewHolder.getView(R.id.item_copy).setOnClickListener(v -> {
                ClipboardManager clipboard = (ClipboardManager) getContext().getSystemService(Context.CLIPBOARD_SERVICE);
                ClipData clip = ClipData.newPlainText("label", s.getContactWay());
                clipboard.setPrimaryClip(clip);
                ToastUtils.showToast("已复制");
            });

        }


    }


}