package gu.admin.ui;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;

import gu.common.FileUtil;
import gu.common.UserError;
import gu.etc.EtcSvc;

/**
 * 화면 설정. 관리자만 사용한다. (AdminInterceptor)
 */
@Controller
public class UiCtr {
    static final Logger LOGGER = LoggerFactory.getLogger(UiCtr.class);
    static final int MAX_NAME = 30;
    static final int MAX_LOGIN = 200;       // COM_CONFIG.CFVALUE

    private final UiSvc uiSvc;
    private final EtcSvc etcSvc;

    public UiCtr(UiSvc uiSvc, EtcSvc etcSvc) {
        this.uiSvc = uiSvc;
        this.etcSvc = etcSvc;
    }

    @GetMapping("/adminUi")
    public String adminUi(ModelMap modelMap) {
        modelMap.addAttribute("defaultColor", UiVO.DEFAULT_COLOR);
        return "admin/ui/Ui";
    }

    /**
     * 저장하기 전에 볼 테마의 CSS. Ajax
     */
    @PostMapping("/adminUiPreview")
    public void adminUiPreview(HttpServletResponse response, String color, String menuTheme, String font, String list) throws IOException {
        checkColor(color);
        response.setContentType("text/css;charset=UTF-8");
        response.getWriter().print(UiTheme.toCss(color, UiVO.toMenuTheme(menuTheme), UiVO.toSize(font), UiVO.toSize(list)));
    }

    /**
     * 저장. menuKeys, homeKeys: 화면에 나열한 순서, menuOn, homeOn: 그중 사용하는 것. Ajax
     */
    @PostMapping("/adminUiSave")
    @ResponseBody
    public String adminUiSave(String name, String login, String color, String menuTheme, String font, String list,
            String[] menuKeys, String[] menuOn, String[] homeKeys, String[] homeOn,
            MultipartFile logo, MultipartFile favicon, String logoDelete, String faviconDelete) {
        checkColor(color);
        Map<String, String> config = new HashMap<String, String>();
        config.put("ui.name", toText(name, "사이트 이름", MAX_NAME));
        config.put("ui.login", toText(login, "로그인 안내 문구", MAX_LOGIN));
        config.put("ui.color", color.toLowerCase());
        config.put("ui.menuTheme", UiVO.toMenuTheme(menuTheme));
        config.put("ui.font", UiVO.toSize(font));
        config.put("ui.list", UiVO.toSize(list));
        config.put("ui.menu", toList(menuKeys, menuOn, UiVO.MENUS));
        config.put("ui.home", toList(homeKeys, homeOn, UiVO.CARDS));

        UiVO old = uiSvc.selectUi();
        String newLogo = UiImage.save(logo, "로고", 400, 80);
        String newFavicon = null;
        try {
            newFavicon = UiImage.save(favicon, "파비콘", 64, 64);
            if (newLogo != null || "Y".equals(logoDelete)) {
                config.put("ui.logo", newLogo);
            }
            if (newFavicon != null || "Y".equals(faviconDelete)) {
                config.put("ui.favicon", newFavicon);
            }
            uiSvc.saveUi(config);
        } catch (RuntimeException ex) {     // 저장하지 못했으면 만든 파일을 지운다
            UiImage.delete(newLogo);
            UiImage.delete(newFavicon);
            throw ex;
        }
        etcSvc.clearAlertCount();
        if (config.containsKey("ui.logo")) {
            UiImage.delete(old.getLogo());
        }
        if (config.containsKey("ui.favicon")) {
            UiImage.delete(old.getFavicon());
        }
        return "OK";
    }

    /**
     * 모두 기본값으로. Ajax
     */
    @PostMapping("/adminUiDelete")
    @ResponseBody
    public String adminUiDelete() {
        UiVO old = uiSvc.selectUi();
        uiSvc.deleteUi();
        etcSvc.clearAlertCount();
        UiImage.delete(old.getLogo());
        UiImage.delete(old.getFavicon());
        return "OK";
    }

    /**
     * 로고와 파비콘. 로그인 화면에도 표시하므로 로그인하지 않아도 볼 수 있다. 바꾸면 주소(v)가 달라지므로 하루 동안 보관하게 한다.
     */
    @GetMapping("/siteImage")
    public void siteImage(HttpServletResponse response, String type) {
        UiVO ui = uiSvc.selectUi();
        String realname = "favicon".equals(type) ? ui.getFavicon() : ui.getLogo();
        File file = realname == null ? null : FileUtil.getFile(realname);
        if (file == null || !file.isFile()) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        response.setContentType("image/png");
        response.setHeader("Cache-Control", "public, max-age=86400");
        response.setContentLengthLong(file.length());
        try {
            Files.copy(file.toPath(), response.getOutputStream());
        } catch (IOException ex) {      // 받는 중에 취소한 경우 포함
            LOGGER.warn("siteImage: {}", ex.toString());
        }
    }

    private void checkColor(String color) {
        if (!UiTheme.isColor(color)) {
            throw new UserError("대표 색상은 #337ab7 형식으로 입력해 주세요.");
        }
    }

    private String toText(String value, String label, int max) {
        if (value == null || value.isBlank()) {
            return null;
        }
        if (value.trim().length() > max) {
            throw new UserError(label + ": " + max + "자 이하로 입력해 주세요.");
        }
        return value.trim();
    }

    /**
     * UiVO.toMap()에서 읽는 형식으로 변환.
     */
    private String toList(String[] keys, String[] uses, List<String> names) {
        if (keys == null || !Arrays.asList(keys).containsAll(names)) {      // 전송되지 않은 항목이 켜진 것으로 저장되지 않게 한다
            throw new UserError("화면을 새로 고친 뒤 다시 저장해 주세요.");
        }
        List<String> on = uses == null ? List.of() : Arrays.asList(uses);
        return Arrays.stream(keys).filter(names::contains).distinct().map(key -> on.contains(key) ? key : "-" + key).collect(Collectors.joining(","));
    }
}
