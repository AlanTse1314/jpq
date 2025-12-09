package com.conbaob.cardrecord.network;

import android.os.Parcel;
import android.os.Parcelable;

import java.util.HashMap;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author Jay
 * @date 2019/5/10
 */
@NoArgsConstructor
@Data
public class JsonParams implements Parcelable {


    private HashMap<String, String> mHashMap;


    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeSerializable(this.mHashMap);
    }

    protected JsonParams(Parcel in) {
        this.mHashMap = (HashMap<String, String>) in.readSerializable();
    }

    public static final Creator<JsonParams> CREATOR = new Creator<JsonParams>() {
        @Override
        public JsonParams createFromParcel(Parcel source) {
            return new JsonParams(source);
        }

        @Override
        public JsonParams[] newArray(int size) {
            return new JsonParams[size];
        }
    };
}
