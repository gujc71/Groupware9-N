-- 처음 설치할 때의 테이블과 기본 자료. 이미 사용 중인 DB에는 실행하지 않는다 (V2부터 실행).

-- DROP TABLE COM_CODE;

CREATE TABLE COM_CODE(
  CLASSNO 	INT(11),				-- 대분류
  CODECD 	VARCHAR(10),			-- 코드
  CODENM 	VARCHAR(30),			-- 코드명
  PRIMARY KEY (CLASSNO, CODECD)
) ;

-- DROP TABLE COM_DEPT;

CREATE TABLE COM_DEPT(
  DEPTNO 	INT(11),   				-- 부서 번호
  DEPTNM 	VARCHAR(20),            -- 부서명
  PARENTNO  INT(11),                -- 부모 부서
  DELETEFLAG CHAR(1),    	        -- 삭제 여부
  PRIMARY KEY (DEPTNO)
) ;


-- DROP TABLE COM_USER;

CREATE TABLE COM_USER(
  USERNO 	INT(11) NOT NULL AUTO_INCREMENT,	-- 사용자 번호
  USERID 	VARCHAR(20),                    	-- ID
  USERNM 	VARCHAR(20),                    	-- 이름
  USERPW 	VARCHAR(100),                    	-- 비밀번호
  USERROLE	CHAR(1),                    		-- 권한
  PHOTO 	VARCHAR(50),                   		-- 사진
  DEPTNO	INT,
  DELETEFLAG CHAR(1),    	                 	-- 삭제 여부
  PRIMARY KEY (USERNO)
) ;

/*------------------------------------------*/

-- DROP TABLE TBL_BOARD;

CREATE TABLE TBL_BOARD (
  BGNO INT(11),                             -- 게시판 그룹번호
  BRDNO INT(11) NOT NULL AUTO_INCREMENT,    -- 글 번호
  BRDTITLE VARCHAR(255),                    -- 글 제목
  USERNO 	INT,                    		-- 작성자
  BRDMEMO   MEDIUMTEXT,		                -- 글 내용
  BRDDATE   DATETIME,                       -- 작성일자
  BRDNOTICE VARCHAR(1),                     -- 공지사항여부
  LASTDATE  DATETIME, 
  LASTUSERNO  	INT, 
  BRDLIKE 		INT default 0,             	-- 좋아요
  BRDDELETEFLAG CHAR(1),                    -- 삭제 여부
  PRIMARY KEY (BRDNO)
) ;

-- DROP TABLE TBL_BOARDFILE;

CREATE TABLE TBL_BOARDFILE (
    FILENO INT(11)  NOT NULL AUTO_INCREMENT, -- 파일 번호
    BRDNO INT(11),                           -- 글번호
    FILENAME VARCHAR(100),                   -- 파일명
    REALNAME VARCHAR(30),                    -- 실제파일명
    FILESIZE INT,                            -- 파일 크기
    PRIMARY KEY (FILENO)
);

CREATE TABLE TBL_BOARDLIKE (
    BLNO INT(11)  NOT NULL AUTO_INCREMENT,  -- 번호
    BRDNO INT(11),                          -- 글번호
	USERNO 	INT,                    		-- 작성자
	BLDATE  DATETIME, 						-- 일자
    PRIMARY KEY (BLNO)
);

-- DROP TABLE TBL_BOARDREPLY;

CREATE TABLE TBL_BOARDREPLY (
    BRDNO INT(11) NOT NULL,                 -- 게시물 번호
    RENO INT(11) NOT NULL,                  -- 댓글 번호
	USERNO 	INT,                    		-- 작성자
    REMEMO VARCHAR(500) DEFAULT NULL,       -- 댓글내용
	REPARENT INT(11),						-- 부모 댓글
	REDEPTH INT,							-- 깊이
	REORDER INT,							-- 순서
    REDATE DATETIME DEFAULT NULL,           -- 작성일자
    REDELETEFLAG VARCHAR(1) NOT NULL,       -- 삭제여부
	LASTDATE  DATETIME, 
    LASTUSERNO  INT, 

    PRIMARY KEY (RENO)
);

-- DROP TABLE TBL_BOARDREAD;

