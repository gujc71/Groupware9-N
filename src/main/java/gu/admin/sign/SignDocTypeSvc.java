package gu.admin.sign;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import gu.common.SearchVO;
import gu.common.TtlCache;

@Service
public class SignDocTypeSvc {

    private final SignDocTypeMapper signDocTypeMapper;    
    private final TransactionTemplate tx;

    public SignDocTypeSvc(SignDocTypeMapper signDocTypeMapper, TransactionTemplate tx) {
        this.signDocTypeMapper = signDocTypeMapper;
        this.tx = tx;
    }

    private final TtlCache<String, List<?>> listCache = new TtlCache<String, List<?>>(600);

    /**
     * 리스트.
     */
    public Integer selectSignDocTypeCount(SearchVO param) {
        return signDocTypeMapper.selectSignDocTypeCount(param);
    }
    
    public List<?> selectSignDocTypeList(SearchVO param) {
        return signDocTypeMapper.selectSignDocTypeList(param);
    }

    /**
     * 전체 양식. 결재 목록의 검색 조건용.
     */
    public List<?> selectSignDocTypeAll() {
        return listCache.get("all", () -> selectSignDocTypeList(new SearchVO()));
    }
    
    /**
     * 저장. 자동 결재선은 지우고 다시 저장한다.
     */
    public void insertSignDocType(SignDocTypeVO param, List<SignAutoLineVO> autoLine) {
        tx.executeWithoutResult(status -> {
            if (param.getDtno()==null || "".equals(param.getDtno())) {
                param.setDtno(null);
                signDocTypeMapper.insertSignDocType(param);
            } else {
                signDocTypeMapper.updateSignDocType(param);
            }
            signDocTypeMapper.deleteAutoLine(param.getDtno());
            int seq = 1;
            for (SignAutoLineVO line : autoLine) {
                line.setDtno(param.getDtno());
                line.setAlseq(Integer.toString(seq++));
                signDocTypeMapper.insertAutoLine(line);
            }
        });
        listCache.clear();
    }

    /**
     * 자동 결재선.
     */
    public List<SignAutoLineVO> selectAutoLineList(String param) {
        return signDocTypeMapper.selectAutoLineList(param);
    }

    /**
     * 읽기.
     */
    public SignDocTypeVO selectSignDocTypeOne(String param) {
        return signDocTypeMapper.selectSignDocTypeOne(param);
    }

    /**
     * 삭제.
     */
    public void deleteSignDocType(SignDocTypeVO param) {
        signDocTypeMapper.deleteSignDocType(param);
        listCache.clear();
    }

    public void clearCache() {
        listCache.clear();
    }

}
