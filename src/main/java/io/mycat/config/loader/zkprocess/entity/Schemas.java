package io.mycat.config.loader.zkprocess.entity;

import java.util.ArrayList;
import java.util.List;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlRootElement;

import io.mycat.config.loader.zkprocess.entity.schema.datahost.DataHost;
import io.mycat.config.loader.zkprocess.entity.schema.datanode.DataNode;
import io.mycat.config.loader.zkprocess.entity.schema.schema.Schema;

/**
 * ZooKeeper 配置同步使用的 Schemas 模型。
 * XML 绑定涉及 schema、dataNode、dataHost，序列化与还原时沿用这些字段。
 */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlRootElement(namespace = "http://io.mycat/", name = "schema")
public class Schemas {
    /**
     * 配制的逻辑表信息
    * @字段说明 schema
    */
    private List<Schema> schema;

    /**
     * 配制的表对应的数据库信息
    * @字段说明 dataNode
    */
    private List<DataNode> dataNode;

    /**
     * 用于指定数据信息
    * @字段说明 dataHost
    */
    private List<DataHost> dataHost;

    public List<Schema> getSchema() {
        if (this.schema == null) {
            schema = new ArrayList<>();
        }
        return schema;
    }

    /** SchemaszkToxmlLoader.zktoSchemasBean 会在此写入 schema，随后按当前对象的生命周期保存。 */
    public void setSchema(List<Schema> schema) {
        this.schema = schema;
    }

    /** 读取逻辑节点名或当前配置指定的节点集合。 */
    public List<DataNode> getDataNode() {
        if (this.dataNode == null) {
            dataNode = new ArrayList<>();
        }
        return dataNode;
    }

    /** 更新逻辑节点名或当前配置指定的节点集合。 */
    public void setDataNode(List<DataNode> dataNode) {
        this.dataNode = dataNode;
    }

    /** 读取dataNode 引用的物理主机组。 */
    public List<DataHost> getDataHost() {
        if (this.dataHost == null) {
            dataHost = new ArrayList<>();
        }
        return dataHost;
    }

    /** 更新dataNode 引用的物理主机组。 */
    public void setDataHost(List<DataHost> dataHost) {
        this.dataHost = dataHost;
    }

    /** 把当前 Schemas 的状态整理为日志文本，输出中的字段顺序由本方法的追加顺序决定。 */
    @Override
    public String toString() {
        StringBuilder builder = new StringBuilder();
        builder.append("Schemas [schema=");
        builder.append(schema);
        builder.append(", dataNode=");
        builder.append(dataNode);
        builder.append(", dataHost=");
        builder.append(dataHost);
        builder.append("]");
        return builder.toString();
    }

}
