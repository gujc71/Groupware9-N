package gu.messenger;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import gu.admin.ui.UiSvc;

/**
 * 앱 설치(PWA)와 푸시 알림.
 */
@Controller
public class PushCtr {
    /** 로그아웃하면 이 브라우저의 등록을 지우기 위해 세션에 보관한다. (LoginCtr) */
    public static final String SESSION_KEY = "pshash";

    private final PushSvc pushSvc;
    private final UiSvc uiSvc;

    public PushCtr(PushSvc pushSvc, UiSvc uiSvc) {
        this.pushSvc = pushSvc;
        this.uiSvc = uiSvc;
    }

    /**
     * 서비스 워커는 있는 폴더의 아래만 담당하므로 js/ 밖의 주소로 보낸다. 로그인하지 않아도 받을 수 있다.
     */
    @GetMapping("/sw.js")
    public void serviceWorker(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setContentType("text/javascript;charset=UTF-8");
        response.setHeader("Cache-Control", "no-cache");
        try (var in = request.getServletContext().getResourceAsStream("/js/sw.js")) {
            in.transferTo(response.getOutputStream());
        }
    }

    @GetMapping("/manifest.json")
    @ResponseBody
    public Map<String, ?> manifest() {
        String name = uiSvc.selectUi().getName();
        String title = name == null || name.isBlank() ? "그룹웨어" : name;
        return Map.of("name", title, "short_name", title, "start_url", "index", "scope", "./", "display", "standalone",
                "background_color", "#ffffff", "theme_color", "#337ab7",
                "icons", List.of(Map.of("src", "images/app192.png", "sizes", "192x192", "type", "image/png"), Map.of("src", "images/app512.png", "sizes", "512x512", "type", "image/png")));
    }

    @GetMapping("/pushKey")
    @ResponseBody
    public Map<String, ?> pushKey() {
        return Map.of("key", pushSvc.getPublicKey());
    }

    @PostMapping("/pushSubSave")
    @ResponseBody
    public Map<String, ?> pushSubSave(HttpServletRequest request, PushSubVO param) {
        HttpSession session = request.getSession();
        param.setUserno(session.getAttribute("userno").toString());
        String pshash = pushSvc.insertSub(param);
        session.setAttribute(SESSION_KEY, pshash);
        return Map.of("pshash", pshash);
    }

    @PostMapping("/pushSubDelete")
    @ResponseBody
    public String pushSubDelete(HttpServletRequest request, String pshash) {
        pushSvc.deleteSub(pshash, request.getSession().getAttribute("userno").toString());
        request.getSession().removeAttribute(SESSION_KEY);
        return "OK";
    }
}
