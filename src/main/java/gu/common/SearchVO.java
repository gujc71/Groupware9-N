package gu.common;

import java.util.Arrays;
import java.util.Set;


public class SearchVO extends PageVO  {

    // 검색할 수 있는 컬럼. 화면에 검색 필드(searchType)를 추가하면 여기에도 추가한다.
    private static final Set<String> SEARCH_COLUMNS = Set.of("usernm", "brdtitle", "brdmemo", 
            "doctitle", "doccontents", "SD.DOCNUM",
            "acname", "accompany", "acemail", "acmobile", "actags");

    private String searchKeyword = "";         // 검색 키워드
    private String searchType = "";            // 검색 필드: 제목, 내용  
    private String searchExt1 = "";            // 검색 확장 필드  
    private String userno;  
    
    public String getSearchKeyword() {
        return searchKeyword;
    }
    
    public void setSearchKeyword(String searchKeyword) {
        this.searchKeyword = searchKeyword;
    }
    
    public String getSearchType() {
        return searchType;
    }
    
    public void setSearchType(String searchType) {
        this.searchType = searchType;
    }
    
    public String[] getSearchTypeArr() {
        return toColumns(searchType);
    }

    /**
     * 검색 필드를 배열로 변환. SQL에 그대로 들어가므로 정해진 컬럼만 허용한다.
     */
    public static String[] toColumns(String searchType) {
        return Arrays.stream(searchType.split(",")).map(String::trim)
                .filter(SEARCH_COLUMNS::contains).toArray(String[]::new);
    }

    public String getSearchExt1() {
        return searchExt1;
    }

    public void setSearchExt1(String searchExt1) {
        this.searchExt1 = searchExt1;
    }

	public String getUserno() {
		return userno;
	}

	public void setUserno(String userno) {
		this.userno = userno;
	}
    
}
 