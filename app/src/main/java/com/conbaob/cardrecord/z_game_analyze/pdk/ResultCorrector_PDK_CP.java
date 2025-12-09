package com.conbaob.cardrecord.z_game_analyze.pdk;

import android.util.ArrayMap;
import android.util.Log;

import com.conbaob.cardrecord.beans.orc.DetectionResult;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ResultCorrector_PDK_CP {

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
        CONFUSION_PAIRS.put("2", "7");
//        CONFUSION_PAIRS.put("3", "8");
//        CONFUSION_PAIRS.put("G", "7");
        CONFUSION_PAIRS.put("7", "J");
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

        //4个10 可能识别错误
        if (tessResult.contains("S S") && yoloResults.size() > 3) {
            int sCount = 0;
            for (int i = 0; i < yoloResults.size(); i++) {
                if (yoloResults.get(i).className.contains("10")) {
                    sCount++;
                }
            }
            if (sCount >= 3) {
                tessResult = tessResult.replace("S S", "SSS");
            }
        }
        //对10
        if (tessResult.contains("S ") && yoloResults.size() == 2) {
            int sCount = 0;
            for (int i = 0; i < yoloResults.size(); i++) {
                if (yoloResults.get(i).className.contains("10")) {
                    sCount++;
                }
            }
            if (sCount == 2) {
                return "SS";
            }
        }


        // 2. 预处理Tess结果
        String cleanTess = preprocessTessResult(tessResult);
        //System.out.println("Debug - 清理后Tess: " + cleanTess + "  " + cleanTess.length());

        //单鬼单独判断
        if (yoloResults.size() <= 2 && yoloResults.get(0).className.contains("big_JOK")) {
            if (yoloResults.size() == 1 || !yoloResults.get(1).className.contains("big_JOK")) {
                if (tessResult.contains("J\n")) return "G";
                if (tessResult.contains("J\n9")) return "G";
            } else {
                char J = 'J';
                int countJ = 0;
                for (int i = 0; i < tessResult.length(); i++) {
                    if (tessResult.charAt(i) == J) {
                        countJ++;
                    }
                }
                if (tessResult.contains("J\n") && countJ >= 2) return "GG";
            }

            if (tessResult.isEmpty() && yoloResults.size() == 2) { //这是大鬼
                String y2Name = yoloResults.get(1).className;
                if (y2Name.contains("2") && y2Name.contains("4")) {
                    if (y2Name.replaceAll("2", "")
                            .replaceAll("4", "")
                            .replaceAll(";", "")
                            .isEmpty()
                    ) {
                        return "G";
                    }
                }

            }

        }

        if (cleanTess.length() > 4 && cleanTess.contains("G6") && cleanTess.length() == yoloResults.size() + 1) {
            cleanTess = cleanTess.replace("G6", "G");
            if (findErrorPoint_test(cleanTess) == -1) {
                return cleanTess;
            }
        }


        //对K Tess 可能只识别到1个K
        if (cleanTess.equals("K") && yoloResults.size() == 2) {
            if (yoloResults.get(0).className.contains("K") && yoloResults.get(1).className.contains("K")) {
                return "KK";
            }
        }


        // 容错处理 单张tess 可能识别到边框为J
        if (yoloResults.size() == 1 && cleanTess.length() == 2) {
            if (cleanTess.startsWith("J")) {
                cleanTess.replace("J", "");
            }
        }


        // 容错处理 如果只差1位 尝试删除Tess某字符比对
        if (cleanTess.length() - sortedResults.size() == 1) {
            cleanTess = tryChangTess(yoloResults, cleanTess);
        }

        if (cleanTess.length() != sortedResults.size()) {
            //System.out.println("Debug - 识别未对齐 抛弃此次结果");
            return "";
        }

        List<CheckChar> checkCharList = new ArrayList<>();

        for (int i = 0; i < cleanTess.length(); i++) {
            CheckChar cc = new CheckChar(i, cleanTess.charAt(i), sortedResults.get(i));
            checkCharList.add(cc);
        }

        if (checkCharList.size() == 1) {
            CheckChar cc = checkCharList.get(0);
            if (cc.confLv == 1) {
                if (cc.expChar == 5) {
                    cc.expChar = cc.yoloDet.className.charAt(0); //单张Tess 识别准确率不如yolo
                }
            }
        }


        String finalResult = dealErrorPoint(checkCharList);
//        for (int i = 0; i < checkCharList.size(); i++) {
//            finalResult += checkCharList.get(i).expChar;
//        }
        return finalResult;
    }


    public static String tryChangTess(List<DetectionResult> yoloResults, String cleanTess) {
        int tessSize = cleanTess.length();

        int maxRightPoint = 0;
        int rightCount = 0;

        for (int i = 0; i < tessSize; i++) {
            String tempTs = cleanTess.substring(0, i) + cleanTess.substring(i + 1);
            int count = 0;
            for (int j = 0; j < tempTs.length(); j++) {
                if (isCharINYolo(yoloResults.get(j), tempTs.charAt(j))) {
                    count++;
                }
            }
            if (count > rightCount) {
                rightCount = count;
                maxRightPoint = i;
            }
        }

        if (rightCount < cleanTess.length() / 2) return "";

        if (maxRightPoint > cleanTess.length() / 3) return "";

        if (tessSize > 1 && cleanTess.charAt(0) == cleanTess.charAt(1))
            return ""; //前两个相同 删了是一样的 可能出现减位

        return cleanTess.substring(0, maxRightPoint) + cleanTess.substring(maxRightPoint + 1);

    }

    static boolean isCharINYolo(DetectionResult yoloDet, char ch) {
        for (String s : SPECIAL_MAPPING.keySet()) {
            yoloDet.className.replaceAll(s, SPECIAL_MAPPING.get(s));
        }

        return yoloDet.className.contains(ch + "");

    }


    // 修改预处理Tess结果方法，过滤开头的无效字符
    public static String preprocessTessResult(String tessResult) {
        if (tessResult == null) return "";

        if (tessResult.contains("\n")) {
            tessResult = tessResult.split("\n")[0];
        }


        if (tessResult.contains("S S")) {
            tessResult = tessResult.replaceAll("S S", "S");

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


    public static int findErrorPoint_test(String s) {
        if (s.isEmpty()) return 1;
        List<CheckChar> checkCharList = new ArrayList<>();
        for (int i = 0; i < s.length(); i++) {
            CheckChar ck = new CheckChar(i, s.charAt(i));
            checkCharList.add(ck);
        }
        int ep = findErrorPoint(checkCharList);
        Log.d("findErrorPoint_test", ep + "");
        return ep;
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
            return finalResult + "(ERROR)";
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
            case 4: //4
                try {
                    if (checkCharList.get(0).expChar != checkCharList.get(1).expChar) {
                        return 1;
                    }
                    if (checkCharList.get(2).expChar != checkCharList.get(3).expChar) {
                        return 3;
                    }
                } catch (Exception e) {
                }
//                return checkSameZhang(checkCharList, 3);
                return -1;

            case 5: //连子 或3带2 带
                if (tempMap.size() >= 4) { //有4张不一样基本确定是连子
                    return checkLianPai(checkCharList);
                }
                //其他情况前三张不一样先找前三张问题
                int mayErr = checkSameZhang(checkCharList, 3);
                if (mayErr != -1) return mayErr;

                return -1;

//                if (checkCharList.get(3).expChar == checkCharList.get(2).expChar) {
//                    return -1;
//                }
//                if (checkCharList.get(4).expChar == checkCharList.get(3).expChar) {
//                    return -1;
//                }
//                return 4;
            default:
                return more6Zhang(checkCharList);
        }
        return errorPoint;
    }


    private static int more6Zhang(List<CheckChar> checkCharList) { //张以上通过预期去找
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
                }

            }
            return -1;
        }

        //检测4张一样的 TODO 4带的逻辑后续补充

        return checkSameZhang(checkCharList, 4);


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
        char tessChar;
        DetectionResult yoloDet;
        char expChar;
        int confLv = 0;
        char recoverExp;


        public CheckChar(int pos, char c) {
            this.pos = pos;
            this.expChar = c;
        }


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
                    expChar = CONFUSION_PAIRS.get(tessChar + "").charAt(0);
                    confLv = 2;
                } else {
//                    expChar =yoloDet.className.charAt(0);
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
            } else if (expChar == '7') {
                expChar = 'J';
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