package gu.contact;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;

import gu.common.Field3VO;

/**
 * SQL은 resources/sql/contact.xml에 있다. 메서드 이름이 SQL의 id와 같아야 한다.
 */
@Mapper
public interface ContactMapper {
    Integer selectContactCount(ContactSearchVO param);
    List<ContactVO> selectContactList(ContactSearchVO param);
    List<String> selectContactTags(String value);
    ContactVO selectContactOne(Field3VO param);
    int insertContact(ContactVO param);
    int updateContact(ContactVO param);
    int deleteContact(String value);
    List<Map<String, Object>> selectMailAddress(String value);
}
