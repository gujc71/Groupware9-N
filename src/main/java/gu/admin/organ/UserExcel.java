package gu.admin.organ;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import jakarta.servlet.http.HttpServletResponse;

import org.apache.poi.openxml4j.exceptions.OpenXML4JRuntimeException;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import gu.common.Lang;
import gu.common.PasswordUtil;
import gu.common.TreeVO;
import gu.etc.ClassCodeVO;
import gu.etc.EtcSvc;
import gu.member.UserVO;

/**
 * 직원 일괄 등록용 엑셀.
 */
@Component
public class UserExcel {
    static final int MAX_ROWS = 500;
    static final String[] TITLES = {"아이디*", "이름*", "부서명 또는 부서번호*", "직위", "부서장(Y/N)", "입사일", "업무 전화", "업무 메일", "초기 비밀번호*"};
    static final String[] SAMPLE = {"hong", "홍길동", "개발팀", "선임", "N", "2026-01-02", "02-000-0000", "hong@example.com", "welcome2026"};

    private final DeptSvc deptSvc;
    private final UserSvc userSvc;
    private final EtcSvc etcSvc;

    public UserExcel(DeptSvc deptSvc, UserSvc userSvc, EtcSvc etcSvc) {
        this.deptSvc = deptSvc;
        this.userSvc = userSvc;
        this.etcSvc = etcSvc;
    }

    public void writeForm(HttpServletResponse response) throws IOException {
        try (Workbook book = new XSSFWorkbook()) {
            Sheet sheet = book.createSheet("직원");
            Row title = sheet.createRow(0);
            Row sample = sheet.createRow(1);
            for (int i = 0; i < TITLES.length; i++) {
                title.createCell(i).setCellValue(TITLES[i]);
                sample.createCell(i).setCellValue(SAMPLE[i]);
                sheet.setColumnWidth(i, 22 * 256);
            }
            Sheet dept = book.createSheet("부서와 직위(참고)");
            int no = 0;
            for (Object obj : deptSvc.selectUsedDeptList()) {
                TreeVO item = (TreeVO) obj;
                Row row = dept.createRow(no++);
                row.createCell(0).setCellValue(item.getKey());
                row.createCell(1).setCellValue(item.getTitle());
            }
            no = 0;
            for (ClassCodeVO code : etcSvc.selectClassCode("3")) {
                Row row = dept.getRow(no) == null ? dept.createRow(no) : dept.getRow(no);
                row.createCell(3).setCellValue(code.codenm());
                no++;
            }
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setHeader("Content-Disposition", "attachment; filename=\"users.xlsx\"");
            book.write(response.getOutputStream());
        }
    }

    /**
     * 엑셀을 읽고 모든 줄을 확인한다. 오류는 errors에 담는다. 비밀번호는 해시하지 않은 값이다.
     */
    public List<UserVO> read(MultipartFile file, List<String> errors) {
        List<UserVO> ret = new ArrayList<UserVO>();
        if (file == null || file.isEmpty()) {
            errors.add(Lang.translate("엑셀 파일을 선택해 주세요."));
            return ret;
        }
        try (Workbook book = WorkbookFactory.create(file.getInputStream())) {
            readSheet(book.getSheetAt(0), ret, errors);
        } catch (IOException | IllegalArgumentException | OpenXML4JRuntimeException ex) {
            errors.add(Lang.translate("엑셀 파일을 읽을 수 없습니다. 양식을 내려받아 사용해 주세요."));
        }
        if (ret.isEmpty() && errors.isEmpty()) {
            errors.add(Lang.translate("등록할 직원이 없습니다."));
        }
        return ret;
    }

