package com.lcsk42.frameworks.starter.database.mybatisplus.handler;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.apache.ibatis.reflection.MetaObject;
import org.apache.ibatis.reflection.SystemMetaObject;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class CustomMetaObjectHandlerTest {

    @TableName("test_entity")
    static class Entity {
        @TableField(fill = FieldFill.INSERT)
        public Boolean deleted;
        @TableField(fill = FieldFill.INSERT)
        public LocalDateTime createTime;
        @TableField(fill = FieldFill.INSERT_UPDATE)
        public LocalDateTime updateTime;
        public String name;
    }

    @BeforeAll
    static void initTableInfo() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""),
                Entity.class);
    }

    @Test
    void fillsInsertAndUpdateFields() {
        Entity entity = new Entity();
        MetaObject metaObject = SystemMetaObject.forObject(entity);
        CustomMetaObjectHandler handler = new CustomMetaObjectHandler();

        handler.insertFill(metaObject);
        assertThat(entity.deleted).isFalse();
        assertThat(entity.createTime).isNotNull();
        assertThat(entity.updateTime).isNotNull();

        LocalDateTime createTime = entity.createTime;
        entity.updateTime = null;
        MetaObject updateMetaObject = SystemMetaObject.forObject(entity);
        handler.updateFill(updateMetaObject);
        assertThat(entity.updateTime).isNotNull();
        assertThat(entity.createTime).isEqualTo(createTime);
    }

    @Test
    void doesNotOverrideExistingValuesOnInsert() {
        Entity entity = new Entity();
        LocalDateTime existing = LocalDateTime.of(2020, 1, 1, 0, 0);
        entity.createTime = existing;
        entity.deleted = true;

        new CustomMetaObjectHandler().insertFill(SystemMetaObject.forObject(entity));
        assertThat(entity.createTime).isEqualTo(existing);
        assertThat(entity.deleted).isTrue();
    }
}
