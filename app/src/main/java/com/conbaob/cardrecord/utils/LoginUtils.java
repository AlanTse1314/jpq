package com.conbaob.cardrecord.utils;

import android.content.Context;
import android.os.Environment;

import com.conbaob.cardrecord.beans.app.User;
import com.conbaob.cardrecord.contants.Constant_SP;
import com.google.gson.Gson;

import java.io.File;

public class LoginUtils {
    static User user;
    public static User getUser(Context context) {
        if (user != null) return user;
        else return refreshUser(context);
    }


    public static User refreshUser(Context context) {
        User user1 = null;
        Gson gson = new Gson();
        String userStr = (String) SPUtils.get(context, Constant_SP.USERINFO, "");
        if (!userStr.isEmpty()) {
            user1 = gson.fromJson(userStr, User.class);
        }
        return user1;
    }



}
