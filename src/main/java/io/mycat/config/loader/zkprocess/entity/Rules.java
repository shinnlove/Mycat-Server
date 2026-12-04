package io.mycat.config.loader.zkprocess.entity;

import java.util.ArrayList;
import java.util.List;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlRootElement;

import io.mycat.config.loader.zkprocess.entity.rule.function.Function;
import io.mycat.config.loader.zkprocess.entity.rule.tablerule.TableRule;

/**
 * ZooKeeper 配置同步使用的 Rules 模型。
 * XML 绑定涉及 tableRule、function，序列化与还原时沿用这些字段。
 */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlRootElement(namespace = "http://io.mycat/", name = "rule")
public class Rules {

    /**
     * 表的路由配制信息
    * @字段说明 tableRule
    */
    protected List<TableRule> tableRule;

    /**
     * 指定的方法信息
    * @字段说明 function
    */
    protected List<Function> function;

    public List<TableRule> getTableRule() {
        if (this.tableRule == null) {
            tableRule = new ArrayList<>();
        }
        return tableRule;
    }

    /**
     * RuleFunctionCacheListener.zktoRulesBean 会在此写入 tableRule，随后按当前对象的生命周期保存。
     */
    public void setTableRule(List<TableRule> tableRule) {
        this.tableRule = tableRule;
    }

    public List<Function> getFunction() {
        if (this.function == null) {
            function = new ArrayList<>();
        }
        return function;
    }

    /** RuleFunctionCacheListener.zktoRulesBean 会在此写入 function，随后按当前对象的生命周期保存。 */
    public void setFunction(List<Function> function) {
        this.function = function;
    }

    /** 把当前 Rules 的状态整理为日志文本，输出中的字段顺序由本方法的追加顺序决定。 */
    @Override
    public String toString() {
        StringBuilder builder = new StringBuilder();
        builder.append("Rules [tableRule=");
        builder.append(tableRule);
        builder.append(", function=");
        builder.append(function);
        builder.append("]");
        return builder.toString();
    }


}
