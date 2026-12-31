package gu.common;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.core.JacksonException;

public class TreeMaker {
    static final Logger LOGGER = LoggerFactory.getLogger(TreeMaker.class);

    /**
     * 부모코드를 이용하여 계층형 트리 구성. 받은 목록은 캐시된 것일 수 있으므로 복사해서 사용한다.
     */
    public String makeTreeByHierarchy(List<?> listview) {
        List<TreeVO> rootlist = new ArrayList<TreeVO>();
        Map<String, TreeVO> nodes = new LinkedHashMap<String, TreeVO>();
        
        for (Object obj : listview) {
            TreeVO src = (TreeVO) obj;
            TreeVO node = new TreeVO();
            node.setKey(src.getKey());
            node.setTitle(src.getTitle());
            node.setParent(src.getParent());
            nodes.put(node.getKey(), node);
        }
        for (TreeVO node : nodes.values()) {
            if (node.getParent() == null) {
                rootlist.add(node);
                continue;
            }
            TreeVO parent = nodes.get(node.getParent());
            if (parent == null) {
                continue;
            }
            if (parent.getChildren() == null) {
                parent.setChildren(new ArrayList<Object>());
            }
            parent.getChildren().add(node);
            parent.setFolder(true);
        }

        String str = "";
        try {
            str = CommonUtil.MAPPER.writeValueAsString(rootlist);
        } catch (JacksonException ex) {
            LOGGER.error("TreeMaker", ex);
        }
        return str.replace("<", "\\u003c");    // <script> 안에 출력하므로 이름에 </script>가 있어도 끊기지 않도록
    }
}
