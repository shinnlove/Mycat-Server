package io.mycat.backend.postgresql;

import io.mycat.backend.datasource.PhysicalDatasource;
import io.mycat.backend.heartbeat.DBHeartbeat;
import io.mycat.backend.mysql.nio.handler.ResponseHandler;
import io.mycat.backend.postgresql.heartbeat.PostgreSQLHeartbeat;
import io.mycat.config.model.DBHostConfig;
import io.mycat.config.model.DataHostConfig;

import java.io.IOException;

// 原生 PostgreSQL 后端的数据源入口，按该协议创建后端连接与心跳。
/*******************
 * PostgreSQL 后端数据源实现
 * @author Coollf
 *
 */
public class PostgreSQLDataSource extends PhysicalDatasource {
	private final PostgreSQLBackendConnectionFactory factory;

	public PostgreSQLDataSource(DBHostConfig config, DataHostConfig hostConfig,
			boolean isReadNode) {
		super(config, hostConfig, isReadNode);
		this.factory = new PostgreSQLBackendConnectionFactory();
	}

	@Override
	public DBHeartbeat createHeartBeat() {
		return new PostgreSQLHeartbeat(this);
	}

	/** 后续调用可在 PostgreSQLBackendConnectionFactory.make 中继续追踪。 */
	@Override
	public void createNewConnection(ResponseHandler handler, String schema)
			throws IOException {
		factory.make(this, handler, schema);
	}

	@Override
	public boolean testConnection(String schema) throws IOException {
		// TODO Auto-generated method stub
		return true;
	}

}
