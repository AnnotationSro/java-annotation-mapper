package sk.annotation.library.jam.example.ex41;

import java.util.ArrayList;
import java.util.List;

public class Category {
    private String name;
    private Category parent;
    private List<Category> children = new ArrayList<>();

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Category getParent() {
        return parent;
    }

    public void setParent(Category parent) {
        this.parent = parent;
    }

    public List<Category> getChildren() {
        return children;
    }

    public void setChildren(List<Category> children) {
        this.children = children;
    }

    public Category addChild(String childName) {
        Category child = new Category();
        child.setName(childName);
        child.setParent(this);
        children.add(child);
        return child;
    }
}
