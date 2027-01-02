## Groupware9 ##
Spring Boot 4 + MyBatis 3 + MariaDB 기반의 웹 그룹웨어로, 2018년에 만든 기본 기능 중심의 [그룹웨어](https://github.com/gujc71/groupware9)를 AI로 업그레이드하고 보강했다. 

![웹 브라우저에서 실행한 화면](docs/main.png)

### 주요 기능 ###
- **전자결재**: 순차·병렬 합의, 전결, 대결, 양식 설계, 자동 결재선, 지연 재알림
- **일정·자원 예약**: 반복 일정, 참석 여부, 공휴일, 외부 캘린더(iCal), 회의실/차량/장비 예약
- **근태·휴가**: 출퇴근, 연차 자동 계산, 휴가 결재 연동
- **프로젝트**: 업무 보드, 간트 차트, 마일스톤, 하위 업무, 템플릿
- **메신저**: 1:1/그룹/부서/프로젝트 대화방, 파일, 예약 발송, 푸시 알림
- **전자우편**: IMAP 메일 직접 읽기, 검색, 답장/전달, 서명
- **게시판·주소록**: 조회 권한, 예약 게시, 필독 확인, 공유 주소록
- **조직·관리**: 인사 이력, 역할, 통계, 화면 설정, 데모 데이터
- **보안·공통**: 2단계 인증(OTP), 로그인 잠금, 감사 기록, 통합 알림, 한국어/영어

상세한 화면별 사용 방법은 [사용자 설명서](docs/사용자-매뉴얼.md)와 [관리자 설명서](docs/관리자-매뉴얼.md)에 있다.

### 개발 환경 ###
Java 25, MariaDB(10.6에서 확인), Spring Boot 4, 내장 톰캣 또는 Tomcat 11, Bootstrap 5, Maven, Vite

### 설치 ###
1. 리눅스는 DB를 만들기 전에 MariaDB 설정 파일의 [mysqld]에 `lower_case_table_names=1`을 추가하고 재시작한다. 같은 MariaDB에 이름에 대문자가 있는 DB나 테이블이 있으면 열리지 않을 수 있으므로 먼저 확인한다.
2. DB와 이 DB만 사용할 수 있는 계정을 만든다.

       CREATE DATABASE groupware9 CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
       CREATE USER 'groupware9'@'localhost' IDENTIFIED BY '비밀번호';
       GRANT ALL PRIVILEGES ON groupware9.* TO 'groupware9'@'localhost';
3. `src/main/resources/db.properties.sample`을 `db.properties`로 복사하고 DB 주소와 2번에서 만든 계정의 아이디, 비밀번호를 입력한다.

       db.url=jdbc:mariadb://localhost/groupware9?sslMode=disable
       db.username=아이디
       db.password=비밀번호

   `db.migrate=true`는 그대로 둔다. 서버를 시작할 때 테이블을 만든다. 접속 정보는 환경변수 `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`로 지정해도 된다.
4. 빌드하고 실행한다. 윈도우에서는 `./mvnw` 대신 `mvnw.cmd`를 쓴다.

       ./mvnw package
       java -jar target/groupware9-1.0.war

Docker는 `.env`에 `DB_PASSWORD`, `DB_ROOT_PASSWORD`를 적고 `docker compose up -d --build`를 실행한다. DB까지 함께 만들어진다.

### 첫 접속 ###
http://localhost:8080/groupware9/ 에 접속해서 아이디 `admin`, 비밀번호 `admin`으로 로그인한다. 처음 로그인하면 비밀번호를 바꿔야 한다.

### 데모 데이터 ###
기능을 바로 써 볼 수 있도록 부서 5개, 직원 20명과 결재, 일정, 게시물 등의 예제 데이터를 제공한다. 관리자 메뉴의 "데모 데이터"에서 만들고 지울 수 있다.

데모 계정은 `demo_emp_01` ~ `demo_emp_20`이고 비밀번호는 아이디와 같다. 공개된 서버에서는 사용 후 반드시 삭제한다.

### 개발 시 주의 ###
- 검사: `./mvnw verify`, frontend 폴더에서 `npm ci` 후 `npm run lint`, `npm test`
- 스크립트에는 CSP nonce를 넣고, `onclick` 대신 `data-onclick`을 쓴다.
- `alert`/`confirm`/`prompt` 대신 `fn_alert`/`fn_confirm`/`fn_prompt`를 쓴다.
- 자료를 바꾸는 주소는 POST로 만든다.
- 문구는 한국어로 쓰고 영어는 `src/main/webapp/js/lang_en.js`에 추가한다.
- 테이블을 바꿀 때는 `src/main/resources/db/migration`의 기존 파일을 고치지 않고 `V7__이름.sql`처럼 새 파일을 추가한다.

### 운영 시 주의 ###
- **암호화 키**: `APP_SECRET` 또는 `.groupware9/secret.key`를 DB와 따로 백업한다. 잃으면 저장한 메일 비밀번호와 OTP 키를 풀 수 없다.
- **리버스 프록시**: 원래 Host 헤더와 WebSocket(`messengerWs`)을 전달하고, 사용자의 실제 IP가 보이도록 설정한다.
- **알림**: PC·푸시 알림은 https나 localhost에서만 동작한다.
- **메일**: Gmail은 앱 비밀번호가 필요하고 Microsoft 365는 사용할 수 없다.
- **서버 여러 대**: 모든 서버에 `CLUSTER=Y`를 지정하고 sticky session을 쓰며, 첨부파일 폴더와 `APP_SECRET`을 공유한다.
- **데모 계정**: 비밀번호가 아이디와 같으므로 공개된 서버에서는 사용 후 삭제한다.

### License ###
[MIT](LICENSE)
