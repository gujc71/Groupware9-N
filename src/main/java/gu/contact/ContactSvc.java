package gu.contact;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import gu.common.Field3VO;

@Service
public class ContactSvc {

    private final ContactMapper contactMapper;

    public ContactSvc(ContactMapper contactMapper) {
        this.contactMapper = contactMapper;
    }

    public Integer selectContactCount(ContactSearchVO param) {
        return contactMapper.selectContactCount(param);
    }

    public List<ContactVO> selectContactList(ContactSearchVO param) {
        return contactMapper.selectContactList(param);
    }

    /**
     * 볼 수 있는 연락처에 쓰인 태그.
     */
    public List<String> selectTags(String userno) {
        List<String> list = contactMapper.selectContactTags(userno);
        return list.stream().flatMap(tags -> Arrays.stream(tags.split(","))).distinct().sorted().collect(Collectors.toList());
    }

    /**
     * 읽기. 볼 수 없는 연락처면 null
     */
    public ContactVO selectContactOne(String acno, String userno) {
        return contactMapper.selectContactOne(new Field3VO(acno, userno, null));
    }

    public void insertContact(ContactVO param) {
        param.setActags(cleanTags(param.getActags()));
        if (param.getAcno() == null || "".equals(param.getAcno())) {
            contactMapper.insertContact(param);
        } else {
            contactMapper.updateContact(param);
        }
    }

    /**
     * 태그 정리. 앞뒤 공백, 빈 태그와 중복을 뺀다.
     */
    static String cleanTags(String tags) {
        String ret = Arrays.stream((tags == null ? "" : tags).split("[,#]")).map(String::trim).filter(tag -> !tag.isEmpty())
                .distinct().collect(Collectors.joining(","));
        return ret.isEmpty() ? null : ret;
    }

    public void deleteContact(String acno) {
        contactMapper.deleteContact(acno);
    }

    /**
     * 메일 주소가 있는 직원과 볼 수 있는 연락처. name, address, info, deptnos(직원만. 겸직을 포함한 부서 번호)
     */
    public List<Map<String, Object>> selectMailAddress(String userno) {
        return contactMapper.selectMailAddress(userno);
    }
}
