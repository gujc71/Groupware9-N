package gu.admin.demo;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * 데모 데이터 관리. /ad*는 관리자만 접근할 수 있다.
 */
@Controller
public class DemoCtr {
    private final DemoSvc demoSvc;

    public DemoCtr(DemoSvc demoSvc) {
        this.demoSvc = demoSvc;
    }

    @GetMapping("/adminDemo")
    public String demo(HttpServletRequest request, ModelMap modelMap) {
        modelMap.addAttribute("demoCount", demoSvc.selectDemoCount());

        return "admin/demo/Demo";
    }

    @PostMapping("/adminDemoSave")
    @ResponseBody
    public String demoSave() {
        demoSvc.insertDemo();
        return "OK";
    }

    @PostMapping("/adminDemoDelete")
    @ResponseBody
    public String demoDelete() {
        demoSvc.deleteDemo();
        return "OK";
    }

    /**
     * 모든 데이터 삭제. 되돌릴 수 없으므로 화면에서 확인을 받은 뒤 호출한다.
     */
    @PostMapping("/adminDemoDeleteAll")
    @ResponseBody
    public String demoDeleteAll(HttpServletRequest request) {
        demoSvc.deleteAll(getUserno(request));
        return "OK";
    }

    private String getUserno(HttpServletRequest request) {
        return request.getSession().getAttribute("userno").toString();
    }
}
