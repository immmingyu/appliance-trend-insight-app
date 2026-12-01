package com.example.gajeontiming.scan;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * F-16 모델명 판별 단위 테스트 (안드로이드 없이 PC에서 바로 실행).
 * Android Studio: 이 파일을 오른쪽 클릭 > Run 'ModelNameExtractorTest'
 */
public class ModelNameExtractorTest {

    @Test
    public void 에어컨_가격표에서_모델명과_품목을_찾는다() {
        ModelNameExtractor.Result r = ModelNameExtractor.extract(
                "삼성 비스포크 무풍에어컨 갤러리\n모델명: AF17B6474TZS\n정가 2,890,000원\n220V 60Hz 17평형");
        assertEquals("AF17B6474TZS", r.candidates.get(0));
        assertEquals("에어컨", r.category);
    }

    @Test
    public void 괄호_안의_모델명도_찾는다() {
        ModelNameExtractor.Result r = ModelNameExtractor.extract(
                "LG 디오스 오브제컬렉션 냉장고 (M874GBB031)\n용량 870L 1등급");
        assertEquals("M874GBB031", r.candidates.get(0));
        assertEquals("냉장고", r.category);
    }

    @Test
    public void 하이픈이_있는_모델명을_찾는다() {
        ModelNameExtractor.Result r = ModelNameExtractor.extract(
                "쿠쿠 IH전기압력밥솥 CRP-LHTR0610FW 6인용\n소비전력 1,090W");
        assertEquals("CRP-LHTR0610FW", r.candidates.get(0));
    }

    @Test
    public void 한글이_붙어_있어도_모델명만_떼어낸다() {
        ModelNameExtractor.Result r = ModelNameExtractor.extract("모델명AF17B6474TZS 에어컨");
        assertEquals("AF17B6474TZS", r.candidates.get(0));
    }

    @Test
    public void 전화번호_무게_전력_주소는_모델명이_아니다() {
        ModelNameExtractor.Result r = ModelNameExtractor.extract(
                "www.samsung.com 고객센터 1588-3366 5KG 1500W 220V 2026.11.12");
        assertTrue(r.candidates.isEmpty());
        assertNull(r.category);
    }

    @Test
    public void 모델명_규칙() {
        assertTrue(ModelNameExtractor.isModelLike("AF17B6474TZS"));
        assertFalse(ModelNameExtractor.isModelLike("ABCDEF"));      // 숫자 없음
        assertFalse(ModelNameExtractor.isModelLike("1234567"));     // 영문 없음
        assertFalse(ModelNameExtractor.isModelLike("17KG"));        // 너무 짧고 단위
        assertFalse(ModelNameExtractor.isModelLike("1500KWH"));     // 단위가 붙은 숫자
    }

    @Test
    public void 결과가_없을_때_뒷자리를_줄여_본다() {
        assertEquals(java.util.Arrays.asList("FQ18D7DW", "FQ18D7"),
                ModelNameExtractor.shorterQueries("FQ18D7DWAN"));
        assertEquals(java.util.Arrays.asList("CRP-LHTR0610", "CRP-LHTR06"),
                ModelNameExtractor.shorterQueries("CRP-LHTR0610FW"));
        assertTrue(ModelNameExtractor.shorterQueries("HW500").isEmpty());   // 6자 미만은 줄이지 않음
    }

    @Test
    public void 상품_제목에서_모델명만_뽑는다() {
        assertEquals("AF60F17D11GS", ModelNameExtractor.modelFromTitle("삼성전자 AI Q9000 AF60F17D11GS"));
        assertEquals("AS356NSMA",
                ModelNameExtractor.modelFromTitle("LG전자 오브제컬렉션 퓨리케어 AI 360˚ M7 AS356NSMA"));
    }

    @Test
    public void 모델명이_없거나_짧은_시리즈명뿐이면_null() {
        assertNull(ModelNameExtractor.modelFromTitle("로보락 S9 MaxV Ultra"));
        assertNull(ModelNameExtractor.modelFromTitle("모바 P70 Pro Ultra"));
        assertNull(ModelNameExtractor.modelFromTitle("삼성 Q9000 스탠드 에어컨"));
        assertNull(ModelNameExtractor.modelFromTitle(null));
    }

    /** 매장 모드 테스트 가격표 1 (모바 P70 Pro Ultra)에서 찾은 빈틈 두 가지 */
    @Test
    public void 이름형_모델명을_읽고_흡입력_단위는_거른다() {
        ModelNameExtractor.Result r = ModelNameExtractor.extract(
                "BEST PRICE · 매장 특가\n모바 MOVA 로봇청소기\nMOVA P70 Pro Ultra\n모델명: P70 Pro Ultra\n"
                        + "549,000원\n흡입력 30,000Pa · 220V 60Hz");
        assertTrue(r.candidates.contains("P70 Pro Ultra"));
        assertFalse(r.candidates.contains("000PA"));          // 30,000Pa 가 쉼표에서 잘려 생기던 가짜 후보
        assertEquals("로봇청소기", r.category);
    }

    @Test
    public void 흡입력_단위가_붙은_숫자는_모델명이_아니다() {
        assertTrue(ModelNameExtractor.extract("흡입력 30,000Pa 12kPa").candidates.isEmpty());
    }

    @Test
    public void 다른_이름형_모델명도_읽는다() {
        assertEquals("S9 MaxV Ultra", ModelNameExtractor.nameModels("로보락 S9 MaxV Ultra 로봇청소기").get(0));
        assertTrue(ModelNameExtractor.nameModels("220V 60Hz 1500W").isEmpty());   // 단위는 이름이 아니다
        assertTrue(ModelNameExtractor.nameModels("모델 P70").isEmpty());          // 짧은 이름 하나만은 너무 흐리다
    }
}
