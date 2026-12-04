package io.mycat.route.function;

/**
 * 从 RuleDataPathChildrenCacheListener.reloadRuleData 可以跟到这里的 reload 调用。
 * Created by magicdoom on 2016/9/17.
 */
public interface ReloadFunction {
   void reload();
}
