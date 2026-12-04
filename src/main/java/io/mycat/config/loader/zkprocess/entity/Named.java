package io.mycat.config.loader.zkprocess.entity;

/**
 * ZooKeeper 配置同步使用的 Named 模型。与 XML 配置对象共同参与序列化。
 * presentation a object have a filed name.
 */
public interface Named {
    /**
     * 获得属性的名称
    * 方法描述
    * @return
    * @创建日期 2016年9月15日
    */
    String getName();
}
