package com.lcsk42.frameworks.starter.database.mybatisplus.mapper;

import org.junit.jupiter.api.Test;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BaseMapperTest {

    static class DemoEntity {
    }

    interface DemoMapper extends BaseMapper<DemoEntity> {
    }

    interface GenericMapper<T> extends BaseMapper<T> {
    }

    interface ExtendedDemoMapper extends GenericMapper<DemoEntity> {
    }

    @SuppressWarnings("unchecked")
    private static <M> M proxy(Class<M> mapperInterface) {
        InvocationHandler handler = (proxy, method, args) -> {
            if (method.isDefault()) {
                return InvocationHandler.invokeDefault(proxy, method, args);
            }
            throw new UnsupportedOperationException(method.getName());
        };
        return (M) Proxy.newProxyInstance(mapperInterface.getClassLoader(),
                new Class<?>[] {mapperInterface}, handler);
    }

    @Test
    void shouldResolveEntityClassThroughJdkProxy() {
        DemoMapper mapper = proxy(DemoMapper.class);
        assertEquals(DemoEntity.class, mapper.currentEntityClass());
    }

    @Test
    void shouldResolveEntityClassThroughGenericSuperInterface() {
        ExtendedDemoMapper mapper = proxy(ExtendedDemoMapper.class);
        assertEquals(DemoEntity.class, mapper.currentEntityClass());
    }

}
