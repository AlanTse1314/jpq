package com.conbaob.cardrecord.beans.ddz;

import com.conbaob.cardrecord.beans.orc.CropArea;
import com.conbaob.cardrecord.utils.CommonUtils;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import lombok.Data;

@Data

public class DDZSetting {
    List<CropArea> areaList = new ArrayList<>();
    String keyWord = "";
    String colors = "";

    private static Map<String, List<List<Float>>> map = new HashMap<>();

    private void setData(String keyWord, String colors, List<List<Float>> data) {
        try {
            this.keyWord = keyWord;
            this.colors = colors;
            areaList.clear();
            for (int i = 0; i < data.size(); i++) {
                areaList.add(new CropArea(data.get(i).get(0), data.get(i).get(1), data.get(i).get(2), data.get(i).get(3)));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }


    private static DDZSetting areaSetting = new DDZSetting();


    public static DDZSetting AreaSetting(String keyWord) {
        if (areaSetting != null && areaSetting.keyWord.equals(keyWord))
            return areaSetting;
        else {
            areaSetting = new DDZSetting();
            String color = "";
            if (map.isEmpty()) {
                String json = CommonUtils.getJsonFromAsset("ddz.json");

                try {
                    JSONArray jsonArray = new JSONArray(json);
                    for (int i = 0; i < jsonArray.length(); i++) {
                        String key = jsonArray.getJSONObject(i).optString("key");
                        color = jsonArray.getJSONObject(i).optString("colors");
                        List<List<Float>> tempLIst = new Gson().fromJson(jsonArray.getJSONObject(i).getJSONArray("data").toString(),
                                new TypeToken<List<List<Float>>>() {
                                }.getType());
                        map.put(key, tempLIst);
                    }
                } catch (JSONException e) {
                    e.printStackTrace();
                }
            }

            if (map.containsKey(keyWord)) {
                areaSetting.setData(keyWord, color, map.get(keyWord));
            } else {
                areaSetting.setData("default", color, map.get("default"));
            }
        }
        return areaSetting;
    }

}