    private void readSheet(Sheet sheet, List<UserVO> ret, List<String> errors) {
        if (sheet.getLastRowNum() > MAX_ROWS) {
            errors.add(Lang.translate("한 번에 " + MAX_ROWS + "명까지 등록할 수 있습니다."));
            return;
        }
        Set<String> deptnos = new HashSet<String>();
        Map<String, String> depts = new HashMap<String, String>();      // 부서명 -> 번호. 같은 이름이 여러 개면 빈 값
        for (Object obj : deptSvc.selectUsedDeptList()) {
            TreeVO dept = (TreeVO) obj;
            deptnos.add(dept.getKey());
            depts.merge(dept.getTitle(), dept.getKey(), (a, b) -> "");
        }
        Map<String, String> positions = new HashMap<String, String>();
        for (ClassCodeVO code : etcSvc.selectClassCode("3")) {
            positions.put(code.codenm(), code.codecd());
        }

        Set<String> ids = new HashSet<String>();
        for (int i = 1; i <= sheet.getLastRowNum(); i++) {
            Row row = sheet.getRow(i);
            String[] v = new String[TITLES.length];
            for (int c = 0; c < v.length; c++) {
                v[c] = getText(row == null ? null : row.getCell(c));
            }
            if (String.join("", v).isEmpty()) {
                continue;
            }
            if (!v[0].matches("[A-Za-z0-9._@-]{2,20}")) {
                addError(errors, i + 1, "아이디는 영문자, 숫자, . _ @ - 로 2~20자까지 입력해 주세요.");
            } else if (!ids.add(v[0].toLowerCase(Locale.ROOT)) || userSvc.selectUserId(v[0]) != null) {
                addError(errors, i + 1, "이미 있는 아이디입니다. (" + v[0] + ")");
            }
            if (v[1].isEmpty() || v[1].length() > 20) {
                addError(errors, i + 1, "이름을 20자까지 입력해 주세요.");
            }
            String deptno = deptnos.contains(v[2]) ? v[2] : depts.get(v[2]);
            if (deptno == null) {
                addError(errors, i + 1, "없는 부서입니다. (" + v[2] + ")");
            } else if (deptno.isEmpty()) {
                addError(errors, i + 1, "같은 이름의 부서가 여러 개입니다. 부서번호를 입력해 주세요. (" + v[2] + ")");
            }
            if (!v[3].isEmpty() && !positions.containsKey(v[3])) {
                addError(errors, i + 1, "없는 직위입니다. (" + v[3] + ")");
            }
            if (!v[5].isEmpty() && !isDate(v[5])) {
                addError(errors, i + 1, "입사일은 2026-01-02 형식으로 입력해 주세요.");
            }
            if (v[6].length() > 30 || v[7].length() > 100) {
                addError(errors, i + 1, "전화(30자)와 메일(100자)의 길이를 확인해 주세요.");
            }
            String pwError = PasswordUtil.check(v[8], v[0]);
            if (pwError != null) {
                addError(errors, i + 1, pwError);
            }

            UserVO user = new UserVO();
            user.setUserid(v[0]);
            user.setUsernm(v[1]);
            user.setDeptno(deptno);
            user.setUserpos(positions.getOrDefault(v[3], "01"));
            user.setUserrole("Y".equalsIgnoreCase(v[4]) ? "M" : "U");
            user.setHiredate(v[5]);
            user.setTelno(v[6]);
            user.setWorkemail(v[7]);
            user.setUserpw(v[8]);
            user.setUserstatus("A");
            user.setPwchange("Y");
            ret.add(user);
        }
    }

    private void addError(List<String> errors, int row, String error) {
        errors.add(Lang.translate(row + "번째 줄") + ": " + Lang.translate(error));
    }

    private boolean isDate(String str) {
        try {
            return str.length() == 10 && LocalDate.parse(str) != null;
        } catch (DateTimeParseException ex) {
            return false;
        }
    }

    private String getText(Cell cell) {
        if (cell == null) {
            return "";
        }
        if (cell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell)) {
            return cell.getLocalDateTimeCellValue().toLocalDate().toString();
        }
        return new DataFormatter().formatCellValue(cell).trim();
    }
}
