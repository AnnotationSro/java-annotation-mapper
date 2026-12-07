package sk.annotation.library.jam.example.ex41;

import org.junit.jupiter.api.Test;
import sk.annotation.library.jam.utils.MapperUtil;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

public class CategoryMapperTest {
    private final CategoryMapper mapper = MapperUtil.getMapper(CategoryMapper.class);

    private static Category tree() {
        Category root = new Category();
        root.setName("Furniture");
        root.addChild("Chairs");
        root.addChild("Tables");
        return root;
    }

    @Test
    public void cyclicTreeIsCreated() {
        CategoryDTO dto = mapper.toDTO(tree());

        assertEquals("Furniture", dto.getName());
        assertEquals(2, dto.getChildren().size());
        assertSame(dto, dto.getChildren().get(0).getParent());
        assertSame(dto, dto.getChildren().get(1).getParent());
    }

    @Test
    public void cyclicTreeIsUpdatedInPlace() {
        CategoryDTO target = new CategoryDTO();
        target.setName("Old");
        target.addChild("Old child");

        CategoryDTO result = mapper.update(tree(), target);

        assertSame(target, result);
        assertEquals("Furniture", target.getName());
        assertEquals(2, target.getChildren().size());
        assertEquals("Chairs", target.getChildren().get(0).getName());
        assertSame(target, target.getChildren().get(0).getParent());
        assertSame(target, target.getChildren().get(1).getParent());
    }

    @Test
    public void selfReferenceIsUpdated() {
        Category category = new Category();
        category.setName("Loop");
        category.setParent(category);
        CategoryDTO target = new CategoryDTO();
        target.setParent(target);

        mapper.update(category, target);

        assertEquals("Loop", target.getName());
        assertSame(target, target.getParent());
    }
}
