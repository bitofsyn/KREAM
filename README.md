# KREAM 클론코딩

한정판 리셀 플랫폼 [KREAM](https://kream.co.kr)을 따라 만든 팀 프로젝트입니다.
구매·판매 입찰로 거래가 이루어지는 쇼핑 기능과 SNS형 스타일 피드, 운영용 관리자 페이지를 구현했습니다.

![시연 영상](./img/동영상.gif)

- **개발 기간**: 2021.07.30 ~ 2021.10.31 (리팩토링 2022.01)
- **형태**: 팀 프로젝트
- **담당**: 프론트엔드 + 백엔드 (리팩토링 과정에서 Service 계층 개선 참여)

<br/>

## 기술 스택

| 구분 | 사용 기술 |
| --- | --- |
| Backend | Java, Spring Boot 2.5, Spring Security, JPA/Hibernate, QueryDSL, REST API |
| Frontend | HTML5, CSS3, JavaScript(ES6), jQuery, Ajax, axios, Thymeleaf |
| Database | Oracle |
| 외부 연동 | Mail API, SMS API, 네이버 로그인 |
| Tools | IntelliJ, Visual Studio Code, Git/GitHub |

<br/>

## 주요 기능

### 사용자 페이지
- **입찰 시스템**: 사이즈별 구매 입찰 / 판매 입찰, 즉시 구매·즉시 판매
- **시세 정보**: 상품별 최근 거래가와 평균 가격
- **상품 검색**: 브랜드·카테고리·가격 등을 조합하는 다중 필터
- **스타일(SNS)**: 게시물 등록·수정, 좋아요·댓글·팔로우, 해시태그별 모아보기
- **마이페이지**: 구매/판매 내역, 관심 상품, 프로필·주소록·결제 정보·정산 계좌 관리
- **고객센터**: 공지사항, FAQ, 1:1 문의

### 관리자 페이지
- **대시보드**: 주문·매출·회원 현황 요약
- **회원 관리**: 전체 회원 / 탈퇴 회원 / 블랙리스트
- **주문·배송 관리**: 주문 조회, 결제 확인, 배송 현황
- **상품 관리**: 상품 등록·수정, 게시 상태 관리
- **콘텐츠 관리**: 공지사항, 상품·고객 문의 답변

<br/>

## 담당 역할

### 프론트엔드
- 사용자 페이지 중 **마이페이지, 스타일, 게시판, 서비스 소개** 화면을 HTML/CSS/JS로 구현
- 공지사항, 스타일 **해시태그별 게시물 조회** 기능을 API와 연동
- **관리자 메인 대시보드**에 axios로 통계 데이터를 불러와 표시

### 백엔드 (리팩토링)
- 프로젝트 종료 후 진행한 **Service 계층 리팩토링**에 참여 ([리팩토링](#리팩토링) 참고)
- 공개 저장소 정리 과정에서 SMS·DB·메일·네이버 로그인 등 **민감한 설정값을 외부 설정 파일로 분리**하고, 하드코딩된 로컬 경로를 프로젝트 기준 경로로 수정
- API 인증·인가 누락, 계정 탈취 가능 API 등 **보안 취약점을 점검·수정**하고 접근 권한 테스트 작성 ([보안 개선](#보안-개선) 참고)

<br/>

## 프로젝트 구조

```
src/main/java/com/project/kream
├── Controller        # 페이지 라우팅(BaseController) + REST API(RestController/*)
├── Service           # 도메인별 비즈니스 로직
├── Repository        # JPA Repository, QueryDSL, Specification(다중 필터)
├── Model
│   ├── Entity        # JPA 엔티티
│   ├── request       # 요청 DTO
│   ├── response      # 응답 DTO
│   └── enumclass     # 상태·유형 enum
├── Security          # Spring Security 폼 로그인, 인증 성공/실패 핸들러
└── ifs               # 공통 CRUD 인터페이스

src/main/resources
├── templates         # Thymeleaf 화면 (board: 사용자, pages: 관리자)
└── static/lib        # CSS, JS, 이미지, 에디터 라이브러리
```

<br/>

## ERD

![ERD](./img/ERD.png)

<br/>

## 실행 환경 설정

DB 접속 정보와 외부 API 키는 저장소에 포함하지 않습니다.
예시 파일을 복사한 뒤 실제 값을 채워 넣으세요.

```bash
cp src/main/resources/application-local.properties.example src/main/resources/application-local.properties
```

| 항목 | 설명 |
| --- | --- |
| `spring.datasource.*` | Oracle DB 접속 정보 |
| `spring.mail.*` | 메일 발송 계정 |
| `sms.*` | SMS 발송 API 키와 발신 번호 |
| `naver.client-id` | 네이버 로그인 Client ID |

`application-local.properties`는 `.gitignore`에 등록되어 있어 커밋되지 않습니다.

### 테스트

테스트는 Oracle·메일·SMS 없이 인메모리 H2(Oracle 호환 모드)로 실행됩니다.

```bash
./gradlew test
```

| 테스트 | 검증 내용 |
| --- | --- |
| `ApiAccessControlTest` | 비로그인 / 본인 / 다른 회원 / 관리자별 API·페이지 접근 권한, 로그인, 회원 정보 수정 규칙 |
| `CsrfCookieFlowTest` | 실제 서버에서 쿠키로 받은 CSRF 토큰을 헤더로 돌려보내는 흐름 |
| `ImageStorageTest` | 업로드 파일 이름의 경로 조작 차단, 이미지 확장자 제한 |
| `MailServiceTest` | 임시 비밀번호 생성 규칙과 암호화 저장 |
| `PaginationTest`, `CustomerServiceTest` | 페이지 번호 묶음 계산, 이메일 마스킹 |

<br/>

## 화면 구성

### 사용자 페이지

<details open>
<summary><b>메인</b> <code>/</code></summary>

![main1](./img/main1.png)
![main2](./img/main2.png)
</details>

<details>
<summary><b>로그인</b> <code>/login</code></summary>

![login](./img/login.png)
</details>

<details>
<summary><b>상품 목록</b> <code>/search</code></summary>

![shop](./img/shop.png)
</details>

<details>
<summary><b>상품 상세 · 입찰</b> <code>/product/{id}</code>, <code>/kream/buying/{id}/{size}</code></summary>

![shop1](./img/shop1.png)
![shop2](./img/shop2.png)
</details>

<details>
<summary><b>스타일</b> <code>/social/trending</code></summary>

![style](./img/style.png)
</details>

<details>
<summary><b>스타일 게시물 상세</b> <code>/social/popular</code></summary>

![style_info1](./img/style_info1.png)
![style_info2](./img/style_info2.png)
</details>

<details>
<summary><b>마이페이지</b> <code>/my</code></summary>

![mypage](./img/mypage.png)
![mypage_edit](./img/mypage_edit.png)
</details>

### 관리자 페이지

<details>
<summary><b>대시보드</b> <code>/pages</code></summary>

![admin](./img/admin.png)
</details>

<details>
<summary><b>주문 조회</b> <code>/pages/order/search</code></summary>

![admin_order](./img/admin_order.png)
</details>

<details>
<summary><b>상품 관리</b> <code>/pages/product/check</code></summary>

![admin_product](./img/admin_product.png)
</details>

<details>
<summary><b>공지사항 관리</b> <code>/pages/content/manage</code></summary>

![admin_notice](./img/admin_notice.png)
</details>

<details>
<summary><b>회원 관리</b> <code>/pages/member/all</code></summary>

![admin_member](./img/admin_member.png)
</details>

<br/>

## 리팩토링

프로젝트 종료 후 2022년 1월에 Service 계층 전체를 정리했습니다.

| 날짜 | 대상 |
| --- | --- |
| 2022.01.17 | Address, Customer, Product, Purchase, StyleImg, Transaction, Withdrawal, DashBoard, Follow, HashTag, ProductQna |
| 2022.01.18 | Product, ProImg, ProSize, ProductTag, Style |
| 2022.01.20 | 나머지 Service 전체 |

이후 공개 저장소 정리를 위해 SMS·DB·메일·네이버 로그인 설정값을 외부 설정 파일로 분리하고, 하드코딩된 로컬 경로를 프로젝트 기준 경로로 바꿨습니다.

<br/>

## 성능 개선

상품 검색·목록 조회가 데이터가 늘수록 급격히 느려지는 문제를 Oracle 실행계획으로 확인하고 개선했습니다.

**측정 결과** (Oracle XE 21c, 상품 1만 건 · 거래 10만 건)

| 시나리오 | 개선 전 | 개선 후 | 감소 | 읽은 블록 수 | 쿼리 수 |
|---|---:|---:|---:|---:|---:|
| SHOP 첫 화면 (조건 없는 필터 검색) | 87.79 s | 135.7 ms | 99.8% | 17,263,469 → 17,441 | 8,001 → 1 |
| 필터 검색 (스니커즈 + Nike) | 1.96 s | 26.5 ms | 98.6% | 433,215 → 2,633 | 201 → 1 |
| 메인 인기 상품 TOP 12 | 24.62 s | 23.1 ms | 99.9% | 4,002,643 → 3,435 | 1 → 1 |
| 키워드 검색 | 20.8 ms | 5.5 ms | 73.7% | 437 → 173 | 3 → 2 |

**원인과 해결**

- **인덱스 부재**: Oracle은 FK 컬럼에 인덱스를 자동으로 만들지 않아, 상품 1행마다 거래·입찰 테이블 전체 스캔이 반복됐습니다. `product_id` 복합 인덱스 5개를 추가해 인덱스 범위 스캔으로 바꿨습니다.
- **N+1 쿼리**: 목록 쿼리가 이미 가져온 최저가를 결과 행마다 다시 조회하고 있어 제거했습니다.
- **중복 count 쿼리**: `Page`가 이미 가진 전체 건수를 한 번 더 조회하고 있어 제거했습니다.

```
개선 전  TABLE ACCESS FULL  TRANSACTION             Starts 200   Buffers 100K
개선 후  INDEX RANGE SCAN   IX_TRANSACTION_PRODUCT  Starts 200   Buffers 208
```

수치는 애플리케이션이 실행하는 SQL을 DB에 직접 실행해 잰 값이며, 개선 전후 조회 결과가 동일함을 확인했습니다.
규모별(1천·1만·10만 건) 결과와 측정 방법, 전체 실행계획은 [benchmark/RESULTS.md](benchmark/RESULTS.md)에 있습니다.

<br/>

## 보안 개선

코드 검수 과정에서 인증·인가가 사실상 동작하지 않는 것을 확인하고, 접근 제어부터 다시 세웠습니다.

| 문제 | 조치 |
| --- | --- |
| `/api/**` 전체가 보안 필터에서 제외되어 로그인 없이 회원·계좌·카드 정보를 조회·수정·삭제 가능 | API를 인증 대상으로 되돌리고, 공개 조회 API만 명시적으로 허용 |
| 관리자 화면(`/pages/**`)과 관리자 API가 모두에게 공개 | `ADMIN` 권한이 있을 때만 접근 |
| 요청의 회원 id만 바꾸면 다른 회원의 주소·카드·주문·찜에 접근 가능 | `AccessGuard` + `@PreAuthorize`로 본인 소유인지 확인, 아니면 403 |
| 임의 회원의 비밀번호를 초기화하고 임시 비밀번호를 응답으로 돌려주는 API 존재 | 사용처가 없어 API 삭제 |
| 응답에 비밀번호 해시·카드 비밀번호가 포함되고, 카드 등록 요청이 콘솔에 출력됨 | 응답에서 제외하고 디버그 출력 제거 |
| 회원가입·수정 요청에 포인트·등급을 실으면 그대로 반영 | 포인트·등급은 관리자만 변경, 가입 시 포인트는 0에서 시작 |
| 비밀번호 확인 시 비밀번호가 URL에 노출, 임시 비밀번호를 `Math.random`으로 생성 | 본문으로 전달, `SecureRandom`으로 생성 |
| 업로드 파일 이름으로 저장 경로 조작(`../`) 가능, 확장자 제한 없음 | 파일 이름에서 경로를 제거하고 이미지 확장자만 허용 |
| CSRF 보호가 꺼져 있어 로그인한 사용자의 브라우저로 변경 요청 위조 가능 | CSRF 보호 활성화. 토큰을 `XSRF-TOKEN` 쿠키로 내려 axios가 헤더에 자동으로 싣도록 구성 |

**함께 고친 버그**

- 주소·카드·댓글·스타일 수정이 트랜잭션 없이 실행되어 DB에 반영되지 않던 문제
- 댓글 삭제 시 댓글 id를 회원 id로 넘겨 다른 회원의 좋아요가 지워지던 문제
- 찜 삭제 시 상품·사이즈만으로 찾아 다른 회원의 찜이 지워질 수 있던 문제
- 로그인 실패 시 안내 없이 오류 화면이 나오던 흐름

접근 권한 규칙은 비로그인 / 본인 / 다른 회원 / 관리자 경우별로 통합 테스트(`ApiAccessControlTest`)를 작성해 검증했습니다. ([테스트](#테스트) 참고)

<br/>

## 회고

### 어려웠던 점
팀원마다 파일 이름과 이미지 폴더 규칙이 달라서, 작업물을 합치는 데 시간이 오래 걸렸습니다.
기준 파일을 돌려가며 저장하다가 다른 사람의 작업이 지워지는 일도 있었습니다.
이 경험으로 프로젝트 초반에 폴더·경로 규칙을 정하고 GitHub로 협업 흐름을 맞추는 일이 얼마나 중요한지 알게 됐습니다.

### 배운 점
- 팀원 간 커뮤니케이션의 중요성과 웹 서버 구조를 몸으로 익혔습니다.
- 개발자 입장에서 완성된 서비스도 사용자에게는 부족할 수 있다는 걸 느꼈습니다. 프론트엔드 완성도를 높이려면 클릭 반응, 효과 같은 UX 디테일에 신경 써야 한다는 걸 배웠습니다.

### 보완할 점
- 키워드 검색은 `LIKE '%키워드%'` 구조라 개선 폭이 작았습니다. 전문 검색 도입과 필터 검색 페이징, AWS 배포 환경에서의 재측정이 남아 있습니다.
- 카드 정보가 평문으로 저장됩니다. 결제 정보 저장 방식 변경이 남아 있습니다.
- 비밀번호 찾기·구매/판매 확정처럼 GET 으로 상태를 바꾸는 API 가 일부 남아 있어, POST 로 바꾸는 작업이 필요합니다. (좋아요·팔로우는 전환 완료)
