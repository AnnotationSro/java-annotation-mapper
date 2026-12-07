package sk.annotation.library.jam.example.ex30;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class RowInterceptorMapperTest {

    @Test
    public void interceptorIsCalledForEachElement() {
        RowInterceptorMapper mapper = new RowInterceptorMapperJAMImpl();

        assertEquals(Arrays.asList("1", "2"), mapper.toValues(Arrays.asList(1L, 2L)));
        assertEquals(Arrays.asList("1->1", "2->2"), mapper.calls);
    }

    @Test
    public void interceptorIsCalledForFieldAndListElements() {
        RowInterceptorMapper mapper = new RowInterceptorMapperJAMImpl();
        OrderIn in = new OrderIn();
        in.setId(10L);
        in.setItemIds(Arrays.asList(3L));

        OrderOut out = mapper.toOut(in);

        assertEquals("10", out.getId());
        assertEquals(Arrays.asList("3"), out.getItemIds());
        assertEquals(Arrays.asList("10->10", "3->3"), mapper.calls);
    }
}
