package sk.annotation.library.jam.example.ex41;

import java.util.ArrayList;
import java.util.List;

public class CategoryDTO {
    private String name;
    private CategoryDTO parent;
    private List<CategoryDTO> children = new ArrayList<>();

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public CategoryDTO getParent() {
        return parent;
    }

    public void setParent(CategoryDTO parent) {
        this.parent = parent;
    }

    public List<CategoryDTO> getChildren() {
        return children;
    }

    public void setChildren(List<CategoryDTO> children) {
        this.children = children;
    }

    public CategoryDTO addChild(String childName) {
        CategoryDTO child = new CategoryDTO();
        child.setName(childName);
        child.setParent(this);
        children.add(child);
        return child;
    }
}
