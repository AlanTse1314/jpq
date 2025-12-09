package com.conbaob.cardrecord.beans;

import android.content.Context;

import com.conbaob.cardrecord.utils.SPUtils;
import com.google.gson.Gson;

import java.util.ArrayList;
import java.util.List;

import lombok.Data;

@Data
public class GameSetting {
    List<String> gameList = new ArrayList<>();
    String game = "";
    int type = 0;  //0:ddz 1:pdk
    int kind = 0;
    int people = 1;
    int cardSet = 0;

    int appType = -1;//-1待确定  0 xcx  1 app

    boolean openLastCard = true;
    boolean openAutoRest = true;

    int loc =0;


    private static String GAME_SETTING_SP = "GAME_SETTING_SP";

    public void saveToSp(Context context) {
         appType = -1;
        Gson gson = new Gson();
        String json = gson.toJson(this);
        SPUtils.putSetting(context, GAME_SETTING_SP, json);
    }


    public void saveToSpWithAppType(Context context) {
        Gson gson = new Gson();
        String json = gson.toJson(this);
        SPUtils.putSetting(context, GAME_SETTING_SP, json);
    }

    public static GameSetting loadFromSP(Context context) {
        String json = (String) SPUtils.getSetting(context, GAME_SETTING_SP, "");
        if (json != null && !json.isEmpty()) {
            Gson gson = new Gson();
            GameSetting wm = gson.fromJson(json, GameSetting.class);
            return wm;
        } else {
            return new GameSetting();
        }
    }

    public String toJson() {
        Gson gson = new Gson();
        String json = gson.toJson(this);
        return json;
    }

    public static GameSetting getFromJsom(String json) {
        try {
            Gson gson = new Gson();
            GameSetting wm = gson.fromJson(json, GameSetting.class);
            return wm;
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }
}