CREATE TABLE TBL_BOARDREAD (
	BRDNO INT(11) NOT NULL,                 -- 게시물 번호
	USERNO 	INT,          			     	-- 작성자
	READDATE DATETIME,						-- 작성일자
	PRIMARY KEY (BRDNO, USERNO)
);


-- DROP TABLE TBL_BOARDGROUP;

CREATE TABLE TBL_BOARDGROUP (
  BGNO INT(11) NOT NULL AUTO_INCREMENT,     -- 게시판 그룹번호
  BGNAME VARCHAR(50),                       -- 게시판 그룹명
  BGPARENT INT(11),                         -- 게시판 그룹 부모
  BGDELETEFLAG CHAR(1),                     -- 삭제 여부
  BGUSED CHAR(1),                           -- 사용 여부
  BGREPLY CHAR(1),                          -- 댓글 사용여부
  BGREADONLY CHAR(1),                       -- 글쓰기 가능 여부
  BGNOTICE CHAR(1),                       	-- 공지 쓰기  가능 여부
  BGDATE DATETIME,                          -- 생성일자
  PRIMARY KEY (BGNO)
);

-- DROP TABLE COM_LOGINOUT;

CREATE TABLE COM_LOGINOUT (
  LNO 		INT(11) NOT NULL AUTO_INCREMENT,    -- 순번
  USERNO 	INT,                    			-- 로그인 사용자
  LTYPE 	CHAR(1),                       		-- in / out
  LDATE 	DATETIME,                          	-- 발생일자
  PRIMARY KEY (LNO)
);

-- 날짜
CREATE TABLE COM_DATE
(
	CDNO bigint NOT NULL AUTO_INCREMENT COMMENT '번호',
	CDDATE char(10) COMMENT '날짜',
	CDYEAR char(4) COMMENT '년도',
	CDMM char(2) COMMENT '월',
	CDDD char(2) COMMENT '일',
	CDWEEKOFYEAR smallint COMMENT 'WEEKOFYEAR',
	CDWEEKOFMONTH smallint COMMENT 'WEEKOFMONTH',
	CDWEEK smallint COMMENT 'WEEK',
	CDDAYOFWEEK smallint COMMENT 'DAYOFWEEK',
	PRIMARY KEY (CDNO),
	UNIQUE (CDNO)
) COMMENT = '날짜';

-- 메일정보
CREATE TABLE EML_MAILINFO
(
	EMINO int(10) NOT NULL AUTO_INCREMENT COMMENT '메일정보번호',
	EMIIMAP varchar(30) COMMENT 'IMAP서버주소',
	EMIIMAPPORT varchar(5) COMMENT 'IMAP서버포트',
	EMISMTP varchar(30) COMMENT 'SMTP 서버주소',
	EMISMTPPORT varchar(5) COMMENT 'SMTP 서버포트',
	EMIUSER varchar(50) COMMENT '계정',
	EMIPW varchar(50) COMMENT '비밀번호',
	USERNO int(10) NOT NULL COMMENT '사용자번호',
	ENTRYDATE date COMMENT '등록일자',
	PRIMARY KEY (EMINO),
	UNIQUE (EMINO)
) COMMENT = '메일정보';


-- 일정상세
CREATE TABLE SCH_DETAIL
(
	SSNO int(10) NOT NULL COMMENT '일정번호',
	SDSEQ smallint NOT NULL COMMENT '순번',
	SDDATE date COMMENT '날짜',
	SDHOUR char(2) COMMENT '시간',
	SDMINUTE char(2) COMMENT '분',
	PRIMARY KEY (SSNO, SDSEQ),
	UNIQUE (SSNO, SDSEQ)
) COMMENT = '일정상세';


-- 공휴일
CREATE TABLE SCH_HOLIDAY
(
	SHNO smallint NOT NULL AUTO_INCREMENT COMMENT '번호',
	SHTITLE varchar(20) COMMENT '공휴일명',
	SHMONTH smallint COMMENT '월',
	SHDATE smallint COMMENT '일',
	SHCOLOR varchar(10) COMMENT '색상',
	DELETEFLAG char(1) COMMENT '삭제',
	PRIMARY KEY (SHNO),
	UNIQUE (SHNO)
) COMMENT = '공휴일';


