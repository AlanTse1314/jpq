package com.conbaob.cardrecord.z_game_analyze.ddz_3;

import android.util.ArrayMap;

import com.conbaob.cardrecord.z_game_analyze.BaseBean;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ResultCorrector_DD3_CP {

    // 特殊字符映射
    private static final Map<String, String> SPECIAL_MAPPING = new HashMap<>();

    static {
        SPECIAL_MAPPING.put("big_JOK", "G");
        SPECIAL_MAPPING.put("10", "S");
        SPECIAL_MAPPING.put("small_JOK", "G"); // show_car 默认视为 big_JOK
    }

    // 扑克牌字符优先级顺序
    private static final List<String> CARD_ORDER = Arrays.asList(
            "G", "2", "A", "K", "Q", "J", "S", "9", "8", "7", "6", "5", "4", "3"
    );

    // 常见混淆对（用于容错处理）
    private static final Map<String, String> CONFUSION_PAIRS = new HashMap<>();

    static {
        CONFUSION_PAIRS.put("7", "2");
        CONFUSION_PAIRS.put("8", "3");
        CONFUSION_PAIRS.put("G", "7");
    }

    // 最大数量限制
    private static final Map<String, Integer> MAX_COUNTS = new HashMap<>();

    static {
        MAX_COUNTS.put("G", 4);
        for (String card : CARD_ORDER) {
            if (!card.equals("G")) {
                MAX_COUNTS.put(card, 8);
            }
        }
    }

    public static String correctResults(String resS, BaseBean data) {
        if (resS == null || resS.isEmpty()) {
            return "";
        }

        resS = expDeal(resS, data);


        List<CheckChar> checkCharList = new ArrayList<>();
        for (int i = 0; i < resS.length(); i++) {
//            DetectionResult yoloDet = yoloResults.get(i);
            CheckChar cc = new CheckChar(i, resS.charAt(i));
            checkCharList.add(cc);
        }

        String finalResult = dealErrorPoint(checkCharList);
        return finalResult;
    }

    public static String expDeal(String resS, BaseBean data) {
        //8888->8883 可能性错误
        try {
            if (resS.equals("8888")) {
                if (data.getCardMap().containsKey("8") && data.getCardMap().containsKey("3")) {
                    if (data.getCardMap().get("8") == 3 && data.getCardMap().get("3") >= 1) {
                        resS = "8883";
                    }
                }
            }

            if (resS.startsWith("44") && resS.length() == 3) {
                if (!resS.replace("44", "").equals("4")) {
                    resS = "4" + resS;
                }

            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return resS;
    }


    public static String dealErrorPoint(List<CheckChar> checkCharList) {
        int maxLoop = 10;
        int loop = 0;
        int errPoint = findErrorPoint(checkCharList);
        while (errPoint > 0 && loop < maxLoop) {
            loop++;
            CheckChar c = checkCharList.get(errPoint);
            c.expNext();
            int ep1 = findErrorPoint(checkCharList);
            if (ep1 > errPoint + 1 || ep1 == -1) {
                errPoint = ep1;
                continue;
            }
            c.recover();
            if (errPoint > 0) {
                CheckChar c_1 = checkCharList.get(errPoint - 1);
                c_1.expNext();
                int ep2 = findErrorPoint(checkCharList);
                if (ep2 == -1 || ep2 > ep1) {
                    errPoint = ep2;
                    continue;
                }
                if (ep1 <= ep2) {
                    c_1.recover();
                    c.expNext();
                    errPoint = ep1;
                }
            }
        }


        String finalResult = "";
        for (int i = 0; i < checkCharList.size(); i++) {
            finalResult += checkCharList.get(i).expChar;
        }
        return finalResult;
    }


    public static int findErrorPoint(List<CheckChar> checkCharList) {
        int errorPoint = -1;
        Map<String, Integer> tempMap = new ArrayMap<>();
        for (int i = 0; i < checkCharList.size(); i++) {
            String s = checkCharList.get(i).expChar + "";
            if (tempMap.containsKey(s)) {
                tempMap.put(s, tempMap.get(s) + 1);
            } else {
                tempMap.put(s, 1);
            }
        }
        char[] chars = toCharSet(checkCharList);
        switch (checkCharList.size()) {
            case 0:
            case 1:
                return -1;
            case 2:
                if (checkCharList.get(0).expChar != checkCharList.get(1).expChar) {
                    return 1;
                }
                break;
            case 3: //3张只有1种牌型
            case 4: //4张 前三张必须相同
                return checkSameZhang(checkCharList, 3);
            case 5: //连子 或3带2 带
                if (tempMap.size() >= 4) { //有4张不一样基本确定是连子
                    return checkLianPai(checkCharList);
                }
                //其他情况前三张不一样先找前三张问题
                int mayErr = checkSameZhang(checkCharList, 3);
                if (mayErr != -1) return mayErr;
                if (checkCharList.get(3).expChar == checkCharList.get(2).expChar) {
                    return -1;
                }
                if (checkCharList.get(4).expChar == checkCharList.get(3).expChar) {
                    return -1;
                }
                return 4;
            default:
                return more6Zhang(checkCharList);
        }
        return errorPoint;
    }


    private static int more6Zhang(List<CheckChar> checkCharList) {
        //张以上通过预期去找
//        char[] chars = toCharSet(checkCharList);
        int[] sorts = toSortSet(checkCharList);

        //0 1 号位
        if (sorts[1] != sorts[0] && sorts[1] - sorts[0] != 1) {
            return 1;
        }

        if (sorts[1] - sorts[0] == 1) { //
            return checkLianPai(checkCharList);
        }

        //现在剩下情况 0 1 号位相等
        if (sorts[2] != sorts[1]) { //1 2 不等 可能是 连队
            if (checkCharList.size() % 2 != 0) {
                //奇 不可能
                return 2;
            }

            for (int i = 1; i < sorts.length; i++) {
                if (i % 2 != 0) {
                    if (sorts[i] != sorts[i - 1]) {
                        return i;
                    }
                } else {
                    if (sorts[i] != sorts[i - 1] + 1) {
                        return i;
                    }
                }
            }
            return -1; //连队成立
        }

        //现在剩下情况 0 1 3 号位3张 相等 大于6张 4号位 只可能是本身或者+1
        if (sorts[3] != sorts[2] && sorts[3] - sorts[2] != 1) {
            return 3;
        }

        if (sorts[3] - sorts[2] == 1) { //说明是3连带或不带 判断总排数
            int count = 2;

            if (sorts.length % 5 == 0) {//带一对
                count = sorts.length / 5;
            }

            if (sorts.length % 4 == 0) {//带单
                count = sorts.length / 4;
            }

            if (sorts.length % 3 == 0) {//不带
                count = sorts.length / 3;
            }

            for (int i = 1; i < sorts.length; i++) {
                if (i < count * 3) {
                    if (i % 3 != 0) {
                        if (sorts[i] != sorts[i - 1]) {
                            return i;
                        }
                    } else {
                        if (sorts[i] != sorts[i - 1] + 1) {
                            return i;
                        }
                    }
                } else if (sorts.length % 5 == 0) {
                    if (i % 2 != count) {
                        if (sorts[i] != sorts[i - 1]) {
                            return i;
                        }
                    }
                } else if (sorts.length % 4 == 0) {
                    if (sorts[i] < sorts[i - 1]) return i;
                }
            }
            return -1;
        }

        //检测4张一样的 TODO 4带的逻辑后续补充
        int s4 = checkSameZhang(checkCharList, 4);
        if (s4 != -1) {
            return s4;
        }

        if (checkCharList.size() == 6) {//4带2单张
            if (sorts[4] > sorts[5]) {
                return 5;
            }
        }

        if (checkCharList.size() == 8) {//4带2对
            if (sorts[4] != sorts[5]) {
                return 5;
            }

            if (sorts[5] > sorts[6]) {
                return 6;
            }
            if (sorts[6] != sorts[7]) {
                return 7;
            }
        }

        return -1;
//        return -1;

    }

    private static int checkSameZhang(List<CheckChar> checkCharList, int or34) {
        Map<String, Integer> tempMap = new ArrayMap<>();
        for (int i = 0; i < or34; i++) {
            String s = checkCharList.get(i).expChar + "";
            if (tempMap.containsKey(s)) {
                tempMap.put(s, tempMap.get(s) + 1);
            } else {
                tempMap.put(s, 1);
            }
        }
        if (tempMap.size() == 1) {
            return -1;
        }
        for (int i = 1; i < or34; i++) {
            if (checkCharList.get(i - 1).expChar != checkCharList.get(i).expChar) {
                return i;
            }
        }

        return -1;
    }

    private static char[] toCharSet(List<CheckChar> checkCharList) {
        char[] chars = new char[checkCharList.size()];
        for (int i = 0; i < checkCharList.size(); i++) {
            chars[i] = checkCharList.get(i).expChar;
        }
        return chars;
    }

    private static int[] toSortSet(List<CheckChar> checkCharList) {
        int[] chars = new int[checkCharList.size()];
        for (int i = 0; i < checkCharList.size(); i++) {
            chars[i] = CARD_ORDER.indexOf(checkCharList.get(i).expChar + "");
        }
        return chars;
    }

    private static int checkLianPai(List<CheckChar> checkCharList) {
        int lastSort = 0;

        for (int i = 0; i < checkCharList.size(); i++) {
            int s1 = CARD_ORDER.indexOf(checkCharList.get(i).expChar + "");
            if (i > 0) {
                if (s1 - lastSort != 1) {
                    return i;
                }

            }
            lastSort = s1;
        }
        return -1;
    }

    static class CheckChar {
        int pos;

        //        DetectionResult yoloDet;
        char expChar;
        int confLv = 0;

        char recoverExp;

        public CheckChar(int pos, char c) {
            this.pos = pos;

            expChar = c;
        }

        public void expNext() {
            recoverExp = expChar;
            if (expChar == '2') {
                expChar = '7';
            } else if (expChar == '7') {
                expChar = '2';
            } else if (expChar == '3') {
                expChar = '8';
            }
        }

        public void recover() {
            expChar = recoverExp;
        }

    }


}