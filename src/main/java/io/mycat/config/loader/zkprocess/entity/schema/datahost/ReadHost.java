package io.mycat.config.loader.zkprocess.entity.schema.datahost;

import java.util.List;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlAttribute;
import javax.xml.bind.annotation.XmlTransient;
import javax.xml.bind.annotation.XmlType;

/**
 * ZooKeeper 配置同步使用的 ReadHost 模型。XML 绑定涉及 weight，序列化与还原时沿用这些字段。
 * <readHost host="" url="" password="" user=""></readHost>
* 源文件名：ReadHost.java
* 文件版本：1.0.0
* 创建作者：liujun
* 创建日期：2016年9月15日
* 修改作者：liujun
* 修改日期：2016年9月15日
* 文件描述：TODO
* 版权所有：Copyright 2016 zjhz, Inc. All Rights Reserved.
*/
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "readHost")
public class ReadHost extends WriteHost {

    @XmlAttribute
    protected String weight;

    public String getWeight() {
        return weight;
    }

    public void setWeight(String weight) {
        this.weight = weight;
    }

    @XmlTransient
    @Override
    public List<ReadHost> getReadHost() {
        return super.getReadHost();
    }

    /** 把当前 ReadHost 的状态整理为日志文本，输出中的字段顺序由本方法的追加顺序决定。 */
    @Override
    public String toString() {
        StringBuilder builder = new StringBuilder();
        builder.append("ReadHost [weight=");
        builder.append(weight);
        builder.append("]");
        return builder.toString();
    }

}
