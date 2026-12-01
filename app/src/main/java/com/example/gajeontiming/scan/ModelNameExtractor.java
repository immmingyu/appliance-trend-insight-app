package com.example.gajeontiming.scan;

import com.example.gajeontiming.model.Categories;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * F-16 사진에서 읽은 글자 중 "모델명처럼 생긴 것"을 골라낸다.
 * 안드로이드에 의존하지 않는 순수 Java라서 JUnit으로 바로 테스트할 수 있다.
 *
 * 모델명 판별 규칙
 *   1) 영문 대문자 · 숫자 · 하이픈(-) · 밑줄(_) · 슬래시(/) · 점(.)으로만 이루어짐
 *   2) 길이 5~20자
 *   3) 영문과 숫자가 둘 다 들어 있음 (예: AF17B6474TZS, RF85C9101AP, CRP-LHTR0610FW)
 *   4) 가격 · 용량 · 날짜처럼 보이는 것은 제외 (예: 1,290,000 / 220V / 2026.11.12 / 17.3KG)
 * 점수: 길이가 길수록, 숫자와 영문이 고르게 섞일수록, 하이픈이 있을수록 앞으로
 */
public final class ModelNameExtractor {

    private static final Pattern ALLOWED = Pattern.compile("^[A-Z0-9\\-_/.]{5,20}$");
    private static final Pattern HAS_LETTER = Pattern.compile("[A-Z]");
    private static final Pattern HAS_DIGIT = Pattern.compile("[0-9]");
    /** 단위가 붙은 숫자: 220V, 60HZ, 17KG, 1500W, 300L, 55INCH, 5KWH 등 */
    private static final Pattern UNIT_ONLY = Pattern.compile(
            "^[0-9.,/\\-]+(V|HZ|KG|G|W|KW|KWH|L|ML|MM|CM|M|INCH|IN|DB|RPM|EA|P|K|PA|KPA)$");
    /** 날짜 · 시간 */
    private static final Pattern DATE_LIKE = Pattern.compile("^\\d{2,4}[.\\-/]\\d{1,2}([.\\-/]\\d{1,2})?$");

    /**
     * 이름형 모델명: 코드 없이 "P70 Pro Ultra", "S9 MaxV Ultra"처럼 파는 제품.
     * 영문 1~3자 + 숫자 1~3자(+영문 1자)로 된 짧은 이름 뒤에, 같은 줄의 영문 단어를 최대 3개까지 붙인다.
     * 매장 모드 테스트(모바 P70 Pro Ultra 가격표)에서 코드형만 읽던 빈틈을 찾아 추가했다.
     */
    private static final Pattern NAME_MODEL = Pattern.compile(
            "(?<![A-Za-z0-9])([A-Za-z]{1,3}[0-9]{1,3}[A-Za-z]?)((?:[ ]+[A-Za-z][A-Za-z0-9+]{0,9}){0,3})(?![A-Za-z0-9])");

    private ModelNameExtractor() { }

    /** 결과: 모델명 후보(점수 높은 순)와 글자에서 찾은 품목 이름 */
    public static class Result {
        public final List<String> candidates;
        public final String category;     // 못 찾으면 null

        Result(List<String> candidates, String category) {
            this.candidates = candidates;
            this.category = category;
        }
    }

    public static Result extract(String recognizedText) {
        if (recognizedText == null) return new Result(new ArrayList<>(), null);

        Map<String, Integer> scored = new LinkedHashMap<>();
        // 공백 · 줄바꿈 · 괄호 · 콜론 · 쉼표 등으로 나눈다 (하이픈 · 슬래시 · 점은 모델명에 쓰여서 남긴다)
        for (String raw : recognizedText.split("[\\s()\\[\\]{}:;,'\"·|]+")) {
            String token = normalize(raw);
            if (!isModelLike(token)) continue;
            int score = score(token);
            Integer prev = scored.get(token);
            if (prev == null || prev < score) scored.put(token, score);
        }

        List<Map.Entry<String, Integer>> entries = new ArrayList<>(scored.entrySet());
        entries.sort((a, b) -> b.getValue() - a.getValue());
        List<String> candidates = new ArrayList<>();
        for (Map.Entry<String, Integer> e : entries) {
            candidates.add(e.getKey());
            if (candidates.size() == 5) break;    // 후보는 최대 5개
        }
        // 코드형 뒤에 이름형 모델명 (예: "P70 Pro Ultra"). 코드형이 하나도 없을 때 특히 쓸모 있다
        for (String name : nameModels(recognizedText)) {
            if (candidates.size() == 5) break;
            if (!candidates.contains(name)) candidates.add(name);
        }
        return new Result(candidates, Categories.detect(recognizedText));
    }

