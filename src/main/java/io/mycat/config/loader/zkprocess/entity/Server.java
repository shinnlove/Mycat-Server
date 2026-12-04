package io.mycat.config.loader.zkprocess.entity;

import java.util.List;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.XmlRootElement;

import io.mycat.config.loader.zkprocess.entity.server.System;
import io.mycat.config.loader.zkprocess.entity.server.user.User;

/**
 * ZooKeeper 配置同步使用的 Server 模型。
 * XML 绑定涉及 system、user，序列化与还原时沿用这些字段。
 */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlRootElement(namespace = "http://io.mycat/", name = "server")
public class Server {

    @XmlElement(required = true)
    protected System system;

    @XmlElement(required = true)
    protected List<User> user;

    /** 在 ServerzkToxmlLoader.notiflyProcess 中读取 system，可从该调用定位这一状态的使用时机。 */
    public System getSystem() {
        return system;
    }

    /** ServerzkToxmlLoader.zktoServerBean 会在此写入 system，随后按当前对象的生命周期保存。 */
    public void setSystem(System value) {
        this.system = value;
    }

    /** 在 ServerxmlTozkLoader.xmlTozkServerJson 中读取 user，可从该调用定位这一状态的使用时机。 */
    public List<User> getUser() {
        return user;
    }

    /** ServerzkToxmlLoader.zktoServerBean 会在此写入 user，随后按当前对象的生命周期保存。 */
    public void setUser(List<User> user) {
        this.user = user;
    }

    /** 把当前 Server 的状态整理为日志文本，输出中的字段顺序由本方法的追加顺序决定。 */
    @Override
    public String toString() {
        StringBuilder builder = new StringBuilder();
        builder.append("Server [system=");
        builder.append(system);
        builder.append(", user=");
        builder.append(user);
        builder.append("]");
        return builder.toString();
    }

}