-- 일정
CREATE TABLE SCH_SCHEDULE
(
	SSNO int(10) NOT NULL AUTO_INCREMENT COMMENT '일정번호',
	SSTITLE varchar(50) COMMENT '일정명',
	SSTYPE char(1) COMMENT '구분',
	SSSTARTDATE char(10) COMMENT '시작일',
	SSSTARTHOUR char(2) COMMENT '시작일-시간',
	SSSTARTMINUTE char(2) COMMENT '시작일-분',
	SSENDDATE varchar(10) COMMENT '종료일',
	SSENDHOUR char(2) COMMENT '종료일-시간',
	SSENDMINUTE char(2) COMMENT '종료일-분',
	SSREPEATTYPE char(1) COMMENT '반복',
	SSREPEATOPTION varchar(2) COMMENT '반복옵션',
	SSREPEATEND varchar(10) COMMENT '반복종료',
	SSCONTENTS text COMMENT '내용',
	SSISOPEN char(1) COMMENT '공개여부',
	UPDATEDATE datetime COMMENT '수정일자',
	INSERTDATE datetime COMMENT '작성일자',
	USERNO int(10) NOT NULL COMMENT '사용자번호',
	DELETEFLAG char(1) COMMENT '삭제',
	PRIMARY KEY (SSNO),
	UNIQUE (SSNO)
) COMMENT = '일정';


-- 결재문서
CREATE TABLE SGN_DOC
(
	DOCNO bigint NOT NULL AUTO_INCREMENT COMMENT '문서번호',
	DOCTITLE varchar(50) COMMENT '제목',
	DOCCONTENTS text COMMENT '문서내용',
	DELETEFLAG char(1) COMMENT '삭제여부',
	DOCSTATUS char(1) COMMENT '문서상태',
	DOCSTEP smallint COMMENT '결재단계',
	DTNO int NOT NULL COMMENT '문서양식번호',
	UPDATEDATE datetime COMMENT '수정일자',
	INSERTDATE datetime COMMENT '작성일자',
	USERNO int(10) NOT NULL COMMENT '사용자번호',
	DEPTNM varchar(20) COMMENT '부서명',
	DOCSIGNPATH varchar(200) COMMENT '결재경로문자열',
	PRIMARY KEY (DOCNO),
	UNIQUE (DOCNO)
) COMMENT = '결재문서';


-- 첨부파일
CREATE TABLE SGN_DOCFILE
(
	FILENO int(10) NOT NULL AUTO_INCREMENT COMMENT '파일번호',
	FILENAME varchar(100) COMMENT '파일명',
	REALNAME varchar(30) COMMENT '실제파일명',
	FILESIZE int(10) COMMENT '파일크기',
	DOCNO bigint NOT NULL COMMENT '문서번호',
	PRIMARY KEY (FILENO),
	UNIQUE (FILENO)
) COMMENT = '첨부파일';


-- 문서양식종류
CREATE TABLE SGN_DOCTYPE
(
	DTNO int NOT NULL AUTO_INCREMENT COMMENT '문서양식번호',
	DTTITLE varchar(30) COMMENT '문서양식명',
	DTCONTENTS text COMMENT '문서양식내용',
	DELETEFLAG char(1) COMMENT '삭제',
	PRIMARY KEY (DTNO),
	UNIQUE (DTNO)
) COMMENT = '문서양식종류';


-- 결재경로
CREATE TABLE SGN_PATH
(
	SPNO int NOT NULL AUTO_INCREMENT COMMENT '결재경로번호',
	SPTITLE varchar(30) COMMENT '경로명',
	INSERTDATE date COMMENT '생성일자',
	USERNO int(10) NOT NULL COMMENT '사용자번호',
	SPSIGNPATH varchar(200) COMMENT '결재경로문자열',
	PRIMARY KEY (SPNO),
	UNIQUE (SPNO)
) COMMENT = '결재경로';


-- 결재경로상세-결재자
CREATE TABLE SGN_PATHUSER
(
	SPNO int NOT NULL COMMENT '결재경로번호',
	SPUSEQ int NOT NULL COMMENT '경로순번',
	USERNO int(10) NOT NULL COMMENT '사용자번호',
	SSTYPE char(1) COMMENT '결재종류',
	PRIMARY KEY (SPNO, SPUSEQ),
	UNIQUE (SPNO)
) COMMENT = '결재경로상세-결재자';


