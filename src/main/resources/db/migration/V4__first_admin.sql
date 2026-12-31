-- 사용자가 한 명도 없으면(처음 설치) 관리자를 만든다. ID/PW: admin/admin. 처음 로그인할 때 비밀번호를 바꿔야 한다.
INSERT INTO COM_USER (USERID, USERNM, USERPW, USERROLE, DEPTNO, DELETEFLAG, USERPOS, USERSTATUS, PWCHANGE)
SELECT 'admin', '관리자', '$2a$12$NIg5bkBZA42qAosiv0UTa.l3omqY10BuwM3acTTjNbBswE4R2PD6G', 'A', 1, 'N', '01', 'A', 'Y'
  FROM DUAL
 WHERE NOT EXISTS (SELECT 1 FROM COM_USER);
