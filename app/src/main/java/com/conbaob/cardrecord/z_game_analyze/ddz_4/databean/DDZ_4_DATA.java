package com.conbaob.cardrecord.z_game_analyze.ddz_4.databean;

import com.conbaob.cardrecord.z_game_analyze.BaseBean;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class DDZ_4_DATA extends BaseBean {


    int defCount = 25;
    int defDZCount = 33;

    @Override
    public boolean setCount(String... s) {
        try {
            int is = Integer.valueOf(s[0]);
            int ix = Integer.valueOf(s[1]);
            int id = Integer.valueOf(s[2]);
            if (is >= defCount && ix >= defCount && id >= defCount && hasCP) {
                reSet();
                hasCP = false;
                cardCount.put(1, is);
                cardCount.put(2, ix);
                cardCount.put(3, id);
                expCount.put(1, 0);
                expCount.put(2, 0);
                expCount.put(3, 0);
            }
            if (is < defCount || ix < defCount|| id < defCount) {
                hasCP = true;
            }
            checkCount(1, is);
            checkCount(2, ix);
            checkCount(3, id);
            return true;
        } catch (Exception e) {
        }
        return false;
    }

    @Override
    public void checkCount(int pos, int c) {

        if (c == defDZCount) {
            cardCount.put(pos, c);
        }


        if (!cardCount.containsKey(pos)) {
            cardCount.put(pos, defCount);
        }


        if (c < cardCount.get(pos)) {
            int expSC = cardCount.get(pos) - c; //  期望出牌张数
            expCount.put(pos, expSC);
        }

    }

    @Override
    public void updateMineCard(String s) {
        if (s.isEmpty()) return;

        if (!mineRecList.contains(s)) { //判断出现两次识别结果相同再确认识别结果
            mineRecList.add(s);
            return;
        }

        if ((s.length() == defCount) && defCount == mineCount) {   //判断流局重启
            Map<String, Integer> tempMap = new LinkedHashMap<>();
            for (int i = 0; i < s.length(); i++) {
                String c = String.valueOf(s.charAt(i));
                if (tempMap.containsKey(c)) {
                    tempMap.put(c, tempMap.get(c) + 1);
                } else {
                    tempMap.put(c, 1);
                }
            }

            int difcount = 0;

            for (String k : tempMap.keySet()) {
                if (!mineMap.containsKey(k)) {
                    difcount++;
                } else if (mineMap.get(k) != tempMap.get(k)) {
                    difcount++;
                }
            }

            if (difcount > 4) {
                mineCount = 0;
            }


        }


        if ((s.length() == defCount || s.length() == defDZCount) && s.length() > mineCount) {
            mineMap.clear();
            for (int i = 0; i < s.length(); i++) {
                String c = String.valueOf(s.charAt(i));
                if (mineMap.containsKey(c)) {
                    mineMap.put(c, mineMap.get(c) + 1);
                } else {
                    mineMap.put(c, 1);
                }
            }
            resetCardMap();
            for (String c : mineMap.keySet()) {
                cardMap.put(c, cardMap.get(c) - mineMap.get(c));
            }

            mineCount = s.length();
            String lastCardStr = "";
        } else {
            int lastCount = 0;
            for (String k : mineMap.keySet()) {
                lastCount += mineMap.get(k);
            }

            if (lastCount > s.length()) {

                String cpS = "";
                try {

                    Map<String, Integer> tempMap = new LinkedHashMap<>();
                    Map<String, Integer> resMap = new LinkedHashMap<>();

                    for (int i = 0; i < s.length(); i++) {
                        String c = String.valueOf(s.charAt(i));
                        if (tempMap.containsKey(c)) {
                            tempMap.put(c, tempMap.get(c) + 1);
                        } else {
                            tempMap.put(c, 1);
                        }
                    }

                    int maxCount = 0;

                    for (String k : mineMap.keySet()) {
                        int countK = 0;
                        if (!tempMap.containsKey(k)) {
                            countK = mineMap.get(k);
                        } else if (tempMap.containsKey(k)) {
                            countK = mineMap.get(k) - tempMap.get(k);
                        }
                        if (countK > maxCount) maxCount = countK;
                        if (countK != 0) {
                            resMap.put(k, countK);
                        }
                    }

                    for (int i = maxCount; i > 0; i--) {
                        for (String k : resMap.keySet()) {
                            if (resMap.get(k) == i) {
                                for (int j = 0; j < i; j++) {
                                    cpS += k;
                                }
                            }
                        }
                    }

                    List<String> ts;
                    if (cpMap.containsKey(0)) {
                        ts = cpMap.get(0);
                    } else ts = new ArrayList<>();

                    ts.add(cpS);

                    cpMap.put(0, ts);
                    mineMap.clear();
                    mineMap.putAll(tempMap);

                } catch (Exception e) {
                    e.printStackTrace();
                }


            }


        }
    }


    @Override
    public void updateSXCard(int po, String s) {
        if (s.isEmpty()) return;
        int exp = 0;
        if (expCount.containsKey(po)) {
            exp = expCount.get(po);
        }

        if (exp == 0) return; //如果牌数没有减少 就没有出牌

        if (s.length() > exp) return;

        if (cpMap.containsKey(po) && s.length() > 1) {
            List<String> ts = cpMap.get(po);
            if (!ts.isEmpty()) {
                String sss = ts.get(ts.size() - 1);
                if (sss.equals(s)) return;
            }
        }


        Map<String, Integer> tempMap = new LinkedHashMap<>();
        for (int i = 0; i < s.length(); i++) {
            String c = String.valueOf(s.charAt(i));
            if (tempMap.containsKey(c)) {
                tempMap.put(c, tempMap.get(c) + 1);
            } else {
                tempMap.put(c, 1);
            }
        }


        for (String c : tempMap.keySet()) {
            int cc = tempMap.get(c);
            if (cardMap == null) return;
            if (!cardMap.containsKey(c)) return;
            int i = cardMap.get(c) - cc;
            if (i < 0) {  //todo: i<0说明已有重复扣除，计数出现错误
                return;
//                i = 0;
            }
        }

        for (String c : tempMap.keySet()) {
            cardMap.put(c, cardMap.get(c) - tempMap.get(c));
        }

        List<String> ts = new ArrayList<>();
        if (cpMap.containsKey(po)) {
            ts.addAll(cpMap.get(po));
        }

        cardCount.put(po, cardCount.get(po) - s.length());
        expCount.put(po, 0);
        ts.add(s);
        cpMap.put(po, ts);

    }

    @Override
    public void resetCardMap() {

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
        String lastCardStr = "";
        if (resetBack != null) {
            resetBack.onReset();
        }
    }

    @Override
    public Map<Integer, String> getCPString() {
        Map<Integer, String> resMap = new HashMap<>();

        String res = "";
        for (int pos = 0; pos < cpMap.size(); pos++) {
            String sss = "";
            try {
                for (int i = 0; i < getCpMap().get(pos).size(); i++) {
                    sss += getCpMap().get(pos).get(i).replaceAll("\n", "") + "·";
                }
            } catch (Exception e) {
                e.printStackTrace();
            }

            resMap.put(pos, sss);

        }

        return resMap;

    }

}
