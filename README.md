# 가전무쌍

가전 가격이 **지금 살 만한 가격인지** 알려 주는 안드로이드 앱입니다.
매장에서 가격표 사진 한 장만 찍으면 최근 30일 가격 흐름을 바탕으로 "지금 사세요"부터 "기다리세요"까지 판단해 줍니다.

- 플랫폼: Android 7.0 (API 24) 이상
- 언어 · 도구: Java · Android Studio
- 서버: 직접 구축한 가전 데이터 API 서버 (FastAPI · `https://api-gajeon.junyoungp.dev/`)

## 주요 기능

| 기능 | 설명 |
| --- | --- |
| 매장 모드 | 가격표 사진 한 장으로 모델명 인식 → 검색 → 구매 판단까지 한 번에 (카메라 · 갤러리 · 파일) |
| 가전무쌍 점수 | 30일 평균 대비 가격, 최저가 갱신, 7일 흐름, 검색 관심도, 출시가 대비 할인으로 계산하는 0~100점 판단과 근거 |
| 트렌드 TOP10 | 관심이 높은 가전 순위와 AI가 쓴 이유 · 태그 (5위까지, "10위까지 보기") |
| 제품 검색 | 정렬, 무한 스크롤, 소모품 자동 제외, 0건이면 단계적 재검색과 다음 검색어 제안 |
| 제품 리포트 | 가격, AI 구매 분석, 실사용 후기, 관련 뉴스 |
| 구매 타이밍 | 30일 최저가 그래프, 구매 판단, 품목 평균 비교, 검색 관심도 |
| 제품 비교 | 두 제품의 최저가 · 판매처 · 리뷰 비교표와 AI 장단점 비교 |
| 모델명 스캔 | 사진 속 글자를 기기 안에서 읽어(ML Kit) 모델명 후보 제시 |
| AI 추천 · AI 상담 | 품목 · 예산 · 사용 환경별 추천, 이어지는 질문을 이해하는 대화형 상담 |
| 가격 알림 | 목표 가격 등록 · 목록 · 삭제, 도달하면 서버가 푸시 알림(FCM) |
| 오프라인 캐시 | 연결이 끊기거나 서버 오류일 때 저장된 결과와 안내 표시 |
| 회원 | 이메일 인증 가입, 카카오 · Google 로그인, 비밀번호 변경, 회원 탈퇴, 약관 동의 |
| 사업자 | 승인된 사업자의 가격 모니터 · 시장 분석 |

## 화면 구성

```
시작 → 앱 소개 → 홈 ─┬─ 매장 모드 → 구매 타이밍
                    ├─ 제품 목록 → 제품 리포트 ─┬─ 구매 타이밍 → 가격 알림 등록
                    │                            └─ 제품 비교
                    ├─ AI 추천 · AI 상담
                    ├─ 가격 알림
                    └─ 마이페이지 ─┬─ 로그인 → 회원가입
                                   └─ 사업자: 가격 모니터 · 시장 분석
```

| 화면 | 액티비티 |
| --- | --- |
| 시작 · 앱 소개 | `SplashActivity`, `OnboardingActivity` |
| 홈 | `MainActivity` |
| 제품 목록 · 리포트 | `ProductListActivity`, `ProductDetailActivity` |
| 구매 타이밍 · 비교 | `TimingActivity`, `CompareActivity` |
| 매장 모드 · 스캔 | `StoreModeActivity`, `ScanActivity` |
| AI 추천 · 상담 | `RecommendActivity`, `ChatActivity` |
| 가격 알림 | `AlertListActivity` |
| 회원 | `LoginActivity`, `SignUpActivity`, `SocialSignupActivity`, `ChangePasswordActivity`, `MyPageActivity`, `PendingApprovalActivity` |
| 사업자 | `PriceMonitorActivity`, `MarketSearchActivity`, `MarketAnalysisActivity` |

## 실행 방법

1. Android Studio에서 이 폴더를 엽니다.
2. Gradle 동기화가 끝나면 기기나 에뮬레이터를 연결하고 실행합니다.

아래 설정 파일은 보안상 저장소에 포함하지 않았습니다. 없어도 빌드와 핵심 기능은 동작하고, 해당 기능만 꺼집니다.

| 파일 | 넣는 값 | 없을 때 |
| --- | --- | --- |
| `local.properties` | `KAKAO_NATIVE_APP_KEY`, `GOOGLE_WEB_CLIENT_ID` | 카카오 · Google 로그인 버튼이 숨겨짐 |
| `app/google-services.json` | Firebase 설정 | 푸시 알림만 꺼짐 |

## 사용 기술

- 네트워크: Retrofit2 · OkHttp · Gson (OkHttp 캐시로 오프라인 표시)
- 글자 인식: ML Kit 텍스트 인식(한국어)
- 그래프 · 이미지: MPAndroidChart · Glide
- 저장: SQLite (최근 본 제품), SharedPreferences (로그인 토큰)
- 알림 · 백그라운드: Firebase Cloud Messaging · WorkManager
- 로그인: 카카오 로그인 SDK · Credential Manager(Google)

## 테스트

판단 규칙은 JUnit 단위 테스트로 검증합니다 (`app/src/test`).

```
./gradlew test
```

모델명 판별, 소모품 판별, 단계적 재검색, 검색어 제안, 가전무쌍 점수, 매장 모드 매칭, 오프라인 캐시 등 85개 사례가 있습니다.
