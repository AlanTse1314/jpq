package com.conbaob.cardrecord.orc;

import com.conbaob.cardrecord.beans.orc.DetectionResult;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ResultCorrector_DD {

    // 特殊字符映射
    private static final Map<String, String> SPECIAL_MAPPING = new HashMap<>();

    static {
        SPECIAL_MAPPING.put("big_JOK", "G");
        SPECIAL_MAPPING.put("10", "S");
        SPECIAL_MAPPING.put("show_car", "G"); // show_car 默认视为 big_JOK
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
        MAX_COUNTS.put("G", 2);
        for (String card : CARD_ORDER) {
            if (!card.equals("G")) {
                MAX_COUNTS.put(card, 4);
            }
        }
    }

    public static String correctResults(List<DetectionResult> yoloResults, String tessResult) {
        if (yoloResults == null || yoloResults.isEmpty()) {
            return "";
        }

        // 1. 按x坐标排序
        List<DetectionResult> sortedResults = new ArrayList<>(yoloResults);
        Collections.sort(sortedResults, (r1, r2) -> Float.compare(r1.getLeft(), r2.getLeft()));
        //System.out.println("Debug - 清理后DetectionResult size " + sortedResults.size());
        for (int i = 0; i < sortedResults.size(); i++) {
            //System.out.println("Debug - 清理后DetectionResult" + sortedResults.get(i).toString());
        }

        // 2. 预处理Tess结果
        String cleanTess = preprocessTessResult(tessResult);
        //System.out.println("Debug - 清理后Tess: " + cleanTess + "  " + cleanTess.length());

        //增加容错 只差1时 找最相似的然后补全
//        if ()


        if (cleanTess.length() != sortedResults.size()) {
            //System.out.println("Debug - 识别未对齐 抛弃此次结果");
            return "";
        }

        List<CheckChar> checkCharList = new ArrayList<>();

        for (int i = 0; i < cleanTess.length(); i++) {
            CheckChar cc = new CheckChar(i, cleanTess.charAt(i), sortedResults.get(i));
            checkCharList.add(cc);
        }


        String finalResult = dealErrorPoint(checkCharList);
//        for (int i = 0; i < checkCharList.size(); i++) {
//            finalResult += checkCharList.get(i).expChar;
//        }


        return finalResult;
    }


//    public void fixDate(List<DetectionResult> yoloResults, String tessResult){
//
//    }














    // 修改预处理Tess结果方法，过滤开头的无效字符
    public static String preprocessTessResult(String tessResult) {
        if (tessResult == null) return "";

        if (tessResult.contains("\n")) {
            tessResult = tessResult.split("\n")[0];
        }

        StringBuilder clean = new StringBuilder();
        int i = 0;

        while (i < tessResult.length()) {
            char c = tessResult.charAt(i);
            String str = String.valueOf(c);

            // 处理"GJ"合并为"G"
            if (c == 'G' && i + 1 < tessResult.length() && tessResult.charAt(i + 1) == 'J') {
                clean.append('G');
                i += 2;
            }
            // 只保留有效扑克牌字符
            else if (CARD_ORDER.contains(str)) {
                clean.append(c);
                i++;
            } else {
                i++;
            }
        }

        // 过滤开头的无效字符（如开头的7）
        String result = clean.toString();
        if (!result.isEmpty() && result.charAt(0) == '7') {
            // 检查开头的7是否符合逻辑，如果不符合则移除
            if (result.length() > 1) {
                char secondChar = result.charAt(1);
                if (secondChar != '7' && secondChar != '6' && secondChar != '5' &&
                        secondChar != '4' && secondChar != '3') {
                    // 开头的7后面跟的是大牌，不符合排序，移除
                    result = result.substring(1);
                    //System.out.println("Debug - 移除开头无效的7");
                }
            }
        }

        return result;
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
        char tessChar;
        DetectionResult yoloDet;
        char expChar;
        int confLv = 0;

        char recoverExp;

        public CheckChar(int pos, char tessChar, DetectionResult yoloDet) {
            this.pos = pos;
            this.tessChar = tessChar;
            this.yoloDet = yoloDet;
            deal();
        }

        void deal() {
            for (String s : SPECIAL_MAPPING.keySet()) {
                this.yoloDet.className.replaceAll(s, SPECIAL_MAPPING.get(s));
            }
            String name = this.yoloDet.className;
            confLv = 3;
            expChar = tessChar;
            if (!name.contains(tessChar + "")) {
                if (CONFUSION_PAIRS.containsKey(tessChar + "") && name.contains(CONFUSION_PAIRS.get(tessChar + ""))) {
                    tessChar = CONFUSION_PAIRS.get(tessChar + "").charAt(0);
                    confLv = 2;
                } else {
                    confLv = 1;
                }
            }
            //System.out.println("Debug - CheckChar预处理: " + pos + " exp:  " + expChar + " Tess: " + tessChar + " " + yoloDet.toString());
        }

        public void expNext() {
            recoverExp = expChar;
            if (expChar == '2') {
                expChar = '7';
            } else if (expChar == '3') {
                expChar = '8';
            } else {
                String ss[] = yoloDet.className.split(";");
                for (int i = 0; i < ss.length; i++) {
                    if (!ss[i].equals(expChar + "") && CARD_ORDER.contains(ss[i])) {
                        expChar = ss[i].charAt(0);
                    }
                }
            }
        }


        public void recover() {
            expChar = recoverExp;
        }


    }


}