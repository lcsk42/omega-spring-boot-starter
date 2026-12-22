package com.lcsk42.frameworks.starter.database.mybatisplus.mapper;

import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.baomidou.mybatisplus.extension.conditions.query.QueryChainWrapper;
import com.baomidou.mybatisplus.extension.conditions.update.LambdaUpdateChainWrapper;
import com.baomidou.mybatisplus.extension.conditions.update.UpdateChainWrapper;
import com.baomidou.mybatisplus.extension.toolkit.ChainWrappers;
import com.baomidou.mybatisplus.extension.toolkit.Db;
import org.springframework.core.GenericTypeResolver;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;

/**
 * Mapper 基类
 *
 * @param <T> 实体类
 */
public interface BaseMapper<T>
        extends com.baomidou.mybatisplus.core.mapper.BaseMapper<T> {

    /**
     * 批量插入记录
     *
     * @param entityList 实体列表
     * @return 是否成功
     */
    default boolean insertBatch(Collection<T> entityList) {
        return Db.saveBatch(entityList);
    }

    /**
     * 批量更新记录
     *
     * @param entityList 实体列表
     * @return 是否成功
     */
    default boolean updateBatchById(Collection<T> entityList) {
        return Db.updateBatchById(entityList);
    }

    /**
     * 链式查询
     *
     * @return QueryWrapper 的包装类
     */
    default QueryChainWrapper<T> query() {
        return ChainWrappers.queryChain(this);
    }

    /**
     * 链式查询（lambda 式）
     *
     * @return LambdaQueryWrapper 的包装类
     */
    default LambdaQueryChainWrapper<T> lambdaQuery() {
        return ChainWrappers.lambdaQueryChain(this, this.currentEntityClass());
    }

    /**
     * 链式查询（lambda 式）
     *
     * @param entity 实体对象
     * @return LambdaQueryWrapper 的包装类
     */
    default LambdaQueryChainWrapper<T> lambdaQuery(T entity) {
        return ChainWrappers.lambdaQueryChain(this, entity);
    }

    /**
     * 链式更改
     *
     * @return UpdateWrapper 的包装类
     */
    default UpdateChainWrapper<T> update() {
        return ChainWrappers.updateChain(this);
    }

    /**
     * 链式更改（lambda 式）
     *
     * @return LambdaUpdateWrapper 的包装类
     */
    default LambdaUpdateChainWrapper<T> lambdaUpdate() {
        return ChainWrappers.lambdaUpdateChain(this);
    }

    /**
     * 获取实体类 Class 对象
     *
     * @return 实体类 Class 对象
     */
    @SuppressWarnings("unchecked")
    default Class<T> currentEntityClass() {
        Class<?> entityClass = resolveEntityClass(getClass());
        if (entityClass == null) {
            throw new IllegalStateException(
                    "无法从 Mapper 类型解析实体类: " + getClass().getName());
        }
        return (Class<T>) entityClass;
    }

    /**
     * 从 Mapper 接口（或其父接口）解析泛型参数对应的实体类。
     * MyBatis Mapper 是 JDK 动态代理，直接读取 {@code getGenericSuperclass()} 会得到
     * {@code java.lang.reflect.Proxy}，因此需要沿接口层级解析泛型参数。
     */
    private static Class<?> resolveEntityClass(Class<?> type) {
        Set<Class<?>> visited = new HashSet<>();
        Deque<Class<?>> queue = new ArrayDeque<>();
        queue.add(type);
        while (!queue.isEmpty()) {
            Class<?> current = queue.poll();
            if (!visited.add(current)) {
                continue;
            }
            if (current != BaseMapper.class
                    && current != com.baomidou.mybatisplus.core.mapper.BaseMapper.class) {
                Class<?> entityClass = GenericTypeResolver.resolveTypeArgument(current,
                        BaseMapper.class);
                if (entityClass == null) {
                    entityClass = GenericTypeResolver.resolveTypeArgument(current,
                            com.baomidou.mybatisplus.core.mapper.BaseMapper.class);
                }
                if (entityClass != null) {
                    return entityClass;
                }
            }
            for (Class<?> anInterface : current.getInterfaces()) {
                queue.add(anInterface);
            }
            Class<?> superClass = current.getSuperclass();
            if (superClass != null && superClass != Object.class) {
                queue.add(superClass);
            }
        }
        return null;
    }
}
