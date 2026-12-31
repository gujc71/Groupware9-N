package gu.admin.sign;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;

import gu.common.SearchVO;

/**
 * SQL은 resources/sql/adminSignDocType.xml에 있다. 메서드 이름이 SQL의 id와 같아야 한다.
 */
@Mapper
public interface SignDocTypeMapper {
    Integer selectSignDocTypeCount(SearchVO param);
    List<SignDocTypeVO> selectSignDocTypeList(SearchVO param);
    int insertSignDocType(SignDocTypeVO param);
    int updateSignDocType(SignDocTypeVO param);
    SignDocTypeVO selectSignDocTypeOne(String value);
    int deleteSignDocType(SignDocTypeVO param);
    List<SignAutoLineVO> selectAutoLineList(String value);
    int deleteAutoLine(String value);
    int insertAutoLine(SignAutoLineVO param);
}
