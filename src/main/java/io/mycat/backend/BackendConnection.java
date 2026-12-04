package io.mycat.backend;

import java.io.IOException;
import java.io.UnsupportedEncodingException;

import io.mycat.backend.mysql.nio.handler.ResponseHandler;
import io.mycat.net.ClosableConnection;
import io.mycat.route.RouteResultsetNode;
import io.mycat.server.ServerConnection;

/**
 * 节点执行器使用的统一后端连接契约。
 * 连接可以由 MySQL 原生协议、PostgreSQL 或 JDBC 实现，结果统一回调 ResponseHandler。
 */
public interface BackendConnection extends ClosableConnection {
	public boolean isModifiedSQLExecuted();

	public boolean isFromSlaveDB();

	public String getSchema();

	public void setSchema(String newSchema);

	public long getLastTime();

	public boolean isClosedOrQuit();

	public void setAttachment(Object attachment);

	public void quit();

	public void setLastTime(long currentTimeMillis);

	public void release();

	public boolean setResponseHandler(ResponseHandler commandHandler);

	public void commit();

	public void query(String sql) throws UnsupportedEncodingException;

	public Object getAttachment();

    public void closeWithoutRsp(String reason);

	// public long getThreadId();



	public void execute(RouteResultsetNode node, ServerConnection source,
			boolean autocommit) throws IOException;

	public void recordSql(String host, String schema, String statement);

	/** 区分同步后端会话状态的回执与实际业务语句的回执，调用方据此决定是否继续处理该响应。 */
	public boolean syncAndExcute();

	public void rollback();

	public boolean isBorrowed();

	public void setBorrowed(boolean borrowed);

	public int getTxIsolation();

	public boolean isAutocommit();

	public boolean isTxReadonly();
	public int getSqlSelectLimit();

	public long getId();

	public void discardClose(String reason);

	public void query(String sql, int charsetIndex);

	public boolean checkAlive();

    public void disableRead();

    public void enableRead();

}
