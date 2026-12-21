package com.lcsk42.frameworks.starter.json.jackson.util;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.lcsk42.frameworks.starter.designpattern.builder.Builder;

import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class JSONBuilder implements Builder<JsonNode> {

    private JSONBuilder() {
        this.rootNode = JacksonUtil.getObjectMapper().createObjectNode();
    }

    private final ObjectNode rootNode;

    /**
     * 开始构建
     *
     * @return {@link JSONBuilder }
     */
    public static JSONBuilder builder() {
        return new JSONBuilder();
    }

    /**
     * 添加 字符串
     *
     * @param key key 值
     * @param value 值
     * @return {@link JSONBuilder }
     */
    public JSONBuilder put(String key, String value) {
        Objects.requireNonNull(key, "Illegal null key detected");
        if (value != null) {
            rootNode.put(key, value);
        }
        return this;
    }

    /**
     * 添加 int
     *
     * @param key key 值
     * @param value 值
     * @return {@link JSONBuilder }
     */
    public JSONBuilder put(String key, int value) {
        Objects.requireNonNull(key, "Illegal null key detected");
        rootNode.put(key, value);
        return this;
    }

    /**
     * 添加 long
     *
     * @param key key 值
     * @param value 值
     * @return {@link JSONBuilder }
     */
    public JSONBuilder put(String key, long value) {
        Objects.requireNonNull(key, "Illegal null key detected");
        rootNode.put(key, value);
        return this;
    }

    /**
     * 添加 布尔
     *
     * @param key key 值
     * @param value 值
     * @return {@link JSONBuilder }
     */
    public JSONBuilder put(String key, boolean value) {
        Objects.requireNonNull(key, "Illegal null key detected");
        rootNode.put(key, value);
        return this;
    }

    /**
     * 添加 浮点
     *
     * @param key key 值
     * @param value 值
     * @return {@link JSONBuilder }
     */
    public JSONBuilder put(String key, double value) {
        Objects.requireNonNull(key, "Illegal null key detected");
        rootNode.put(key, value);
        return this;
    }

    /**
     * 添加 json
     *
     * @param key key 值
     * @param value 值
     * @return {@link JSONBuilder }
     */
    public JSONBuilder put(String key, JsonNode value) {
        Objects.requireNonNull(key, "Illegal null key detected");
        if (value != null) {
            rootNode.set(key, value);
        }
        return this;
    }

    /**
     * 添加 Object
     *
     * @param key key 值
     * @param value 值
     * @return {@link JSONBuilder }
     */
    public JSONBuilder put(String key, Object value) {
        Objects.requireNonNull(key, "Illegal null key detected");
        if (value != null) {
            rootNode.set(key, JacksonUtil.getObjectMapper().valueToTree(value));
        }
        return this;
    }

    /**
     * 添加 List 到 JSON
     *
     * @param key key 值
     * @param list list 参数
     * @return {@link JSONBuilder }
     */
    public JSONBuilder put(String key, List<?> list) {
        Objects.requireNonNull(key, "Illegal null key detected");
        if (list != null) {
            ArrayNode arrayNode = JacksonUtil.getObjectMapper().createArrayNode();
            for (Object item : list) {
                arrayNode.add(JacksonUtil.getObjectMapper().valueToTree(item));
            }
            rootNode.set(key, arrayNode);
        }
        return this;
    }

    /**
     * 添加 Map 到 JSON
     *
     * @param key key 值
     * @param map map 参数
     * @return {@link JSONBuilder }
     */
    public JSONBuilder put(String key, Map<?, ?> map) {
        Objects.requireNonNull(key, "Illegal null key detected");
        if (map != null) {
            ObjectNode objectNode = JacksonUtil.getObjectMapper().valueToTree(map);
            rootNode.set(key, objectNode);
        }
        return this;
    }

    /**
     * 构建
     *
     * @return {@link JsonNode }
     */
    @Override
    public JsonNode build() {
        return rootNode;
    }

    /**
     * 构建 json 字符串
     *
     * @return {@link String }
     */
    public String buildString() {
        return rootNode.toString();
    }
}
