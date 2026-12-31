package gu.common;

import java.util.List;

public class TreeVO {
    private String key;
    private String title;
    private String parent;
    private boolean folder;
    private List children;
    
    public String getKey() {
        return key;
    }
    
    public void setKey(String key) {
        this.key = key;
    }
    
    public String getTitle() {
        return title;
    }
    
    public void setTitle(String title) {
        this.title = title;
    }
    
    public String getParent() {
        return parent;
    }
    
    public void setParent(String parent) {
        this.parent = parent;
    }
    
    public List getChildren() {
        return children;
    }
    
    public void setChildren(List children) {
        this.children = children;
    }
    
    public boolean isFolder() {
        return folder;
    }
    
    public void setFolder(boolean folder) {
        this.folder = folder;
    }
    
   
}