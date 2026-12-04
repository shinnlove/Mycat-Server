package io.mycat.config.loader.zkprocess.entity;

/**
 * ZooKeeper 配置同步使用的 Propertied 模型。与 XML 配置对象共同参与序列化。
 * Created by lion on 12/8/15.
 */
public interface Propertied {
    void addProperty(Property property);
}
