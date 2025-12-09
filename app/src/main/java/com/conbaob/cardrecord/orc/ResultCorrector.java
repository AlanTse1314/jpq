package com.conbaob.cardrecord.orc;

import com.conbaob.cardrecord.beans.orc.DetectionResult;

import java.util.*;

public class ResultCorrector {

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
        Collections.sort(sortedResults, (r1, r2) -> Float.compare(r1.getCenterX(), r2.getCenterX()));

        // 2. 预处理Tess结果
        String cleanTess = preprocessTessResult(tessResult);
        System.out.println("Debug - 清理后Tess: " + cleanTess);

        // 3. 第一阶段：严格按位置对齐，每个YOLO框只选一个字符
        List<String> selectedChars = strictPositionAlignment(sortedResults, cleanTess);

        // 4. 第二阶段：极保守的容错处理 - 只在原字符绝对错误时才修正
        selectedChars = applyVeryConservativeCorrection(selectedChars, sortedResults);

        // 5. 第三阶段：构建最终结果（严格排序和数量限制）
        String intermediateResult = buildFinalString(selectedChars);

        String finalResult = applyTessAlignmentCorrection(intermediateResult, cleanTess, yoloResults);

        System.out.println("Debug - 最终结果: " + finalResult);
        System.out.println("Debug - 字符统计: " + getCharCounts(finalResult));
        return finalResult;
    }


    // 改进二次修正方法，提高对齐准确度
    private static String applyTessAlignmentCorrection(String intermediateResult, String cleanTess, List<DetectionResult> yoloResults) {
        if (intermediateResult.isEmpty() || cleanTess.isEmpty()) {
            return intermediateResult;
        }

        char[] resultChars = intermediateResult.toCharArray();

        System.out.println("Debug - 开始二次修正: 初步结果=" + intermediateResult + ", Tess=" + cleanTess);

        // 改进的对齐策略：从第一个匹配的字符开始对齐
        int startIndex = findBestStartIndex(intermediateResult, cleanTess);
        int tessIndex = startIndex;
        int resultIndex = 0;

        System.out.println("Debug - 对齐起始位置: resultIndex=" + resultIndex + ", tessIndex=" + tessIndex);

        // 尝试对齐两个字符串
        while (resultIndex < resultChars.length && tessIndex < cleanTess.length()) {
            char resultChar = resultChars[resultIndex];
            char tessChar = cleanTess.charAt(tessIndex);

            // 如果字符相同，继续前进
            if (resultChar == tessChar) {
                resultIndex++;
                tessIndex++;
                continue;
            }

            // 如果字符不同，检查是否应该使用Tess字符
            if (shouldUseTessCharImproved(yoloResults, resultIndex, resultChar, tessChar, resultChars, intermediateResult, cleanTess)) {
                System.out.println("Debug - 二次修正: 位置 " + resultIndex + " " + resultChar + " -> " + tessChar + " (Tess字符更优)");
                resultChars[resultIndex] = tessChar;
                resultIndex++;
                tessIndex++;
            } else {
                // 改进：如果当前字符明显错误，即使Tess字符不在YOLO中也可以考虑替换
                if (isCurrentCharDefinitelyWrong(resultChars, resultIndex, String.valueOf(resultChar)) &&
                        isValidSortingPosition(resultChars, resultIndex, String.valueOf(tessChar))) {
                    System.out.println("Debug - 二次修正: 位置 " + resultIndex + " " + resultChar + " -> " + tessChar + " (当前字符明显错误)");
                    resultChars[resultIndex] = tessChar;
                    resultIndex++;
                    tessIndex++;
                } else {
                    // 如果无法对齐，尝试跳过不匹配的字符
                    if (canSkipTessChar(intermediateResult, cleanTess, resultIndex, tessIndex)) {
                        tessIndex++;
                    } else if (canSkipResultChar(intermediateResult, cleanTess, resultIndex, tessIndex)) {
                        resultIndex++;
                    } else {
                        // 默认前进Tess索引
                        tessIndex++;
                    }
                }
            }
        }

        String correctedResult = new String(resultChars);
        System.out.println("Debug - 二次修正后: " + correctedResult);

        // 确保最终结果完全符合排序
        return ensureStrictSorting(correctedResult);
    }


    // 找到最佳的对齐起始位置
    private static int findBestStartIndex(String result, String tess) {
        // 尝试从开头匹配
        for (int i = 0; i < Math.min(result.length(), tess.length()); i++) {
            if (result.charAt(i) == tess.charAt(i)) {
                return i;
            }
        }

        // 如果开头不匹配，尝试在Tess中查找结果的第一个字符
        char firstResultChar = result.charAt(0);
        for (int i = 0; i < tess.length(); i++) {
            if (tess.charAt(i) == firstResultChar) {
                return i;
            }
        }

        return 0; // 默认从开头开始
    }

    // 改进的Tess字符使用判断
    private static boolean shouldUseTessCharImproved(List<DetectionResult> yoloResults, int position,
                                                     char currentChar, char tessChar, char[] resultChars,
                                                     String intermediateResult, String cleanTess) {
        String tessCharStr = String.valueOf(tessChar);
        String currentCharStr = String.valueOf(currentChar);

        // 1. 检查Tess字符在原始YOLO候选中是否存在
        boolean inYoloCandidates = isCharInYoloCandidates(yoloResults, position, tessCharStr);

        // 2. 检查Tess字符是否符合排序逻辑
        boolean validSorting = isValidSortingPosition(resultChars, position, tessCharStr);

        // 3. 检查当前字符是否明显错误
        boolean currentCharWrong = isCurrentCharDefinitelyWrong(resultChars, position, currentCharStr);

        // 4. 检查字符在上下文中的合理性
        boolean contextReasonable = isContextReasonable(intermediateResult, cleanTess, position, tessCharStr);

        System.out.println("Debug - 位置 " + position + ": 当前=" + currentCharStr + ", Tess=" + tessCharStr +
                ", 在YOLO中=" + inYoloCandidates +
                ", 排序有效=" + validSorting +
                ", 当前字符错误=" + currentCharWrong +
                ", 上下文合理=" + contextReasonable);

        // 优先条件：Tess字符在YOLO候选中且符合排序
        if (inYoloCandidates && validSorting) {
            return true;
        }

        // 次选条件：当前字符明显错误且Tess字符符合排序且上下文合理
        if (currentCharWrong && validSorting && contextReasonable) {
            return true;
        }

        return false;
    }

    // 检查当前字符是否明显错误（更严格的判断）
    private static boolean isCurrentCharDefinitelyWrong(char[] resultChars, int position, String currentChar) {
        int currentIndex = CARD_ORDER.indexOf(currentChar);
        if (currentIndex == -1) return true;

        // 检查与前一个字符的关系
        if (position > 0) {
            String prevChar = String.valueOf(resultChars[position - 1]);
            int prevIndex = CARD_ORDER.indexOf(prevChar);
            if (currentIndex > prevIndex + 3) { // 更严格的阈值
                System.out.println("Debug - 当前字符 " + currentChar + " 严重违反前序: " + prevChar);
                return true;
            }
        }

        // 检查与后一个字符的关系
        if (position < resultChars.length - 1) {
            String nextChar = String.valueOf(resultChars[position + 1]);
            int nextIndex = CARD_ORDER.indexOf(nextChar);
            if (currentIndex < nextIndex - 3) { // 更严格的阈值
                System.out.println("Debug - 当前字符 " + currentChar + " 严重违反后序: " + nextChar);
                return true;
            }
        }

        return false;
    }

    // 检查上下文是否合理
    private static boolean isContextReasonable(String result, String tess, int position, String tessChar) {
        // 检查在Tess中这个字符周围的上下文是否与结果匹配
        if (position > 0 && position < result.length() - 1) {
            String resultContext = result.substring(position - 1, position + 2);

            // 在Tess中查找类似的上下文模式
            for (int i = 1; i < tess.length() - 1; i++) {
                if (tess.charAt(i) == tessChar.charAt(0)) {
                    String tessContext = tess.substring(i - 1, i + 2);
                    if (tessContext.equals(resultContext)) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    // 检查是否可以跳过Tess字符
    private static boolean canSkipTessChar(String result, String tess, int resultIndex, int tessIndex) {
        if (tessIndex + 1 >= tess.length()) return false;

        // 如果跳过当前Tess字符后能匹配，则可以跳过
        return result.charAt(resultIndex) == tess.charAt(tessIndex + 1);
    }

    // 检查是否可以跳过结果字符
    private static boolean canSkipResultChar(String result, String tess, int resultIndex, int tessIndex) {
        if (resultIndex + 1 >= result.length()) return false;

        // 如果跳过当前结果字符后能匹配，则可以跳过
        return result.charAt(resultIndex + 1) == tess.charAt(tessIndex);
    }


    // 检查是否应该使用Tess字符
    private static boolean shouldUseTessChar(List<DetectionResult> yoloResults, int position,
                                             char currentChar, char tessChar, char[] resultChars) {
        String tessCharStr = String.valueOf(tessChar);

        // 1. 检查Tess字符在原始YOLO候选中是否存在
        boolean inYoloCandidates = isCharInYoloCandidates(yoloResults, position, tessCharStr);

        // 2. 检查Tess字符是否符合排序逻辑
        boolean validSorting = isValidSortingPosition(resultChars, position, tessCharStr);

        // 3. 检查当前字符是否明显错误
        boolean currentCharWrong = isCurrentCharWrong(resultChars, position, String.valueOf(currentChar));

        System.out.println("Debug - 位置 " + position + ": Tess字符=" + tessCharStr +
                ", 在YOLO中=" + inYoloCandidates +
                ", 排序有效=" + validSorting +
                ", 当前字符错误=" + currentCharWrong);

        // 优先条件：Tess字符在YOLO候选中且符合排序
        if (inYoloCandidates && validSorting) {
            return true;
        }

        // 次选条件：当前字符明显错误且Tess字符符合排序
        if (currentCharWrong && validSorting) {
            return true;
        }

        return false;
    }

    // 检查字符在对应位置的YOLO候选中是否存在
    private static boolean isCharInYoloCandidates(List<DetectionResult> yoloResults, int position, String character) {
        if (position < 0 || position >= yoloResults.size()) {
            return false;
        }

        DetectionResult result = yoloResults.get(position);
        List<String> candidates = getValidCandidates(result.className);
        return candidates.contains(character);
    }

    // 检查Tess字符在当前位置是否符合排序逻辑
    private static boolean isValidSortingPosition(char[] resultChars, int position, String tessChar) {
        int tessIndex = CARD_ORDER.indexOf(tessChar);
        if (tessIndex == -1) return false;

        // 检查与前一个字符的关系
        if (position > 0) {
            String prevChar = String.valueOf(resultChars[position - 1]);
            int prevIndex = CARD_ORDER.indexOf(prevChar);
            if (tessIndex > prevIndex) { // 违反降序
                return false;
            }
        }

        // 检查与后一个字符的关系
        if (position < resultChars.length - 1) {
            String nextChar = String.valueOf(resultChars[position + 1]);
            int nextIndex = CARD_ORDER.indexOf(nextChar);
            if (tessIndex < nextIndex) { // 违反降序
                return false;
            }
        }

        return true;
    }

    // 检查当前字符是否明显错误
    private static boolean isCurrentCharWrong(char[] resultChars, int position, String currentChar) {
        int currentIndex = CARD_ORDER.indexOf(currentChar);

        // 检查与前一个字符的关系
        if (position > 0) {
            String prevChar = String.valueOf(resultChars[position - 1]);
            int prevIndex = CARD_ORDER.indexOf(prevChar);
            if (currentIndex > prevIndex + 2) { // 严重违反降序
                return true;
            }
        }

        // 检查与后一个字符的关系
        if (position < resultChars.length - 1) {
            String nextChar = String.valueOf(resultChars[position + 1]);
            int nextIndex = CARD_ORDER.indexOf(nextChar);
            if (currentIndex < nextIndex - 2) { // 严重违反降序
                return true;
            }
        }

        return false;
    }

    // 确保最终结果完全符合排序
    private static String ensureStrictSorting(String result) {
        if (result.isEmpty()) return result;

        // 统计字符数量
        Map<String, Integer> countMap = new HashMap<>();
        for (char c : result.toCharArray()) {
            String card = String.valueOf(c);
            countMap.put(card, countMap.getOrDefault(card, 0) + 1);
        }

        // 按照扑克牌顺序构建结果，严格应用数量限制
        StringBuilder sortedResult = new StringBuilder();
        for (String card : CARD_ORDER) {
            int count = countMap.getOrDefault(card, 0);
            int maxAllowed = MAX_COUNTS.getOrDefault(card, 4);
            count = Math.min(count, maxAllowed);
            for (int i = 0; i < count; i++) {
                sortedResult.append(card);
            }
        }

        if (!sortedResult.toString().equals(result)) {
            System.out.println("Debug - 排序调整: " + result + " -> " + sortedResult);
        }

        return sortedResult.toString();
    }


    // 严格位置对齐：每个YOLO框只选一个字符，优先匹配Tess
    private static List<String> strictPositionAlignment(List<DetectionResult> yoloResults, String cleanTess) {
        List<String> selectedChars = new ArrayList<>();
        int tessIndex = 0;

        for (int i = 0; i < yoloResults.size(); i++) {
            DetectionResult yoloResult = yoloResults.get(i);
            List<String> yoloCandidates = getValidCandidates(yoloResult.className);

            if (yoloCandidates.isEmpty()) {
                continue;
            }

            String selectedChar = selectSingleCharacter(yoloCandidates, cleanTess, tessIndex, selectedChars, i);
            selectedChars.add(selectedChar);

            // 如果选择的字符与Tess当前位置匹配，移动Tess索引
            if (tessIndex < cleanTess.length() && selectedChar.equals(String.valueOf(cleanTess.charAt(tessIndex)))) {
                tessIndex++;
                System.out.println("Debug - 位置 " + i + ": Tess索引前进到 " + tessIndex);
            }
        }

        return selectedChars;
    }

    // 为单个YOLO框选择一个字符
    private static String selectSingleCharacter(List<String> yoloCandidates, String cleanTess,
                                                int tessIndex, List<String> selectedChars, int position) {
        // 策略1: 优先使用Tess当前位置字符（如果在YOLO候选中且符合规则）
        if (tessIndex < cleanTess.length()) {
            String tessChar = String.valueOf(cleanTess.charAt(tessIndex));
            if (yoloCandidates.contains(tessChar) && canAddCharacter(tessChar, selectedChars)) {
                System.out.println("Debug - 位置 " + position + ": 严格匹配Tess字符 " + tessChar);
                return tessChar;
            }
        }

        // 策略2: 如果没有Tess匹配，选择YOLO候选中第一个符合规则的字符
        for (String candidate : yoloCandidates) {
            if (canAddCharacter(candidate, selectedChars)) {
                System.out.println("Debug - 位置 " + position + ": 使用YOLO候选 " + candidate);
                return candidate;
            }
        }

        // 策略3: 如果都违反规则，使用第一个候选（后续会处理数量限制）
        String defaultChoice = yoloCandidates.get(0);
        System.out.println("Debug - 位置 " + position + ": 使用默认候选 " + defaultChoice);
        return defaultChoice;
    }

    // 极保守的容错处理：只在绝对必要时才修正
    private static List<String> applyVeryConservativeCorrection(List<String> selectedChars, List<DetectionResult> yoloResults) {
        List<String> correctedChars = new ArrayList<>(selectedChars);

        for (int i = 0; i < correctedChars.size(); i++) {
            String currentChar = correctedChars.get(i);

            // 如果当前字符在混淆对中，检查是否需要修正
            if (CONFUSION_PAIRS.containsKey(currentChar)) {
                String alternativeChar = CONFUSION_PAIRS.get(currentChar);

                // 检查原字符是否符合排序逻辑
                boolean currentCharValid = isCharValidInSequence(correctedChars, i, currentChar);

                // 如果原字符已经符合排序逻辑，就保持原字符
                if (currentCharValid) {
                    System.out.println("Debug - 位置 " + i + ": 原字符 " + currentChar + " 符合排序，保持原字符");
                    continue;
                }

                // 只有当原字符明显错误且修正后明显改善时才修正
                if (isCharDefinitelyWrong(correctedChars, i, currentChar) &&
                        wouldSignificantlyImprove(correctedChars, i, currentChar, alternativeChar, yoloResults)) {
                    correctedChars.set(i, alternativeChar);
                    System.out.println("Debug - 容错修正: 位置 " + i + " " + currentChar + " -> " + alternativeChar + " (原字符明显错误)");
                }
            }
        }

        return correctedChars;
    }

    // 检查原字符在序列中是否有效
    private static boolean isCharValidInSequence(List<String> chars, int position, String currentChar) {
        if (chars.size() <= 1) {
            return true;
        }

        int currentIndex = CARD_ORDER.indexOf(currentChar);

        // 检查与前一个字符的关系
        if (position > 0) {
            String prevChar = chars.get(position - 1);
            int prevIndex = CARD_ORDER.indexOf(prevChar);

            // 如果当前字符不比前一个字符小很多，就是有效的
            if (currentIndex <= prevIndex + 1) { // 允许小范围的不连续
                return true;
            }
        }

        // 检查与后一个字符的关系
        if (position < chars.size() - 1) {
            String nextChar = chars.get(position + 1);
            int nextIndex = CARD_ORDER.indexOf(nextChar);

            // 如果当前字符不比后一个字符大很多，就是有效的
            if (currentIndex >= nextIndex - 1) { // 允许小范围的不连续
                return true;
            }
        }

        // 检查是否是合理的重复字符
        if (isReasonableRepeat(chars, position, currentChar)) {
            return true;
        }

        return false;
    }

    // 检查是否是合理的重复字符
    private static boolean isReasonableRepeat(List<String> chars, int position, String currentChar) {
        if (position <= 0) {
            return false;
        }

        String prevChar = chars.get(position - 1);

        // 如果与前一个字符相同，是合理的重复
        if (currentChar.equals(prevChar)) {
            return true;
        }

        // 检查是否是常见的重复模式（如AA, KK, 22等）
        if (position >= 2) {
            String prevPrevChar = chars.get(position - 2);
            if (currentChar.equals(prevPrevChar) && currentChar.equals(prevChar)) {
                return true; // AAA, KKK 等模式
            }
        }

        return false;
    }

    // 检查字符是否明显错误
    private static boolean isCharDefinitelyWrong(List<String> chars, int position, String currentChar) {
        if (chars.size() <= 1) {
            return false;
        }

        int currentIndex = CARD_ORDER.indexOf(currentChar);

        // 检查是否是序列中的孤立异常
        if (isIsolatedAnomaly(chars, position, currentChar)) {
            return true;
        }

        // 检查与前一个字符的关系
        if (position > 0) {
            String prevChar = chars.get(position - 1);
            int prevIndex = CARD_ORDER.indexOf(prevChar);

            // 如果当前字符比前一个字符小很多（严重违反降序）
            if (currentIndex > prevIndex + 4) { // 非常严格的阈值
                return true;
            }
        }

        // 检查与后一个字符的关系
        if (position < chars.size() - 1) {
            String nextChar = chars.get(position + 1);
            int nextIndex = CARD_ORDER.indexOf(nextChar);

            // 如果当前字符比后一个字符大很多（严重违反降序）
            if (currentIndex < nextIndex - 4) { // 非常严格的阈值
                return true;
            }
        }

        return false;
    }

    // 判断是否是序列中的孤立异常
    private static boolean isIsolatedAnomaly(List<String> chars, int position, String currentChar) {
        if (position <= 0 || position >= chars.size() - 1) {
            return false;
        }

        String prevChar = chars.get(position - 1);
        String nextChar = chars.get(position + 1);

        // 当前字符类型
        boolean currentIsDigit = isDigit(currentChar);
        boolean prevIsDigit = isDigit(prevChar);
        boolean nextIsDigit = isDigit(nextChar);

        // 如果前后字符类型一致，但当前字符类型不一致，是孤立异常
        if (prevIsDigit && nextIsDigit && !currentIsDigit) {
            return true;
        }

        if (!prevIsDigit && !nextIsDigit && currentIsDigit && !currentChar.equals("G")) {
            return true;
        }

        return false;
    }

    // 检查修正后是否会显著改善
    private static boolean wouldSignificantlyImprove(List<String> chars, int position,
                                                     String currentChar, String alternativeChar,
                                                     List<DetectionResult> yoloResults) {
        // 必须检查修正后的字符在原始YOLO候选中是否可能出现
        if (!isCharPossibleInOriginalYolo(yoloResults, position, alternativeChar)) {
            return false;
        }

        // 检查修正后是否违反数量限制
        if (!canReplaceCharacter(chars, position, currentChar, alternativeChar)) {
            return false;
        }

        // 检查修正后是否明显改善排序
        return isCharValidInSequence(chars, position, alternativeChar);
    }

    // 严格检查字符在原始YOLO候选中是否可能出现
    private static boolean isCharPossibleInOriginalYolo(List<DetectionResult> yoloResults, int position, String character) {
        if (position < 0 || position >= yoloResults.size()) {
            return false;
        }

        DetectionResult result = yoloResults.get(position);
        List<String> candidates = getValidCandidates(result.className);
        boolean possible = candidates.contains(character);
        System.out.println("Debug - 位置 " + position + " 字符 " + character + " 在原始YOLO中: " + possible + " (候选: " + candidates + ")");
        return possible;
    }

    // 检查字符替换是否违反数量限制
    private static boolean canReplaceCharacter(List<String> chars, int position,
                                               String oldChar, String newChar) {
        // 统计当前数量（不包括当前位置）
        int oldCount = 0;
        int newCount = 0;
        for (int i = 0; i < chars.size(); i++) {
            if (i == position) continue;
            String ch = chars.get(i);
            if (ch.equals(oldChar)) oldCount++;
            if (ch.equals(newChar)) newCount++;
        }

        // 检查新字符是否超过限制
        int maxNew = MAX_COUNTS.getOrDefault(newChar, 4);
        if (newCount >= maxNew) {
            return false;
        }

        return true;
    }

    // 检查是否可以添加字符（严格数量限制）
    private static boolean canAddCharacter(String character, List<String> selectedChars) {
        int currentCount = Collections.frequency(selectedChars, character);
        int maxAllowed = MAX_COUNTS.getOrDefault(character, 4);
        return currentCount < maxAllowed;
    }

    // 构建最终字符串，确保严格排序和数量限制
    private static String buildFinalString(List<String> chars) {
        if (chars.isEmpty()) {
            return "";
        }

        // 统计字符数量
        Map<String, Integer> countMap = new HashMap<>();
        for (String card : chars) {
            countMap.put(card, countMap.getOrDefault(card, 0) + 1);
        }

        // 按照扑克牌顺序构建结果，严格应用数量限制
        StringBuilder result = new StringBuilder();
        for (String card : CARD_ORDER) {
            int count = countMap.getOrDefault(card, 0);
            int maxAllowed = MAX_COUNTS.getOrDefault(card, 4);
            count = Math.min(count, maxAllowed);
            for (int i = 0; i < count; i++) {
                result.append(card);
            }
        }

        return result.toString();
    }

    // 获取字符统计信息
    private static String getCharCounts(String result) {
        Map<Character, Integer> countMap = new HashMap<>();
        for (char c : result.toCharArray()) {
            countMap.put(c, countMap.getOrDefault(c, 0) + 1);
        }
        return countMap.toString();
    }

    // 修改预处理Tess结果方法，过滤开头的无效字符
    public static String preprocessTessResult(String tessResult) {
        if (tessResult == null) return "";

        if (tessResult.contains("\n")){
            tessResult =tessResult.split("\n")[0];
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
                    System.out.println("Debug - 移除开头无效的7");
                }
            }
        }

        return result;
    }

    private static List<String> getValidCandidates(String yoloClassName) {
        if (yoloClassName == null || yoloClassName.isEmpty()) {
            return new ArrayList<>();
        }

        List<String> validCandidates = new ArrayList<>();
        String[] candidates = yoloClassName.split(";");

        for (String candidate : candidates) {
            String mapped = SPECIAL_MAPPING.getOrDefault(candidate.trim(), candidate.trim());
            if (!mapped.isEmpty() && CARD_ORDER.contains(mapped)) {
                validCandidates.add(mapped);
            }
        }

        return validCandidates;
    }

    private static boolean isDigit(String str) {
        if (str == null || str.isEmpty()) return false;
        char c = str.charAt(0);
        return c >= '2' && c <= '9';
    }
}