    /**
     * 이름형 모델명 후보들. 줄마다 찾고, 영문 단어가 더 많이 붙은(더 구체적인) 것을 앞에 둔다.
     * 단위가 붙은 숫자(220V · 60Hz)는 영문으로 시작하지 않으므로 자연히 빠진다.
     */
    static List<String> nameModels(String text) {
        List<String> found = new ArrayList<>();
        if (text == null) return found;
        for (String line : text.split("\\n")) {
            java.util.regex.Matcher m = NAME_MODEL.matcher(line);
            while (m.find()) {
                String head = m.group(1);
                String tail = m.group(2) == null ? "" : m.group(2).trim().replaceAll("[ ]+", " ");
                if (tail.isEmpty()) continue;                      // "P70" 하나만으로는 너무 짧아 검색이 흐려진다
                String name = head.toUpperCase(Locale.ROOT).charAt(0) + head.substring(1) + " " + tail;
                if (!found.contains(name)) found.add(name);
            }
        }
        found.sort((a, b) -> b.split(" ").length - a.split(" ").length);
        return found;
    }

    /** 앞뒤 기호를 떼고 대문자로. 글자 인식이 자주 헷갈리는 모양은 그대로 둔다 (사용자가 고칠 수 있음) */
    static String normalize(String raw) {
        String t = raw.trim().toUpperCase(Locale.ROOT);
        t = t.replaceAll("^[\\-_/.]+|[\\-_/.]+$", "");
        // "모델명AF17B6474" 처럼 한글이 붙어 있으면 한글 뒤쪽만 쓴다
        t = t.replaceAll("^.*[가-힣]", "");
        return t;
    }

    /**
     * 상품 제목에서 AI 분석 · 후기 검색에 쓸 모델명을 뽑는다. 없으면 null.
     * 제목 전체로 검색하면 "삼성", "AI" 같은 흔한 단어에 걸린 엉뚱한 글(노트북 · 안경 등)이 섞여서
     * 모델명만 보내는 편이 후기가 훨씬 정확하다.
     * Q9000 같은 짧은 시리즈명은 여러 모델에 걸리므로 8자 이상인 후보만 쓴다.
     * 예: "삼성전자 AI Q9000 AF60F17D11GS" → AF60F17D11GS, "로보락 S9 MaxV Ultra" → null
     */
    public static String modelFromTitle(String title) {
        for (String c : extract(title).candidates) {
            // 코드형만 (이름형 "S9 MaxV Ultra"는 띄어쓰기가 있어 제외 → 제목 전체로 검색하는 원래 동작 유지)
            if (c.length() >= 8 && c.indexOf(' ') < 0) return c;
        }
        return null;
    }

    /** 다른 화면에서 쓰는 이름 (검색어가 모델명처럼 생겼는지) */
    public static boolean looksLikeModel(String text) {
        return text != null && isModelLike(normalize(text));
    }

    /**
     * 검색 결과가 없을 때 넓혀 볼 검색어들. 국내 가전 모델명은 뒤쪽 글자가
     * 색상 · 판매처 · 설치 구성을 뜻하는 경우가 많아서, 뒤에서 2글자씩 줄여 본다 (최소 6자).
     * 예: FQ18D7DWAN → [FQ18D7DW, FQ18D7]
     */
    public static java.util.List<String> shorterQueries(String model) {
        java.util.List<String> result = new ArrayList<>();
        String t = normalize(model);
        for (int len = t.length() - 2; len >= 6 && result.size() < 2; len -= 2) {
            String cut = t.substring(0, len).replaceAll("[\\-_/.]+$", "");
            if (cut.length() >= 6 && !result.contains(cut)) result.add(cut);
        }
        return result;
    }

    static boolean isModelLike(String t) {
        if (!ALLOWED.matcher(t).matches()) return false;
        if (!HAS_LETTER.matcher(t).find() || !HAS_DIGIT.matcher(t).find()) return false;
        if (UNIT_ONLY.matcher(t).matches()) return false;
        if (DATE_LIKE.matcher(t).matches()) return false;
        if (t.startsWith("HTTP") || t.startsWith("WWW")) return false;
        return true;
    }

    static int score(String t) {
        int letters = 0, digits = 0;
        for (char c : t.toCharArray()) {
            if (Character.isLetter(c)) letters++;
            else if (Character.isDigit(c)) digits++;
        }
        int score = Math.min(t.length(), 14) * 2;              // 길수록 모델명일 가능성이 높다
        score += Math.min(letters, digits) * 3;                // 영문과 숫자가 고르게 섞일수록
        if (t.contains("-")) score += 4;                       // CRP-LHTR0610FW 같은 형태
        if (Character.isLetter(t.charAt(0))) score += 3;       // 대부분 영문으로 시작
        return score;
    }
}
