package gu.mail;

import java.util.List;
import java.util.Map;

import org.apache.ibatis.annotations.Mapper;

/**
 * SQL은 resources/sql/mailAccount.xml에 있다. 메서드 이름이 SQL의 id와 같아야 한다.
 */
@Mapper
public interface MailAccountMapper {
    MailAccountVO selectMailAccount(String value);
    MailAccountVO selectMailAccountOne(Map<String, ?> param);
    List<MailAccountVO> selectMailWatchList();
    Integer selectMailUnreadCount(String value);
    int updateMailLast(Map<String, ?> param);
    int updateMailUnread(Map<String, ?> param);
    int updateMailError(Map<String, ?> param);
    int insertMailAccount(MailAccountVO param);
    int updateMailAccount(MailAccountVO param);
    int deleteMailAccount(MailAccountVO param);
}