-- 결재
CREATE TABLE SGN_SIGN
(
	SSNO int(10) NOT NULL AUTO_INCREMENT COMMENT '결재번호',
	DOCNO bigint NOT NULL COMMENT '문서번호',
	SSSTEP smallint COMMENT '결재단계',
	SSTYPE char(1) COMMENT '결재종류',
	SSRESULT char(1) COMMENT '결재결과',
	SSCOMMENT varchar(1000) COMMENT '코멘트',
	RECEIVEDATE datetime COMMENT '받은일자',
	SIGNDATE datetime COMMENT '결재일자',
	USERNO int(10) NOT NULL COMMENT '사용자번호',
	USERPOS varchar(10) COMMENT '직위',
	PRIMARY KEY (SSNO, DOCNO),
	UNIQUE (SSNO, DOCNO)
) COMMENT = '결재';

-- DROP FUNCTION uf_datetime2string;

DELIMITER $$

CREATE FUNCTION `uf_datetime2string`(dt_ Datetime) RETURNS varchar(10) CHARSET utf8
BEGIN
	DECLARE ti INTEGER ;
	DECLARE ret_ VARCHAR(10);

	SET ti :=  TIMESTAMPDIFF(MINUTE, dt_, NOW());

      IF ti < 1 THEN SET ret_:='방금';
      ELSEIF ti < 60 THEN SET ret_:= CONCAT(TRUNCATE(ti ,0), '분전');
      ELSEIF ti < 60*24 THEN 
            IF ( DATEDIFF(NOW(), dt_)=1) THEN 
                SET ret_:= '어제';
            ELSE
                SET ret_:= CONCAT(TRUNCATE(ti/60 ,0), '시간전');
            END IF;
      ELSEIF ti < 60*24*7 THEN SET ret_:= CONCAT(TRUNCATE(ti/60/24 ,0), '일전');
      ELSEIF ti < 60*24*7*4 THEN SET ret_:= CONCAT(TRUNCATE(ti/60/24/7 ,0), '주전');
      ELSEIF (TIMESTAMPDIFF (MONTH, dt_, NOW())=1) THEN SET ret_:= '지난달';
      ELSEIF (TIMESTAMPDIFF (MONTH, dt_, NOW())<13) THEN 
            IF ( TIMESTAMPDIFF (YEAR, dt_, NOW())=1) THEN 
                SET ret_:= '작년';
            ELSE
                SET ret_:= CONCAT(TRUNCATE(TIMESTAMPDIFF (MONTH, dt_, NOW()) ,0), '달전');
            END IF;
      ELSE SET ret_:= CONCAT(TIMESTAMPDIFF (YEAR, dt_, NOW()), '년전');
      END IF;
      
RETURN ret_;
END $$

DELIMITER $$
CREATE PROCEDURE `makeCalendar`()
BEGIN
	DECLARE sdate date DEFAULT '2018-01-01';
	DECLARE edate date DEFAULT '2020-12-31'; 

	WHILE sdate  <= edate DO
		INSERT INTO COM_DATE (CDDATE, CDYEAR, CDMM, CDDD, CDWEEKOFYEAR, CDWEEKOFMONTH, CDWEEK, CDDAYOFWEEK)
			SELECT SDATE, YEAR(SDATE), MONTH(SDATE), day(SDATE),  WEEKOFYEAR(SDATE), FLOOR((DAYOFMONTH(SDATE) - 1) / 7) + 1 , WEEK(SDATE), DAYOFWEEK(SDATE);
			-- SELECT SDATE, YEAR(SDATE), DATE_FORMAT(SDATE, '%m'), DATE_FORMAT(SDATE, '%d'),  WEEKOFYEAR(SDATE), FLOOR((DAYOFMONTH(SDATE) - 1) / 7) + 1 , WEEK(SDATE);
            
		SET sdate = DATE_ADD(sdate, INTERVAL 1 DAY);
	END WHILE;
    
END $$

DELIMITER ;

INSERT INTO `com_code` (`CLASSNO`, `CODECD`, `CODENM`) VALUES
	(1, 'A', '관리자'),
	(1, 'U', '사용자');

INSERT INTO `com_code` (`CLASSNO`, `CODECD`, `CODENM`) VALUES
	(2, '0', '임시저장'),
	(2, '1', '대기중'),
	(2, '2', '심사중'),
	(2, '3', '반려'),
	(2, '4', '결재 완료');

