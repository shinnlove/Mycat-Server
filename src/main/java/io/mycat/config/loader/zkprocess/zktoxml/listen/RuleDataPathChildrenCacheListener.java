package io.mycat.config.loader.zkprocess.zktoxml.listen;

import io.mycat.MycatServer;
import io.mycat.config.model.SchemaConfig;
import io.mycat.config.model.SystemConfig;
import io.mycat.config.model.TableConfig;
import io.mycat.config.model.rule.RuleConfig;
import io.mycat.route.function.AbstractPartitionAlgorithm;
import io.mycat.route.function.ReloadFunction;
import org.apache.curator.framework.CuratorFramework;
import org.apache.curator.framework.recipes.cache.ChildData;
import org.apache.curator.framework.recipes.cache.PathChildrenCacheEvent;
import org.apache.curator.framework.recipes.cache.PathChildrenCacheListener;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.Map;

/**
 * 接收 ZooKeeper 中的配置变化。监听的路径和回调决定哪些配置项会被同步。
 * Created by magicdoom on 2016/10/27.
 */
public class RuleDataPathChildrenCacheListener implements PathChildrenCacheListener {
    /** 后续调用可在 RuleDataPathChildrenCacheListener.add 中继续追踪。 */
    @Override
    public void childEvent(CuratorFramework client, PathChildrenCacheEvent event) throws Exception {
        ChildData data = event.getData();
        switch (event.getType()) {

            case CHILD_ADDED:

                add(data.getPath().substring(data.getPath().lastIndexOf("/") + 1), event.getData().getData());
                break;
            case CHILD_REMOVED:
                delete(data.getPath().substring(data.getPath().lastIndexOf("/") + 1), event.getData().getData());
                ;
                break;
            case CHILD_UPDATED:
                add(data.getPath().substring(data.getPath().lastIndexOf("/") + 1), event.getData().getData());
                break;
            default:
                break;
        }
    }


    /** 从表规则取回启动时绑定的算法实例，计算的是表内节点位置。 */
    private void reloadRuleData(String name) {
        String tableName = name.substring(name.lastIndexOf("_") + 1, name.indexOf("."));
        String ruleName = name.substring(0, name.indexOf("."));
        Map<String, SchemaConfig> schemaConfigMap = MycatServer.getInstance().getConfig().getSchemas();
        for (SchemaConfig schemaConfig : schemaConfigMap.values()) {
            TableConfig tableConfig = schemaConfig.getTables().get(tableName.toUpperCase());
            if (tableConfig == null) continue;
            RuleConfig rule = tableConfig.getRule();
            AbstractPartitionAlgorithm function = rule.getRuleAlgorithm();
            if (function instanceof ReloadFunction) {
                ((ReloadFunction) function).reload();
            }
        }
    }

    /** 后续调用可在 RuleDataPathChildrenCacheListener.reloadRuleData 中继续追踪。 */
    private void add(String name, byte[] data) throws IOException {
        Path ruledataPath = Paths.get(SystemConfig.getHomePath(), "conf", "ruledata");
        if (!Files.exists(ruledataPath)) {
            Files.createDirectory(ruledataPath);
        }
        Path file = ruledataPath.resolve(name);
        Files.write(file, data, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        reloadRuleData(name);
    }

    private void delete(String name, byte[] data) throws IOException {
        File file = new File(
                SystemConfig.getHomePath() + File.separator + "conf" + File.separator + "ruledata",
                name);
        if (file.exists())
            file.delete();
    }

}
