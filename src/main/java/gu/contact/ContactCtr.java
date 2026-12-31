package gu.contact;

import java.util.List;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import gu.admin.organ.DeptSvc;
import gu.common.TreeMaker;

/**
 * 주소록.
 */
@Controller
public class ContactCtr {

    private final ContactSvc contactSvc;
    private final DeptSvc deptSvc;

    public ContactCtr(ContactSvc contactSvc, DeptSvc deptSvc) {
        this.contactSvc = contactSvc;
        this.deptSvc = deptSvc;
    }

    private String userno(HttpServletRequest request) {
        return request.getSession().getAttribute("userno").toString();
    }

    /**
     * 수정/삭제 권한: 등록한 사람과 관리자.
     */
    private boolean canEdit(HttpServletRequest request, ContactVO contact) {
        return contact != null && (userno(request).equals(contact.getUserno()) || "A".equals(request.getSession().getAttribute("userrole")));
    }

    @GetMapping("/contactList")
    public String contactList(HttpServletRequest request, ContactSearchVO searchVO, ModelMap modelMap) {
        searchVO.setUserno(userno(request));
        searchVO.defaultRows(20);
        searchVO.pageCalculate(contactSvc.selectContactCount(searchVO));
        modelMap.addAttribute("searchVO", searchVO);
        modelMap.addAttribute("listview", contactSvc.selectContactList(searchVO));
        modelMap.addAttribute("tagList", contactSvc.selectTags(searchVO.getUserno()));
        return "contact/ContactList";
    }

    @GetMapping("/contactRead")
    public String contactRead(HttpServletRequest request, String acno, ModelMap modelMap) {
        ContactVO contact = contactSvc.selectContactOne(acno, userno(request));
        if (contact == null) {
            return "common/noAuth";
        }
        modelMap.addAttribute("contact", contact);
        modelMap.addAttribute("canEdit", canEdit(request, contact));
        return "contact/ContactRead";
    }

    @GetMapping("/contactForm")
    public String contactForm(HttpServletRequest request, ContactVO contact, ModelMap modelMap) {
        if (contact.getAcno() != null && !"".equals(contact.getAcno())) {
            contact = contactSvc.selectContactOne(contact.getAcno(), userno(request));
            if (!canEdit(request, contact)) {
                return "common/noAuth";
            }
        } else {
            contact.setAcshare("Y");
        }
        modelMap.addAttribute("contact", contact);      // 새 연락처는 메일 등에서 넘긴 이름과 주소를 채운다
        modelMap.addAttribute("tagList", contactSvc.selectTags(userno(request)));
        return "contact/ContactForm";
    }

    @PostMapping("/contactSave")
    public String contactSave(HttpServletRequest request, @Valid ContactVO contact, ModelMap modelMap) {
        if (contact.getAcno() != null && !"".equals(contact.getAcno()) && !canEdit(request, contactSvc.selectContactOne(contact.getAcno(), userno(request)))) {
            return "common/noAuth";
        }
        if (contact.getAcshare() == null || !contact.getAcshare().matches("[YDN]")) {
            contact.setAcshare("N");
        }
        contact.setUserno(userno(request));
        contactSvc.insertContact(contact);
        modelMap.addAttribute("url", "contactList");
        return "common/formClose";
    }

    @PostMapping("/contactDelete")
    public String contactDelete(HttpServletRequest request, String acno, ModelMap modelMap) {
        if (!canEdit(request, contactSvc.selectContactOne(acno, userno(request)))) {
            return "common/noAuth";
        }
        contactSvc.deleteContact(acno);
        modelMap.addAttribute("url", "contactList");
        modelMap.addAttribute("deleted", true);
        return "common/formClose";
    }

    /**
     * 메일 받는 사람 선택(팝업). 조직도와 주소록 탭. 사람은 메일 쓰기 화면이 받아 둔 목록(contactSelectList)에서 보여준다.
     */
    @GetMapping("/contactSelect")
    public String contactSelect(ModelMap modelMap) {
        modelMap.addAttribute("treeStr", new TreeMaker().makeTreeByHierarchy(deptSvc.selectUsedDeptList()));
        return "contact/ContactSelect";
    }

    /**
     * 메일을 보낼 수 있는 직원과 연락처 전체. 화면에서 한 번만 받아서 거른다. (mail.js의 fn_mailRecipient) Ajax
     */
    @GetMapping("/contactSelectList")
    @ResponseBody
    public List<Map<String, Object>> contactSelectList(HttpServletRequest request) {
        return contactSvc.selectMailAddress(userno(request));
    }
}
