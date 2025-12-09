package com.conbaob.cardrecord.orc;

import com.conbaob.cardrecord.beans.orc.DetectionResult;

import java.util.*;

public class ResultCorrector_CP {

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

        // 5. 第三阶段：构建最终结果（按照牌型规则排序）
        String intermediateResult = buildFinalString(selectedChars);

        String finalResult = applyTessAlignmentCorrection(intermediateResult, cleanTess, yoloResults);

        // 6. 新增阶段：牌型校验和修正
        finalResult = validateAndCorrectCardPattern(finalResult);

        System.out.println("Debug - 最终结果: " + finalResult);
        System.out.println("Debug - 字符统计: " + getCharCounts(finalResult));
        return finalResult;
    }

    // 按照牌型规则构建最终字符串
    private static String buildFinalString(List<String> chars) {
        if (chars.isEmpty()) {
            return "";
        }

        // 统计字符数量
        Map<String, Integer> countMap = new HashMap<>();
        for (String card : chars) {
            countMap.put(card, countMap.getOrDefault(card, 0) + 1);
        }

        // 按照牌型规则排序：先按张数降序，张数相同按牌值降序
        List<CardGroup> cardGroups = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : countMap.entrySet()) {
            cardGroups.add(new CardGroup(entry.getKey(), entry.getValue()));
        }

        // 排序：先按张数降序，张数相同按牌值降序
        cardGroups.sort((g1, g2) -> {
            if (g2.count != g1.count) {
                return g2.count - g1.count; // 张数降序
            }
            return Integer.compare(CARD_ORDER.indexOf(g1.card), CARD_ORDER.indexOf(g2.card)); // 牌值降序
        });

        // 构建结果字符串
        StringBuilder result = new StringBuilder();
        for (CardGroup group : cardGroups) {
            for (int i = 0; i < group.count; i++) {
                result.append(group.card);
            }
        }

        return result.toString();
    }

    // 牌组类
    private static class CardGroup {
        String card;
        int count;

        public CardGroup(String card, int count) {
            this.card = card;
            this.count = count;
        }
    }

    // 牌型校验和修正
    private static String validateAndCorrectCardPattern(String result) {
        if (result == null || result.isEmpty() || result.length() == 1) {
            return result; // 单张牌不需要修正
        }

        System.out.println("Debug - 开始牌型校验: " + result);

        // 分析牌型
        CardPattern pattern = analyzeCardPattern(result);

        if (pattern.isValid()) {
            System.out.println("Debug - 牌型有效: " + pattern.getType());
            return result;
        } else {
            System.out.println("Debug - 牌型无效，尝试修正");
            String corrected = correctCardPattern(result, pattern);
            System.out.println("Debug - 修正后: " + corrected);
            return corrected;
        }
    }

    // 分析牌型
    private static CardPattern analyzeCardPattern(String cards) {
        if (cards == null || cards.isEmpty()) {
            return new CardPattern(CardPatternType.INVALID, cards);
        }

        // 统计字符频率和分组
        Map<String, Integer> freqMap = new HashMap<>();
        for (char c : cards.toCharArray()) {
            String card = String.valueOf(c);
            freqMap.put(card, freqMap.getOrDefault(card, 0) + 1);
        }

        // 按频率分组
        Map<Integer, List<String>> freqGroups = new HashMap<>();
        for (Map.Entry<String, Integer> entry : freqMap.entrySet()) {
            int freq = entry.getValue();
            freqGroups.computeIfAbsent(freq, k -> new ArrayList<>()).add(entry.getKey());
        }

        // 按牌值排序每组（降序）
        for (List<String> group : freqGroups.values()) {
            group.sort((a, b) -> Integer.compare(CARD_ORDER.indexOf(a), CARD_ORDER.indexOf(b)));
        }

        int totalCards = cards.length();

        // 检查单张
        if (totalCards == 1) {
            return new CardPattern(CardPatternType.SINGLE, cards);
        }

        // 检查对子
        if (totalCards == 2 && freqGroups.containsKey(2) && freqGroups.get(2).size() == 1) {
            return new CardPattern(CardPatternType.PAIR, cards);
        }

        // 检查连续对子
        if (totalCards % 2 == 0 && freqGroups.containsKey(2) &&
                freqGroups.get(2).size() == totalCards / 2 &&
                isConsecutiveCards(freqGroups.get(2))) {
            return new CardPattern(CardPatternType.CONSECUTIVE_PAIRS, cards);
        }

        // 检查三张
        if (totalCards == 3 && freqGroups.containsKey(3) && freqGroups.get(3).size() == 1) {
            return new CardPattern(CardPatternType.TRIPLE, cards);
        }

        // 检查三带一
        if (totalCards == 4 && freqGroups.containsKey(3) && freqGroups.get(3).size() == 1 &&
                freqGroups.containsKey(1) && freqGroups.get(1).size() == 1) {
            return new CardPattern(CardPatternType.TRIPLE_WITH_ONE, cards);
        }

        // 检查三带二
        if (totalCards == 5 && freqGroups.containsKey(3) && freqGroups.get(3).size() == 1 &&
                freqGroups.containsKey(2) && freqGroups.get(2).size() == 1) {
            return new CardPattern(CardPatternType.TRIPLE_WITH_TWO, cards);
        }

        // 检查连续三张
        if (freqGroups.containsKey(3) && !freqGroups.containsKey(1) && !freqGroups.containsKey(2) &&
                freqGroups.get(3).size() >= 2 && isConsecutiveCards(freqGroups.get(3))) {
            return new CardPattern(CardPatternType.CONSECUTIVE_TRIPLES, cards);
        }

        // 检查连续三张带牌
        if (freqGroups.containsKey(3) && freqGroups.get(3).size() >= 2 &&
                isConsecutiveCards(freqGroups.get(3))) {
            // 检查带牌是否一致
            List<String> attachedCards = new ArrayList<>();
            if (freqGroups.containsKey(1)) attachedCards.addAll(freqGroups.get(1));
            if (freqGroups.containsKey(2)) {
                for (String card : freqGroups.get(2)) {
                    attachedCards.add(card);
                    attachedCards.add(card); // 对子算作两张
                }
            }

            if (isSameCountAttachedCards(attachedCards, freqGroups.get(3).size())) {
                return new CardPattern(CardPatternType.CONSECUTIVE_TRIPLES_WITH_ATTACHED, cards);
            }
        }

        // 检查四张
        if (totalCards == 4 && freqGroups.containsKey(4) && freqGroups.get(4).size() == 1) {
            return new CardPattern(CardPatternType.QUADRUPLE, cards);
        }

        // 检查四带二
        if (totalCards == 6 && freqGroups.containsKey(4) && freqGroups.get(4).size() == 1) {
            // 检查带牌：两个单张或一个对子
            if ((freqGroups.containsKey(1) && freqGroups.get(1).size() == 2) ||
                    (freqGroups.containsKey(2) && freqGroups.get(2).size() == 1)) {
                return new CardPattern(CardPatternType.QUADRUPLE_WITH_TWO, cards);
            }
        }

        // 检查五张以上顺子
        if (totalCards >= 5 && isConsecutiveSequence(cards)) {
            return new CardPattern(CardPatternType.SEQUENCE, cards);
        }

        // 检查最高张数是否连续
        if (!isHighestCountConsecutive(freqGroups)) {
            return new CardPattern(CardPatternType.INVALID, cards);
        }

        return new CardPattern(CardPatternType.VALID_COMBINATION, cards);
    }

    // 检查最高张数的牌是否连续
    private static boolean isHighestCountConsecutive(Map<Integer, List<String>> freqGroups) {
        if (freqGroups.isEmpty()) return true;

        // 找到最高张数
        int maxCount = freqGroups.keySet().stream().max(Integer::compareTo).orElse(0);
        List<String> highestCountCards = freqGroups.get(maxCount);

        if (highestCountCards == null || highestCountCards.size() <= 1) {
            return true; // 只有一个最高张数的牌，不需要连续检查
        }

        // 检查最高张数的牌是否连续
        return isConsecutiveCards(highestCountCards);
    }

    // 牌型修正
    private static String correctCardPattern(String cards, CardPattern pattern) {
        Map<String, Integer> freqMap = new HashMap<>();
        for (char c : cards.toCharArray()) {
            String card = String.valueOf(c);
            freqMap.put(card, freqMap.getOrDefault(card, 0) + 1);
        }

        // 按频率分组
        Map<Integer, List<String>> freqGroups = new HashMap<>();
        for (Map.Entry<String, Integer> entry : freqMap.entrySet()) {
            int freq = entry.getValue();
            freqGroups.computeIfAbsent(freq, k -> new ArrayList<>()).add(entry.getKey());
        }

        // 尝试常见修正模式

        // 模式1: 88344 -> 88844 (将对子升级为三张)
        if (cards.length() == 5 && freqGroups.containsKey(2) && freqGroups.get(2).size() == 2) {
            List<String> pairs = freqGroups.get(2);
            if (pairs.size() == 2) {
                // 选择较大的对子升级为三张
                String upgradeCard = getHigherCard(pairs);
                return upgradeToTriple(cards, upgradeCard);
            }
        }

        // 模式2: 999383 -> 999888 (将单张升级为三张形成连续三张)
        if (cards.length() == 6 && freqGroups.containsKey(3) && freqGroups.get(3).size() == 1) {
            String tripleCard = freqGroups.get(3).get(0);
            int tripleIndex = CARD_ORDER.indexOf(tripleCard);

            // 寻找可以形成连续三张的牌
            for (String card : freqMap.keySet()) {
                if (!card.equals(tripleCard) && freqMap.get(card) >= 2) {
                    int cardIndex = CARD_ORDER.indexOf(card);
                    if (Math.abs(cardIndex - tripleIndex) == 1) {
                        return formConsecutiveTriples(cards, tripleCard, card);
                    }
                }
            }
        }

        // 模式3: 修正最高张数不连续的问题
        if (!isHighestCountConsecutive(freqGroups)) {
            String corrected = correctNonConsecutiveHighestCount(cards, freqGroups);
            if (!corrected.equals(cards)) {
                return corrected;
            }
        }

        // 默认修正：按照牌型规则重新排序
        return buildFinalString(Arrays.asList(cards.split("")));
    }

    // 修正最高张数不连续的问题
    private static String correctNonConsecutiveHighestCount(String cards, Map<Integer, List<String>> freqGroups) {
        if (freqGroups.isEmpty()) return cards;

        // 找到最高张数
        int maxCount = freqGroups.keySet().stream().max(Integer::compareTo).orElse(0);
        List<String> highestCountCards = freqGroups.get(maxCount);

        if (highestCountCards == null || highestCountCards.size() <= 1) {
            return cards;
        }

        // 如果最高张数不连续，尝试调整
        if (!isConsecutiveCards(highestCountCards)) {
            // 按照牌值排序
            highestCountCards.sort((a, b) -> Integer.compare(CARD_ORDER.indexOf(a), CARD_ORDER.indexOf(b)));

            // 构建新的最高张数组（选择连续的部分）
            List<String> consecutiveGroup = new ArrayList<>();
            consecutiveGroup.add(highestCountCards.get(0));

            for (int i = 1; i < highestCountCards.size(); i++) {
                String current = highestCountCards.get(i);
                String previous = consecutiveGroup.get(consecutiveGroup.size() - 1);

                int currentIndex = CARD_ORDER.indexOf(current);
                int previousIndex = CARD_ORDER.indexOf(previous);

                if (currentIndex == previousIndex - 1) {
                    consecutiveGroup.add(current);
                } else {
                    break; // 不再连续
                }
            }

            // 重新构建牌组
            return rebuildCardsWithConsecutiveGroup(cards, freqGroups, maxCount, consecutiveGroup);
        }

        return cards;
    }

    // 使用连续组重新构建牌组
    private static String rebuildCardsWithConsecutiveGroup(String cards, Map<Integer, List<String>> freqGroups,
                                                           int maxCount, List<String> consecutiveGroup) {
        StringBuilder result = new StringBuilder();

        // 添加连续的最高张数组
        for (String card : consecutiveGroup) {
            for (int i = 0; i < maxCount; i++) {
                result.append(card);
            }
        }

        // 添加其他牌
        for (Map.Entry<Integer, List<String>> entry : freqGroups.entrySet()) {
            int count = entry.getKey();
            for (String card : entry.getValue()) {
                if (!consecutiveGroup.contains(card)) {
                    for (int i = 0; i < count; i++) {
                        result.append(card);
                    }
                }
            }
        }

        return result.toString();
    }

    // 将对子升级为三张
    private static String upgradeToTriple(String cards, String upgradeCard) {
        StringBuilder result = new StringBuilder();
        int upgradeCount = 0;

        for (char c : cards.toCharArray()) {
            String card = String.valueOf(c);
            if (card.equals(upgradeCard) && upgradeCount < 3) {
                result.append(card);
                upgradeCount++;
            } else if (!card.equals(upgradeCard)) {
                result.append(card);
            }
        }

        return result.toString();
    }

    // 形成连续三张
    private static String formConsecutiveTriples(String cards, String triple1, String triple2) {
        StringBuilder result = new StringBuilder();

        // 添加第一个三张
        for (int i = 0; i < 3; i++) {
            result.append(triple1);
        }

        // 添加第二个三张
        for (int i = 0; i < 3; i++) {
            result.append(triple2);
        }

        return result.toString();
    }

    // 获取较大的牌
    private static String getHigherCard(List<String> cards) {
        return cards.stream()
                .min((a, b) -> Integer.compare(CARD_ORDER.indexOf(a), CARD_ORDER.indexOf(b)))
                .orElse(cards.get(0));
    }

    // 检查是否是连续牌
    private static boolean isConsecutiveCards(List<String> cards) {
        if (cards.size() < 2) return true;

        List<String> sorted = new ArrayList<>(cards);
        sorted.sort((a, b) -> Integer.compare(CARD_ORDER.indexOf(a), CARD_ORDER.indexOf(b)));

        for (int i = 1; i < sorted.size(); i++) {
            int prevIndex = CARD_ORDER.indexOf(sorted.get(i - 1));
            int currIndex = CARD_ORDER.indexOf(sorted.get(i));
            if (currIndex != prevIndex - 1) {
                return false;
            }
        }
        return true;
    }

    // 检查是否是连续序列（顺子）
    private static boolean isConsecutiveSequence(String cards) {
        if (cards.length() < 5) return false;

        Set<String> uniqueCards = new HashSet<>();
        for (char c : cards.toCharArray()) {
            uniqueCards.add(String.valueOf(c));
        }

        List<String> sorted = new ArrayList<>(uniqueCards);
        sorted.sort((a, b) -> Integer.compare(CARD_ORDER.indexOf(a), CARD_ORDER.indexOf(b)));

        if (sorted.size() != cards.length()) return false; // 有重复牌，不是顺子

        for (int i = 1; i < sorted.size(); i++) {
            int prevIndex = CARD_ORDER.indexOf(sorted.get(i - 1));
            int currIndex = CARD_ORDER.indexOf(sorted.get(i));
            if (currIndex != prevIndex - 1) {
                return false;
            }
        }
        return true;
    }

    // 检查带牌数量是否一致
    private static boolean isSameCountAttachedCards(List<String> attachedCards, int tripleCount) {
        if (attachedCards.isEmpty()) return true;

        // 检查所有带牌是否数量相同
        Map<String, Integer> attachedFreq = new HashMap<>();
        for (String card : attachedCards) {
            attachedFreq.put(card, attachedFreq.getOrDefault(card, 0) + 1);
        }

        int firstCount = -1;
        for (int count : attachedFreq.values()) {
            if (firstCount == -1) {
                firstCount = count;
            } else if (count != firstCount) {
                return false;
            }
        }

        return attachedFreq.size() == tripleCount;
    }

    // 牌型枚举
    private enum CardPatternType {
        SINGLE,                 // 单张
        SEQUENCE,               // 顺子
        PAIR,                   // 对子
        CONSECUTIVE_PAIRS,      // 连续对子
        TRIPLE,                 // 三张
        TRIPLE_WITH_ONE,        // 三带一
        TRIPLE_WITH_TWO,        // 三带二
        CONSECUTIVE_TRIPLES,    // 连续三张
        CONSECUTIVE_TRIPLES_WITH_ATTACHED, // 连续三张带牌
        QUADRUPLE,              // 四张
        QUADRUPLE_WITH_TWO,     // 四带二
        VALID_COMBINATION,      // 有效组合
        INVALID                 // 无效牌型
    }

    // 牌型类
    private static class CardPattern {
        private final CardPatternType type;
        private final String cards;

        public CardPattern(CardPatternType type, String cards) {
            this.type = type;
            this.cards = cards;
        }

        public boolean isValid() {
            return type != CardPatternType.INVALID;
        }

        public CardPatternType getType() {
            return type;
        }

        public String getCards() {
            return cards;
        }
    }

    // 以下是原 ResultCorrector 的方法，保持不变
    private static String applyTessAlignmentCorrection(String intermediateResult, String cleanTess, List<DetectionResult> yoloResults) {
        if (intermediateResult.isEmpty() || cleanTess.isEmpty()) {
            return intermediateResult;
        }

        char[] resultChars = intermediateResult.toCharArray();

        System.out.println("Debug - 开始二次修正: 初步结果=" + intermediateResult + ", Tess=" + cleanTess);

        int startIndex = findBestStartIndex(intermediateResult, cleanTess);
        int tessIndex = startIndex;
        int resultIndex = 0;

        System.out.println("Debug - 对齐起始位置: resultIndex=" + resultIndex + ", tessIndex=" + tessIndex);

        while (resultIndex < resultChars.length && tessIndex < cleanTess.length()) {
            char resultChar = resultChars[resultIndex];
            char tessChar = cleanTess.charAt(tessIndex);

            if (resultChar == tessChar) {
                resultIndex++;
                tessIndex++;
                continue;
            }

            if (shouldUseTessCharImproved(yoloResults, resultIndex, resultChar, tessChar, resultChars, intermediateResult, cleanTess)) {
                System.out.println("Debug - 二次修正: 位置 " + resultIndex + " " + resultChar + " -> " + tessChar + " (Tess字符更优)");
                resultChars[resultIndex] = tessChar;
                resultIndex++;
                tessIndex++;
            } else {
                if (isCurrentCharDefinitelyWrong(resultChars, resultIndex, String.valueOf(resultChar)) &&
                        isValidSortingPosition(resultChars, resultIndex, String.valueOf(tessChar))) {
                    System.out.println("Debug - 二次修正: 位置 " + resultIndex + " " + resultChar + " -> " + tessChar + " (当前字符明显错误)");
                    resultChars[resultIndex] = tessChar;
                    resultIndex++;
                    tessIndex++;
                } else {
                    if (canSkipTessChar(intermediateResult, cleanTess, resultIndex, tessIndex)) {
                        tessIndex++;
                    } else if (canSkipResultChar(intermediateResult, cleanTess, resultIndex, tessIndex)) {
                        resultIndex++;
                    } else {
                        tessIndex++;
                    }
                }
            }
        }

        String correctedResult = new String(resultChars);
        System.out.println("Debug - 二次修正后: " + correctedResult);

        return ensureStrictSorting(correctedResult);
    }

    private static String ensureStrictSorting(String result) {
        // 使用新的牌型排序规则
        return buildFinalString(Arrays.asList(result.split("")));
    }

    private static int findBestStartIndex(String result, String tess) {
        for (int i = 0; i < Math.min(result.length(), tess.length()); i++) {
            if (result.charAt(i) == tess.charAt(i)) {
                return i;
            }
        }

        char firstResultChar = result.charAt(0);
        for (int i = 0; i < tess.length(); i++) {
            if (tess.charAt(i) == firstResultChar) {
                return i;
            }
        }

        return 0;
    }

    private static boolean shouldUseTessCharImproved(List<DetectionResult> yoloResults, int position,
                                                     char currentChar, char tessChar, char[] resultChars,
                                                     String intermediateResult, String cleanTess) {
        String tessCharStr = String.valueOf(tessChar);
        String currentCharStr = String.valueOf(currentChar);

        boolean inYoloCandidates = isCharInYoloCandidates(yoloResults, position, tessCharStr);
        boolean validSorting = isValidSortingPosition(resultChars, position, tessCharStr);
        boolean currentCharWrong = isCurrentCharDefinitelyWrong(resultChars, position, currentCharStr);
        boolean contextReasonable = isContextReasonable(intermediateResult, cleanTess, position, tessCharStr);

        System.out.println("Debug - 位置 " + position + ": 当前=" + currentCharStr + ", Tess=" + tessCharStr +
                ", 在YOLO中=" + inYoloCandidates +
                ", 排序有效=" + validSorting +
                ", 当前字符错误=" + currentCharWrong +
                ", 上下文合理=" + contextReasonable);

        if (inYoloCandidates && validSorting) {
            return true;
        }

        if (currentCharWrong && validSorting && contextReasonable) {
            return true;
        }

        return false;
    }

    private static boolean isCurrentCharDefinitelyWrong(char[] resultChars, int position, String currentChar) {
        int currentIndex = CARD_ORDER.indexOf(currentChar);
        if (currentIndex == -1) return true;

        if (position > 0) {
            String prevChar = String.valueOf(resultChars[position - 1]);
            int prevIndex = CARD_ORDER.indexOf(prevChar);
            if (currentIndex > prevIndex + 3) {
                System.out.println("Debug - 当前字符 " + currentChar + " 严重违反前序: " + prevChar);
                return true;
            }
        }

        if (position < resultChars.length - 1) {
            String nextChar = String.valueOf(resultChars[position + 1]);
            int nextIndex = CARD_ORDER.indexOf(nextChar);
            if (currentIndex < nextIndex - 3) {
                System.out.println("Debug - 当前字符 " + currentChar + " 严重违反后序: " + nextChar);
                return true;
            }
        }

        return false;
    }

    private static boolean isContextReasonable(String result, String tess, int position, String tessChar) {
        if (position > 0 && position < result.length() - 1) {
            String resultContext = result.substring(position - 1, position + 2);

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

    private static boolean canSkipTessChar(String result, String tess, int resultIndex, int tessIndex) {
        if (tessIndex + 1 >= tess.length()) return false;
        return result.charAt(resultIndex) == tess.charAt(tessIndex + 1);
    }

    private static boolean canSkipResultChar(String result, String tess, int resultIndex, int tessIndex) {
        if (resultIndex + 1 >= result.length()) return false;
        return result.charAt(resultIndex + 1) == tess.charAt(tessIndex);
    }

    private static boolean shouldUseTessChar(List<DetectionResult> yoloResults, int position,
                                             char currentChar, char tessChar, char[] resultChars) {
        String tessCharStr = String.valueOf(tessChar);

        boolean inYoloCandidates = isCharInYoloCandidates(yoloResults, position, tessCharStr);
        boolean validSorting = isValidSortingPosition(resultChars, position, tessCharStr);
        boolean currentCharWrong = isCurrentCharWrong(resultChars, position, String.valueOf(currentChar));

        System.out.println("Debug - 位置 " + position + ": Tess字符=" + tessCharStr +
                ", 在YOLO中=" + inYoloCandidates +
                ", 排序有效=" + validSorting +
                ", 当前字符错误=" + currentCharWrong);

        if (inYoloCandidates && validSorting) {
            return true;
        }

        if (currentCharWrong && validSorting) {
            return true;
        }

        return false;
    }

    private static boolean isCharInYoloCandidates(List<DetectionResult> yoloResults, int position, String character) {
        if (position < 0 || position >= yoloResults.size()) {
            return false;
        }

        DetectionResult result = yoloResults.get(position);
        List<String> candidates = getValidCandidates(result.className);
        return candidates.contains(character);
    }

    private static boolean isValidSortingPosition(char[] resultChars, int position, String tessChar) {
        int tessIndex = CARD_ORDER.indexOf(tessChar);
        if (tessIndex == -1) return false;

        if (position > 0) {
            String prevChar = String.valueOf(resultChars[position - 1]);
            int prevIndex = CARD_ORDER.indexOf(prevChar);
            if (tessIndex > prevIndex) {
                return false;
            }
        }

        if (position < resultChars.length - 1) {
            String nextChar = String.valueOf(resultChars[position + 1]);
            int nextIndex = CARD_ORDER.indexOf(nextChar);
            if (tessIndex < nextIndex) {
                return false;
            }
        }

        return true;
    }

    private static boolean isCurrentCharWrong(char[] resultChars, int position, String currentChar) {
        int currentIndex = CARD_ORDER.indexOf(currentChar);

        if (position > 0) {
            String prevChar = String.valueOf(resultChars[position - 1]);
            int prevIndex = CARD_ORDER.indexOf(prevChar);
            if (currentIndex > prevIndex + 2) {
                return true;
            }
        }

        if (position < resultChars.length - 1) {
            String nextChar = String.valueOf(resultChars[position + 1]);
            int nextIndex = CARD_ORDER.indexOf(nextChar);
            if (currentIndex < nextIndex - 2) {
                return true;
            }
        }

        return false;
    }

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

            if (tessIndex < cleanTess.length() && selectedChar.equals(String.valueOf(cleanTess.charAt(tessIndex)))) {
                tessIndex++;
                System.out.println("Debug - 位置 " + i + ": Tess索引前进到 " + tessIndex);
            }
        }

        return selectedChars;
    }

    private static String selectSingleCharacter(List<String> yoloCandidates, String cleanTess,
                                                int tessIndex, List<String> selectedChars, int position) {
        if (tessIndex < cleanTess.length()) {
            String tessChar = String.valueOf(cleanTess.charAt(tessIndex));
            if (yoloCandidates.contains(tessChar) && canAddCharacter(tessChar, selectedChars)) {
                System.out.println("Debug - 位置 " + position + ": 严格匹配Tess字符 " + tessChar);
                return tessChar;
            }
        }

        for (String candidate : yoloCandidates) {
            if (canAddCharacter(candidate, selectedChars)) {
                System.out.println("Debug - 位置 " + position + ": 使用YOLO候选 " + candidate);
                return candidate;
            }
        }

        String defaultChoice = yoloCandidates.get(0);
        System.out.println("Debug - 位置 " + position + ": 使用默认候选 " + defaultChoice);
        return defaultChoice;
    }

    private static List<String> applyVeryConservativeCorrection(List<String> selectedChars, List<DetectionResult> yoloResults) {
        List<String> correctedChars = new ArrayList<>(selectedChars);

        for (int i = 0; i < correctedChars.size(); i++) {
            String currentChar = correctedChars.get(i);

            if (CONFUSION_PAIRS.containsKey(currentChar)) {
                String alternativeChar = CONFUSION_PAIRS.get(currentChar);

                boolean currentCharValid = isCharValidInSequence(correctedChars, i, currentChar);

                if (currentCharValid) {
                    System.out.println("Debug - 位置 " + i + ": 原字符 " + currentChar + " 符合排序，保持原字符");
                    continue;
                }

                if (isCharDefinitelyWrong(correctedChars, i, currentChar) &&
                        wouldSignificantlyImprove(correctedChars, i, currentChar, alternativeChar, yoloResults)) {
                    correctedChars.set(i, alternativeChar);
                    System.out.println("Debug - 容错修正: 位置 " + i + " " + currentChar + " -> " + alternativeChar + " (原字符明显错误)");
                }
            }
        }

        return correctedChars;
    }

    private static boolean isCharValidInSequence(List<String> chars, int position, String currentChar) {
        if (chars.size() <= 1) {
            return true;
        }

        int currentIndex = CARD_ORDER.indexOf(currentChar);

        if (position > 0) {
            String prevChar = chars.get(position - 1);
            int prevIndex = CARD_ORDER.indexOf(prevChar);

            if (currentIndex <= prevIndex + 1) {
                return true;
            }
        }

        if (position < chars.size() - 1) {
            String nextChar = chars.get(position + 1);
            int nextIndex = CARD_ORDER.indexOf(nextChar);

            if (currentIndex >= nextIndex - 1) {
                return true;
            }
        }

        if (isReasonableRepeat(chars, position, currentChar)) {
            return true;
        }

        return false;
    }

    private static boolean isReasonableRepeat(List<String> chars, int position, String currentChar) {
        if (position <= 0) {
            return false;
        }

        String prevChar = chars.get(position - 1);

        if (currentChar.equals(prevChar)) {
            return true;
        }

        if (position >= 2) {
            String prevPrevChar = chars.get(position - 2);
            if (currentChar.equals(prevPrevChar) && currentChar.equals(prevChar)) {
                return true;
            }
        }

        return false;
    }

    private static boolean isCharDefinitelyWrong(List<String> chars, int position, String currentChar) {
        if (chars.size() <= 1) {
            return false;
        }

        int currentIndex = CARD_ORDER.indexOf(currentChar);

        if (isIsolatedAnomaly(chars, position, currentChar)) {
            return true;
        }

        if (position > 0) {
            String prevChar = chars.get(position - 1);
            int prevIndex = CARD_ORDER.indexOf(prevChar);

            if (currentIndex > prevIndex + 4) {
                return true;
            }
        }

        if (position < chars.size() - 1) {
            String nextChar = chars.get(position + 1);
            int nextIndex = CARD_ORDER.indexOf(nextChar);

            if (currentIndex < nextIndex - 4) {
                return true;
            }
        }

        return false;
    }

    private static boolean isIsolatedAnomaly(List<String> chars, int position, String currentChar) {
        if (position <= 0 || position >= chars.size() - 1) {
            return false;
        }

        String prevChar = chars.get(position - 1);
        String nextChar = chars.get(position + 1);

        boolean currentIsDigit = isDigit(currentChar);
        boolean prevIsDigit = isDigit(prevChar);
        boolean nextIsDigit = isDigit(nextChar);

        if (prevIsDigit && nextIsDigit && !currentIsDigit) {
            return true;
        }

        if (!prevIsDigit && !nextIsDigit && currentIsDigit && !currentChar.equals("G")) {
            return true;
        }

        return false;
    }

    private static boolean wouldSignificantlyImprove(List<String> chars, int position,
                                                     String currentChar, String alternativeChar,
                                                     List<DetectionResult> yoloResults) {
        if (!isCharPossibleInOriginalYolo(yoloResults, position, alternativeChar)) {
            return false;
        }

        if (!canReplaceCharacter(chars, position, currentChar, alternativeChar)) {
            return false;
        }

        return isCharValidInSequence(chars, position, alternativeChar);
    }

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

    private static boolean canReplaceCharacter(List<String> chars, int position,
                                               String oldChar, String newChar) {
        int oldCount = 0;
        int newCount = 0;
        for (int i = 0; i < chars.size(); i++) {
            if (i == position) continue;
            String ch = chars.get(i);
            if (ch.equals(oldChar)) oldCount++;
            if (ch.equals(newChar)) newCount++;
        }

        int maxNew = MAX_COUNTS.getOrDefault(newChar, 4);
        if (newCount >= maxNew) {
            return false;
        }

        return true;
    }

    private static boolean canAddCharacter(String character, List<String> selectedChars) {
        int currentCount = Collections.frequency(selectedChars, character);
        int maxAllowed = MAX_COUNTS.getOrDefault(character, 4);
        return currentCount < maxAllowed;
    }

    private static String getCharCounts(String result) {
        Map<Character, Integer> countMap = new HashMap<>();
        for (char c : result.toCharArray()) {
            countMap.put(c, countMap.getOrDefault(c, 0) + 1);
        }
        return countMap.toString();
    }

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