INSERT INTO `com_code` (`CLASSNO`, `CODECD`, `CODENM`) VALUES
	(3, '01', '선임'),
	(3, '02', '주임'),
	(3, '03', '대리'),
	(3, '04', '과장'),
	(3, '05', '차장'),
	(3, '06', '부장'),
	(3, '07', '이사'),
	(3, '08', '상무'),
	(3, '09', '전무'),
	(3, '10', '부사장'),
	(3, '11', '사장'),
	(3, '12', '부회장'),
	(3, '13', '회장');


INSERT INTO `com_code` (`CLASSNO`, `CODECD`, `CODENM`) VALUES
	(4, '1', '업무'),
	(4, '2', '회의'),
	(4, '3', '외근'),
	(4, '4', '출장'),
	(4, '5', '교육'),
	(4, '6', '휴가'),
	(4, '7', '기타');

INSERT INTO `com_code` (`CLASSNO`, `CODECD`, `CODENM`) VALUES
	(5, '1', '반복없음'),
	(5, '2', '주단위'),
	(5, '3', '월단위');


INSERT INTO `com_code` (`CLASSNO`, `CODECD`, `CODENM`) VALUES
	(6, 'Y', '공개'),
	(6, 'N', '비공개');
    
INSERT INTO `sch_holiday` (`SHNO`, `SHTITLE`, `SHMONTH`, `SHDATE`, `SHCOLOR`, `DELETEFLAG`) VALUES
	(1, '신정', 1, 1, 'RED', 'N'),
	(2, '삼일절', 3, 1, 'RED', 'N'),
	(3, '식목일', 4, 5, 'GREEN', 'N'),
	(4, '근로자의날', 5, 1, 'GREEN', 'N'),
	(5, '어린이날', 5, 5, 'RED', 'N'),
	(6, '어버이날', 5, 8, 'GREEN', 'N'),
	(7, '스승의날', 5, 15, 'GREEN', 'N'),
	(8, '현충일', 6, 6, 'RED', 'N'),
	(9, '제헌절', 7, 17, 'GREEN', 'N'),
	(10, '광복절', 8, 15, 'RED', 'N'),
	(11, '개천절', 10, 3, 'RED', 'N'),
	(12, '한글날', 10, 9, 'RED', 'N'),
	(13, '성탄절', 12, 25, 'RED', 'N');    

-- select * from com_code;

INSERT INTO `com_dept` (`DEPTNO`, `DEPTNM`, `PARENTNO`, `DELETEFLAG`) VALUES
	(1, '주식회사', NULL, 'N'),
	(2, '기획실', 1, 'N'),
	(3, '경리팀', 1, 'N'),
	(4, '개발본부', 1, 'N'),
	(5, '개발 1팀', 4, 'N'),
	(6, '개발 2팀', 4, 'N'),
	(7, '디자인팀', 1, 'N');

INSERT INTO `tbl_boardgroup` (`BGNO`, `BGNAME`, `BGPARENT`, `BGDELETEFLAG`, `BGUSED`, `BGREPLY`, `BGREADONLY`, `BGNOTICE`, `BGDATE`) VALUES
	(1, '게시판', NULL, 'N', 'N', 'N', 'N', 'N',NOW()),
	(2, '공지사항', NULL, 'N', 'Y', 'N', 'Y', 'Y', NOW()),
	(3, '일반게시판', NULL, 'N', 'Y', 'Y', 'N', 'N', NOW());

ALTER TABLE COM_USER ADD (USERPOS VARCHAR(2)		 NULL  COMMENT '직위');

UPDATE COM_USER SET USERPOS='01';
UPDATE COM_USER SET USERPOS='02' WHERE USERNO BETWEEN 60 AND 59;
UPDATE COM_USER SET USERPOS='03' WHERE USERNO BETWEEN 40 AND 49;
UPDATE COM_USER SET USERPOS='04' WHERE USERNO BETWEEN 30 AND 39;
UPDATE COM_USER SET USERPOS='05' WHERE USERNO BETWEEN 20 AND 29;
UPDATE COM_USER SET USERPOS='06' WHERE USERNO BETWEEN 10 AND 19;
UPDATE COM_USER SET USERPOS='07' WHERE USERNO < 10;

CALL MAKECALENDAR();
