package io.mycat.route.function;

/**
 * 允许路由器取回最近计算的槽号，以便迁移检查或带槽字段的写入同时携带槽位信息。
 * Created by magicdoom on 2016/9/17.
 */
public interface SlotFunction {
    int slotValue();
}
