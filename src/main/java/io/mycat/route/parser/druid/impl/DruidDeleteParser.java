package io.mycat.route.parser.druid.impl;

import java.sql.SQLNonTransientException;

import com.alibaba.druid.sql.ast.SQLStatement;
import com.alibaba.druid.sql.dialect.mysql.ast.statement.MySqlDeleteStatement;

import io.mycat.MycatServer;
import io.mycat.cache.CachePool;
import io.mycat.config.model.SchemaConfig;
import io.mycat.config.model.TableConfig;
import io.mycat.route.RouteResultset;
import io.mycat.util.StringUtil;

/** 从 DELETE 语法树提取目标表及条件，供下游决定影响的物理节点。 */
public class DruidDeleteParser extends DefaultDruidParser {
	/** 后续调用可在 StringUtil.removeBackquote 中继续追踪。 */
	@Override
	public void statementParse(SchemaConfig schema, RouteResultset rrs, SQLStatement stmt) throws SQLNonTransientException {
		MySqlDeleteStatement delete = (MySqlDeleteStatement)stmt;
		String tableName = StringUtil.removeBackquote(delete.getTableName().getSimpleName().toUpperCase());
		if (!ctx.getTables().contains(tableName)) {
			ctx.addTable(tableName);
		}

		//在解析SQL时清空该表的主键缓存
		TableConfig tableConfig = schema.getTables().get(tableName);
		if (tableConfig != null && !tableConfig.primaryKeyIsPartionKey()) {
			String cacheName = schema.getName() + "_" + tableName;
			cacheName = cacheName.toUpperCase();
			for (CachePool value : MycatServer.getInstance().getCacheService().getAllCachePools().values()) {
				value.clearCache(cacheName);
				value.getCacheStatic().reset();
			}
		}
	}
}

