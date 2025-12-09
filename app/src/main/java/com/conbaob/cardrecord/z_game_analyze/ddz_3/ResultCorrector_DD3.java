package com.conbaob.cardrecord.z_game_analyze.ddz_3;

import com.conbaob.cardrecord.beans.orc.DetectionResult;
import com.conbaob.cardrecord.z_game_analyze.BaseBean;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ResultCorrector_DD3 {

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

    public static String correctResults(String resS ) {
        if (resS == null || resS.isEmpty()) {
            return "";
        }

        List<CheckChar> checkCharList = new ArrayList<>();
        for (int i = 0; i < resS.length(); i++) {
//            DetectionResult yoloDet = yoloResults.get(i);
                CheckChar cc = new CheckChar(i, resS.charAt(i));
                checkCharList.add(cc);

        }

        String finalResult = dealErrorPoint(checkCharList);

        return finalResult;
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
        if (loop >= 10) { //说明 问题并没有解决
            return "";
        }

        return finalResult;
    }


    public static int findErrorPoint(List<CheckChar> checkCharList) {
        int errorPoint = -1;
        String lastChar = "";
        int sameCount = 0;
        String sortStr = "G2AKQJS9876543";
        for (int i = 0; i < checkCharList.size(); i++) {
            String expCS = checkCharList.get(i).expChar + "";
            if (lastChar.equals(expCS)) {
                sameCount += 1;
                if (MAX_COUNTS.get(expCS) < sameCount) {
                    return i;
                }
            } else {
                sameCount = 0;
                String canS = sortStr.replace(sortStr.split(lastChar)[0], "");
                if (i == 0) {
                    canS = sortStr;
                }
                if (!canS.contains(expCS)) {
                    return i;
                }
            }
            lastChar = expCS;
        }

        return errorPoint;
    }


    static class CheckChar {
        int pos;

//        DetectionResult yoloDet;
        char expChar;
        int confLv = 0;

        char recoverExp;

        public CheckChar(int pos, char c) {
            this.pos = pos;

            expChar =c;
        }

        public void expNext() {
            recoverExp = expChar;
            if (expChar == '2') {
                expChar = '7';
            } else if (expChar == '3') {
                expChar = '8';
            }
        }

        public void recover() {
            expChar = recoverExp;
        }

    }


}