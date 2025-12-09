package com.conbaob.cardrecord.z_game_analyze;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import lombok.Data;

@Data
public abstract class BaseBean {
    protected Map<String, Integer> cardMap = new LinkedHashMap<>();
    protected Map<String, Integer> mineMap = new LinkedHashMap<>();
    protected Map<Integer, List<String>> cpMap = new HashMap<>();  //已出牌

    protected boolean hasCP = true; //是否有过出牌 判断是否需要重置
    protected int mineCount = 0;

    protected Map<Integer, Integer> cardCount = new HashMap<>(); //剩余出牌张数
    protected Map<Integer, Integer> expCount = new HashMap<>(); //期望出牌张数

    protected Map<Integer, List<String>> cpMap_temp = new HashMap<>(); //缓存牌值 两次识别相同再继续
    protected List<String> mineRecList = new ArrayList<>();

    public ResetBack resetBack;

    public abstract Map<Integer, String> getCPString();

    public interface ResetBack {
        void onReset();
    }

    public void reSet() {
        mineMap.clear();
        resetCardMap();
    }


    public abstract boolean setCount(String... s);

    public abstract void checkCount(int pos, int c);

    public abstract void updateMineCard(String s);

    public abstract void updateSXCard(int po, String s);

    public abstract void resetCardMap();

    public void resetCardMap(int i) {
        switch (i) {
            case 0: //pdk

                cardMap.clear();
                cardMap.put("G", 0);
                cardMap.put("2", 1);
                cardMap.put("A", 3);
                cardMap.put("K", 4);
                cardMap.put("Q", 4);
                cardMap.put("J", 4);
                cardMap.put("S", 4);
                cardMap.put("9", 4);
                cardMap.put("8", 4);
                cardMap.put("7", 4);
                cardMap.put("6", 4);
                cardMap.put("5", 4);
                cardMap.put("4", 4);
                cardMap.put("3", 4);
                cpMap.clear();  //已出牌
                cpMap.put(0, new ArrayList<>());
                cpMap.put(1, new ArrayList<>());
                cpMap.put(2, new ArrayList<>());
                mineCount = 0;

                if (resetBack != null) {
                    resetBack.onReset();
                }
                break;
            case 1: //1付牌
                cardMap.clear();
                cardMap.put("G", 2);
                cardMap.put("2", 4);
                cardMap.put("A", 4);
                cardMap.put("K", 4);
                cardMap.put("Q", 4);
                cardMap.put("J", 4);
                cardMap.put("S", 4);
                cardMap.put("9", 4);
                cardMap.put("8", 4);
                cardMap.put("7", 4);
                cardMap.put("6", 4);
                cardMap.put("5", 4);
                cardMap.put("4", 4);
                cardMap.put("3", 4);
                cpMap.clear();  //已出牌
                cpMap.put(0, new ArrayList<>());
                cpMap.put(1, new ArrayList<>());
                cpMap.put(2, new ArrayList<>());
                mineCount = 0;

                if (resetBack != null) {
                    resetBack.onReset();
                }
                break;
            case 2: //2付牌

                cardMap.clear();
                cardMap.put("G", 4);
                cardMap.put("2", 8);
                cardMap.put("A", 8);
                cardMap.put("K", 8);
                cardMap.put("Q", 8);
                cardMap.put("J", 8);
                cardMap.put("S", 8);
                cardMap.put("9", 8);
                cardMap.put("8", 8);
                cardMap.put("7", 8);
                cardMap.put("6", 8);
                cardMap.put("5", 8);
                cardMap.put("4", 8);
                cardMap.put("3", 8);
                cpMap.clear();  //已出牌
                cpMap.put(0, new ArrayList<>());
                cpMap.put(1, new ArrayList<>());
                cpMap.put(2, new ArrayList<>());
                cpMap.put(3, new ArrayList<>());
                mineCount = 0;

                if (resetBack != null) {
                    resetBack.onReset();
                }
                break;


        }


    }
}
