package io.mycat.backend.jdbc;

import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.concurrent.TimeUnit;

import com.alibaba.druid.pool.DruidDataSource;
import com.google.common.collect.Lists;

import io.mycat.MycatServer;
import io.mycat.backend.datasource.PhysicalDatasource;
import io.mycat.backend.heartbeat.DBHeartbeat;
import io.mycat.backend.mysql.nio.handler.ResponseHandler;
import io.mycat.config.model.DBHostConfig;
import io.mycat.config.model.DataHostConfig;
import io.mycat.net.NIOConnector;
import io.mycat.net.NIOProcessor;

/**
 * 默认 schema.xml 声明 dbDriver 为 jdbc，因而这个数据源是默认示例真正采用的实现。
 * 物理 JDBC 连接由 DruidDataSource 提供。
 */
public class JDBCDatasource extends PhysicalDatasource {

	private DruidDataSource dataSource;
	
	static {		
		// 加载可能的驱动
		List<String> drivers = Lists.newArrayList(
				"com.mysql.jdbc.Driver", 
				"io.mycat.backend.jdbc.mongodb.MongoDriver",
				"io.mycat.backend.jdbc.sequoiadb.SequoiaDriver", 
				"oracle.jdbc.OracleDriver",
				"com.microsoft.sqlserver.jdbc.SQLServerDriver",
				"net.sourceforge.jtds.jdbc.Driver",
				"org.apache.hive.jdbc.HiveDriver",
				"com.ibm.db2.jcc.DB2Driver", 
				"org.postgresql.Driver");
		
		for (String driver : drivers) {
			try {
				Class.forName(driver);
			} catch (ClassNotFoundException ignored) {
			}
		}
	}
	
	/** 在 ConfigInitializer.createDataSource 中可查到这里的实参和返回后的处理。 */
	public JDBCDatasource(DBHostConfig config, DataHostConfig hostConfig, boolean isReadNode) {
		super(config, hostConfig, isReadNode);
		DBHostConfig curConfig = getConfig();
		this.dataSource = new DruidDataSource();
		dataSource.setUrl(curConfig.getUrl());
		dataSource.setUsername(curConfig.getUser());
		dataSource.setPassword(curConfig.getPassword());
		dataSource.setMaxWait(TimeUnit.SECONDS.toMillis(1));
		dataSource.setMaxActive(curConfig.getMaxCon());
		dataSource.setMinIdle(curConfig.getMinCon());
	}

	public Connection getDruidConnection() throws SQLException {
		return this.dataSource.getConnection();
	}

	@Override
	public DBHeartbeat createHeartBeat() {
		return new JDBCHeartbeat(this);
	}

	/** 后续调用可在 MycatServer.nextProcessor 中继续追踪。 */
	@Override
	public void createNewConnection(ResponseHandler handler,String schema) throws IOException {
		DBHostConfig cfg = getConfig();
		JDBCConnection c = new JDBCConnection();
		c.setHost(cfg.getIp());
		c.setPort(cfg.getPort());
		c.setPool(this);
		c.setSchema(schema);
		c.setDbType(cfg.getDbType());
		c.setFromSlaveDB(isReadNode());
		
		NIOProcessor processor = (NIOProcessor) MycatServer.getInstance().nextProcessor();
		c.setProcessor(processor);
		c.setId(NIOConnector.ID_GENERATOR.getId());  //复用mysql的Backend的ID，需要在process中存储

		processor.addBackend(c);
		try {
			Connection con = getConnection();
			// c.setIdleTimeout(pool.getConfig().getIdleTimeout());
			c.setCon(con);
			// notify handler
			// 通过与原生驱动相同的回调交回连接，单节点和多节点执行器都从这里接续。
			handler.connectionAcquired(c);
		} catch (Exception e) {
			handler.connectionError(e, c);
		}
	}
	

	@Override
	public boolean testConnection(String schema) throws IOException {
		boolean isConnected = false;	
		
		Connection connection = null;
		Statement statement = null;
		try {
			DBHostConfig cfg = getConfig();
			connection = DriverManager.getConnection(cfg.getUrl(), cfg.getUser(), cfg.getPassword());
			statement = connection.createStatement();			
			if (connection != null && statement != null) {
				isConnected = true;
			}			
		} catch (SQLException e) {
			e.printStackTrace();
		} finally {			
			if (statement != null) {
				try { statement.close(); } catch (SQLException e) {}
			}
			
			if (connection != null) {
				try { connection.close(); } catch (SQLException e) {}
			}
		}		
		return isConnected;
	}

    /** 在 JDBCHeartbeat.heartbeat 中可查到这里的实参和返回后的处理。 */
    Connection getConnection() throws SQLException {
        DBHostConfig cfg = getConfig();
		Connection connection = DriverManager.getConnection(cfg.getUrl(), cfg.getUser(), cfg.getPassword());
		String initSql=getHostConfig().getConnectionInitSql();
		if (initSql != null && !"".equals(initSql)) {
			Statement statement = null;
			try {
				statement = connection.createStatement();
				statement.execute(initSql);
			} finally {
				if (statement != null) {
					statement.close();
				}
			}
		}
		return connection;
    }
    
}
