package com.conbaob.cardrecord.z_game_analyze.ddz_3.databean;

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
public class DDZ_3_DEFAULT_DATA extends BaseBean {

    int defCount = 17;
    int defDZCount = 20;

    @Override
    public boolean setCount(String... s) {
        return false;
    }

    @Override
    public void checkCount(int pos, int c) {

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
        int lastCount = 0;
        for (String k : mineMap.keySet()) {
            lastCount += mineMap.get(k);
        }


        if (((s.length() == defCount || s.length() == defDZCount) && s.length() > mineCount)
                || (s.length() == defCount && s.length() > lastCount)) {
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
        if (s == null || s.isEmpty()) {
//            cpMap_temp.remove(po);
            return;
        }
        List<String> tempList = new ArrayList();
        if (cpMap_temp.containsKey(po)) { //判断出现两次识别结果相同再确认识别结果
            tempList = cpMap_temp.get(po);
        }

        if (!tempList.contains(s)) {
            tempList.add(s);
            cpMap_temp.put(po, tempList);
            return;
        }
        cpMap_temp.remove(po);

        if (cpMap.containsKey(po)) {
            List<String> ts = cpMap.get(po);
            if (ts != null && !ts.isEmpty()) {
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
        ts.add(s);
        cpMap.put(po, ts);
    }

    @Override
    public void resetCardMap() {
        resetCardMap(1);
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
//
//                if (cpMap_temp.containsKey(pos)) {
//                    List<String> temps = cpMap_temp.get(pos);
//                    if (!(temps != null && temps.isEmpty())) {
//                        String ssss = temps.get(temps.size() - 1);
//                        if (!ssss.isEmpty()) {
//                            sss += ssss;
//                        }
//                    }
//                }

            } catch (Exception e) {
                e.printStackTrace();
            }

            resMap.put(pos, sss);

        }

        return resMap;

    }

}
