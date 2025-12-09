package com.conbaob.cardrecord.utils;

import android.app.Activity;

import com.conbaob.cardrecord.beans.app.ServiceData;
import com.conbaob.cardrecord.dialog.EditDialog;
import com.conbaob.cardrecord.dialog.NoticeDialog;
import com.conbaob.cardrecord.dialog.ServiceDialog;

import java.util.List;

public class DialogUtil {

    private NoticeDialog noticeDialog;

    private EditDialog editDialog;

    private ServiceDialog serviceDialog;

    public  interface CallBackS {
        void callBack(String s);
    }

    public void showNoticeDialog(Activity context) {
        if (noticeDialog == null) {
            noticeDialog = new NoticeDialog();
            noticeDialog.setOnSubmitClickListener(new NoticeDialog.OnSubmitClickListener() {
                @Override
                public void onSubmit() {
                }

                @Override
                public void onCancel() {
                    context.finish();
                }
            });
        }
        noticeDialog.show(context.getFragmentManager(), "noticeDialog");
    }


    public void showEditDialog(Activity context, CallBackS callBackS) {
        if (editDialog == null) {
            editDialog = new EditDialog();
            editDialog.setOnSubmitClickListener(callBackS::callBack);
        }
        editDialog.show(context.getFragmentManager(), "editDialog");
    }

    public void showServiceDialog(Activity context, List<ServiceData> data) {
        if (serviceDialog == null) {
            serviceDialog = new ServiceDialog();
        }
        serviceDialog.setData(data);
        serviceDialog.show(context.getFragmentManager(), "serviceDialog");
    }

}
