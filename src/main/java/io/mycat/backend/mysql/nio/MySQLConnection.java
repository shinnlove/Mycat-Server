/*
 * Copyright (c) 2020, OpenCloudDB/MyCAT and/or its affiliates. All rights reserved.
 * DO NOT ALTER OR REMOVE COPYRIGHT NOTICES OR THIS FILE HEADER.
 *
 * This code is free software;Designed and Developed mainly by many Chinese 
 * opensource volunteers. you can redistribute it and/or modify it under the 
 * terms of the GNU General Public License version 2 only, as published by the
 * Free Software Foundation.
 *
 * This code is distributed in the hope that it will be useful, but WITHOUT
 * ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License
 * version 2 for more details (a copy is included in the LICENSE file that
 * accompanied this code).
 *
 * You should have received a copy of the GNU General Public License version
 * 2 along with this work; if not, write to the Free Software Foundation,
 * Inc., 51 Franklin St, Fifth Floor, Boston, MA 02110-1301 USA.
 * 
 * Any questions about this component can be directed to it's project Web address 
 * https://code.google.com/p/opencloudb/.
 *
 */
package io.mycat.backend.mysql.nio;

import java.io.UnsupportedEncodingException;
import java.nio.channels.NetworkChannel;
import java.security.NoSuchAlgorithmException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import io.mycat.MycatServer;
import io.mycat.backend.mysql.CharsetUtil;
import io.mycat.backend.mysql.SecurityUtil;
import io.mycat.backend.mysql.nio.handler.ResponseHandler;
import io.mycat.backend.mysql.xa.TxState;
import io.mycat.config.Capabilities;
import io.mycat.config.Isolations;
import io.mycat.net.BackendAIOConnection;
import io.mycat.net.mysql.AuthPacket;
import io.mycat.net.mysql.CommandPacket;
import io.mycat.net.mysql.HandshakePacket;
import io.mycat.net.mysql.MySQLPacket;
import io.mycat.net.mysql.QuitPacket;
import io.mycat.route.RouteResultsetNode;
import io.mycat.server.ServerConnection;
import io.mycat.server.parser.ServerParse;
import io.mycat.util.TimeUtil;
import io.mycat.util.exception.UnknownTxIsolationException;

/**
 * MySQL 原生后端连接。把逻辑库切换、字符集及事务状态与目标会话对齐后发送 SQL，并区分状态同步产生的响应与业务响应。
 * @author mycat
 */
public class MySQLConnection extends BackendAIOConnection {
	private static final Logger LOGGER = LoggerFactory
			.getLogger(MySQLConnection.class);
	private static final long CLIENT_FLAGS = initClientFlags();
	private volatile long lastTime; 
	private volatile String schema = null;
	private volatile String oldSchema;
	private volatile boolean borrowed = false;
	private volatile boolean modifiedSQLExecuted = false;
	private volatile int batchCmdCount = 0;

	/** 用能力位构造 Mycat 作为后端客户端时声明的协议特性，与前端代理向应用公布的能力位分别维护。 */
	private static long initClientFlags() {
		int flag = 0;
		flag |= Capabilities.CLIENT_LONG_PASSWORD;
		flag |= Capabilities.CLIENT_FOUND_ROWS;
		flag |= Capabilities.CLIENT_LONG_FLAG;
		flag |= Capabilities.CLIENT_CONNECT_WITH_DB;
		// flag |= Capabilities.CLIENT_NO_SCHEMA;
		boolean usingCompress=MycatServer.getInstance().getConfig().getSystem().getUseCompression()==1 ;
		if(usingCompress)
		{
			 flag |= Capabilities.CLIENT_COMPRESS;
		}
		flag |= Capabilities.CLIENT_ODBC;
		flag |= Capabilities.CLIENT_LOCAL_FILES;
		flag |= Capabilities.CLIENT_IGNORE_SPACE;
		flag |= Capabilities.CLIENT_PROTOCOL_41;
		flag |= Capabilities.CLIENT_INTERACTIVE;
		// flag |= Capabilities.CLIENT_SSL;
		flag |= Capabilities.CLIENT_IGNORE_SIGPIPE;
		flag |= Capabilities.CLIENT_TRANSACTIONS;
		// flag |= Capabilities.CLIENT_RESERVED;
		flag |= Capabilities.CLIENT_SECURE_CONNECTION;
		// client extension
		flag |= Capabilities.CLIENT_MULTI_STATEMENTS;
		flag |= Capabilities.CLIENT_MULTI_RESULTS;
		return flag;
	}

	private static final CommandPacket _READ_UNCOMMITTED = new CommandPacket();
	private static final CommandPacket _READ_COMMITTED = new CommandPacket();
	private static final CommandPacket _REPEATED_READ = new CommandPacket();
	private static final CommandPacket _SERIALIZABLE = new CommandPacket();
	private static final CommandPacket _AUTOCOMMIT_ON = new CommandPacket();
	private static final CommandPacket _AUTOCOMMIT_OFF = new CommandPacket();
	private static final CommandPacket _COMMIT = new CommandPacket();
	private static final CommandPacket _ROLLBACK = new CommandPacket();
	static {
		_READ_UNCOMMITTED.packetId = 0;
		_READ_UNCOMMITTED.command = MySQLPacket.COM_QUERY;
		_READ_UNCOMMITTED.arg = "SET SESSION TRANSACTION ISOLATION LEVEL READ UNCOMMITTED"
				.getBytes();
		_READ_COMMITTED.packetId = 0;
		_READ_COMMITTED.command = MySQLPacket.COM_QUERY;
		_READ_COMMITTED.arg = "SET SESSION TRANSACTION ISOLATION LEVEL READ COMMITTED"
				.getBytes();
		_REPEATED_READ.packetId = 0;
		_REPEATED_READ.command = MySQLPacket.COM_QUERY;
		_REPEATED_READ.arg = "SET SESSION TRANSACTION ISOLATION LEVEL REPEATABLE READ"
				.getBytes();
		_SERIALIZABLE.packetId = 0;
		_SERIALIZABLE.command = MySQLPacket.COM_QUERY;
		_SERIALIZABLE.arg = "SET SESSION TRANSACTION ISOLATION LEVEL SERIALIZABLE"
				.getBytes();
		_AUTOCOMMIT_ON.packetId = 0;
		_AUTOCOMMIT_ON.command = MySQLPacket.COM_QUERY;
		_AUTOCOMMIT_ON.arg = "SET autocommit=1".getBytes();
		_AUTOCOMMIT_OFF.packetId = 0;
		_AUTOCOMMIT_OFF.command = MySQLPacket.COM_QUERY;
		_AUTOCOMMIT_OFF.arg = "SET autocommit=0".getBytes();
		_COMMIT.packetId = 0;
		_COMMIT.command = MySQLPacket.COM_QUERY;
		_COMMIT.arg = "commit".getBytes();
		_ROLLBACK.packetId = 0;
		_ROLLBACK.command = MySQLPacket.COM_QUERY;
		_ROLLBACK.arg = "rollback".getBytes();
	}

	private MySQLDataSource pool;
	private boolean fromSlaveDB;
	private long threadId;
	private HandshakePacket handshake;
	private volatile int txIsolation;
	private volatile boolean autocommit;
	private volatile boolean txReadonly;
	/** 保存SET SQL_SELECT_LIMIT的值, default 解析为-1. */
	private volatile int sqlSelectLimit = -1;
	private long clientFlags;
	private boolean isAuthenticated;
	private String user;
	private String password;
	private Object attachment;
	private volatile ResponseHandler respHandler;

	private final AtomicBoolean isQuit;
	private volatile StatusSync statusSync;
	private volatile boolean metaDataSyned = true;
	private volatile int xaStatus = 0;

	/** 构造时保留 clientFlags、autocommit、fromSlaveDB、txReadonly，这些值随同一实例传给后续操作。 */
	public MySQLConnection(NetworkChannel channel, boolean fromSlaveDB) {
		super(channel);
		this.clientFlags = CLIENT_FLAGS;
		this.lastTime = TimeUtil.currentTimeMillis();
		this.isQuit = new AtomicBoolean(false);
		this.autocommit = true;
		this.fromSlaveDB = fromSlaveDB;
		// 设为默认值，免得每个初始化好的连接都要去同步一下
		this.txIsolation = MycatServer.getInstance().getConfig().getSystem().getTxIsolation();
		this.txReadonly = false;
	}

	/** 在 MultiNodeCoordinator.writeRecoverLog 中读取 xaStatus，可从该调用定位这一状态的使用时机。 */
	public int getXaStatus() {
		return xaStatus;
	}

	/** MultiNodeCoordinator.okResponse 会在此写入 xaStatus，随后按当前对象的生命周期保存。 */
	public void setXaStatus(int xaStatus) {
		this.xaStatus = xaStatus;
	}

	/** 后续调用可在 MySQLConnectionHandler.connectionError 中继续追踪。 */
	public void onConnectFailed(Throwable t) {
		if (handler instanceof MySQLConnectionHandler) {
			MySQLConnectionHandler theHandler = (MySQLConnectionHandler) handler;
			theHandler.connectionError(t);
		} else {
			((MySQLConnectionAuthenticator) handler).connectionError(this, t);
		}
	}

	/** 在 MultiNodeCoordinator.writeRecoverLog 中读取 schema，可从该调用定位这一状态的使用时机。 */
	public String getSchema() {
		return this.schema;
	}

	/** 调用现场见 MySQLConnectionFactory.make，可从那里追踪本次操作所处的流程。 */
	public void setSchema(String newSchema) {
		String curSchema = schema;
		if (curSchema == null) {
			this.schema = newSchema;
			this.oldSchema = newSchema;
		} else {
			this.oldSchema = curSchema;
			this.schema = newSchema;
		}
	}

	/** 在 ReloadConfig.reload_all 中读取 pool，可从该调用定位这一状态的使用时机。 */
	public MySQLDataSource getPool() {
		return pool;
	}

	/** MySQLConnectionFactory.make 会在此写入 pool，随后按当前对象的生命周期保存。 */
	public void setPool(MySQLDataSource pool) {
		this.pool = pool;
	}

	public String getUser() {
		return user;
	}

	/** MySQLConnectionFactory.make 会在此写入 user，随后按当前对象的生命周期保存。 */
	public void setUser(String user) {
		this.user = user;
	}

	/** MySQLConnectionFactory.make 会在此写入 password，随后按当前对象的生命周期保存。 */
	public void setPassword(String password) {
		this.password = password;
	}

	/** 在 MySQLConnectionAuthenticator.handle 中读取 handshake，可从该调用定位这一状态的使用时机。 */
	public HandshakePacket getHandshake() {
		return handshake;
	}

	/**
	 * MySQLConnectionAuthenticator.processHandShakePacket 会在此写入 handshake，随后按当前对象的生命周期保存。
	 */
	public void setHandshake(HandshakePacket handshake) {
		this.handshake = handshake;
	}

	/** 在 MultiNodeQueryHandler.connectionClose 中读取 threadId，可从该调用定位这一状态的使用时机。 */
	public long getThreadId() {
		return threadId;
	}

	/**
	 * MySQLConnectionAuthenticator.processHandShakePacket 会在此写入 threadId，随后按当前对象的生命周期保存。
	 */
	public void setThreadId(long threadId) {
		this.threadId = threadId;
	}

	public boolean isAuthenticated() {
		return isAuthenticated;
	}

	/**
	 * MySQLConnectionAuthenticator.handle 会在此写入 isAuthenticated，随后按当前对象的生命周期保存。
	 */
	public void setAuthenticated(boolean isAuthenticated) {
		this.isAuthenticated = isAuthenticated;
	}

	/** 在 MySQLConnectionAuthenticator.auth323 中读取 password，可从该调用定位这一状态的使用时机。 */
	public String getPassword() {
		return password;
	}

	/** 后续调用可在 AuthPacket.write 中继续追踪。 */
	public void authenticate() {
		AuthPacket packet = new AuthPacket();
		packet.packetId = 1;
		packet.clientFlags = clientFlags;
		packet.maxPacketSize = maxPacketSize;
		packet.charsetIndex = this.charsetIndex;
		packet.user = user;
		try {
			packet.password = passwd(password, handshake);
		} catch (NoSuchAlgorithmException e) {
			throw new RuntimeException(e.getMessage());
		}
		packet.database = schema;
		packet.write(this);
	}

	/** 读取当前会话的自动提交状态。 */
	public boolean isAutocommit() {
		return autocommit;
	}

	/** 读取会话的事务只读标志。 */
	public boolean isTxReadonly() {
		return txReadonly;
	}

	public int getSqlSelectLimit() {
		return sqlSelectLimit;
	}

	/** 读取本次连接使用者留给异步回调的关联对象。 */
	public Object getAttachment() {
		return attachment;
	}

	/** 更新本次连接使用者留给异步回调的关联对象。 */
	public void setAttachment(Object attachment) {
		this.attachment = attachment;
	}

	/** 判断条件为 {@code isClosed() || isQuit.get()}。 */
	public boolean isClosedOrQuit() {
		return isClosed() || isQuit.get();
	}

	/**
	 * <pre>
	 * 用于解决mysql协议中com_field_list类似的命令的支持 
	 * （https://dev.mysql.com/doc/internals/en/com-field-list.html）
	 * 如ogg工具中使用到此命令。
	 * </pre>
	 */
	private void sendComFieldListCmd(String query) {
		CommandPacket packet = new CommandPacket();
		packet.packetId = 0;
		packet.command = MySQLPacket.COM_FIELD_LIST;
		try {
			//只需要命令中最后的具体信息
			int index = query.indexOf(ServerParse.COM_FIELD_LIST_FLAG);
			query = query.substring(index + 17);
			packet.arg = query.getBytes(charset);
			//把query中最后一个改为协议中 0x00
			packet.arg[query.length() - 1] = (byte) 0x00;
		} catch (UnsupportedEncodingException e) {
			throw new RuntimeException(e);
		}
		lastTime = TimeUtil.currentTimeMillis();
		packet.write(this);
	}
	/** 后续调用可在 CommandPacket.write 中继续追踪。 */
	protected void sendQueryCmd(String query) {
		CommandPacket packet = new CommandPacket();
		packet.packetId = 0;
		packet.command = MySQLPacket.COM_QUERY;
		try {
			packet.arg = query.getBytes(charset);
		} catch (UnsupportedEncodingException e) {
			throw new RuntimeException(e);
		}
		lastTime = TimeUtil.currentTimeMillis();
		packet.write(this);
	}

	private static void getCharsetCommand(StringBuilder sb, int clientCharIndex) {
		sb.append("SET names ").append(CharsetUtil.getCharset(clientCharIndex))
				.append(";");
	}

	/**
	 * 按 {@code txIsolation} 分派处理，分支包括 Isolations.READ_UNCOMMITTED、Isolations.READ_COMMITTED、Isolations.REPEATED_READ、Isolations.SERIALIZABLE。
	 */
	private static void getTxIsolationCommand(StringBuilder sb, int txIsolation) {
		switch (txIsolation) {
		case Isolations.READ_UNCOMMITTED:
			sb.append("SET SESSION TRANSACTION ISOLATION LEVEL READ UNCOMMITTED;");
			return;
		case Isolations.READ_COMMITTED:
			sb.append("SET SESSION TRANSACTION ISOLATION LEVEL READ COMMITTED;");
			return;
		case Isolations.REPEATED_READ:
			sb.append("SET SESSION TRANSACTION ISOLATION LEVEL REPEATABLE READ;");
			return;
		case Isolations.SERIALIZABLE:
			sb.append("SET SESSION TRANSACTION ISOLATION LEVEL SERIALIZABLE;");
			return;
		default:
			throw new UnknownTxIsolationException("txIsolation:" + txIsolation);
		}
	}

	private void getAutocommitCommand(StringBuilder sb, boolean autoCommit) {
		if (autoCommit) {
			sb.append("SET autocommit=1;");
		} else {
			sb.append("SET autocommit=0;");
		}
	}
	private void getTxReadonly(StringBuilder sb, boolean txReadonly) {
		if (txReadonly) {
			sb.append("SET SESSION TRANSACTION READ ONLY;");
		} else {
			sb.append("SET SESSION TRANSACTION READ WRITE;");
		}
	}
	private void getSqlSelectLimit(StringBuilder sb, int sqlSelectLimit) {
		if (sqlSelectLimit == -1) {
			sb.append("SET SQL_SELECT_LIMIT=DEFAULT;");
		} else {
			sb.append("SET SQL_SELECT_LIMIT=").append(sqlSelectLimit).append(";");
		}
	}

	private static class StatusSync {
		private final String schema;
		private final Integer charsetIndex;
		private final Integer txtIsolation;
		private final Boolean autocommit;
		private final AtomicInteger synCmdCount;
		private final boolean xaStarted;
		private final Boolean txReadonly;
		private final Integer sqlSelectLimit;

		public StatusSync(boolean xaStarted, String schema,
				Integer charsetIndex, Integer txtIsolation, Boolean autocommit,
				int synCount, boolean txReadonly, Integer sqlSelectLimit) {
			super();
			this.xaStarted = xaStarted;
			this.schema = schema;
			this.charsetIndex = charsetIndex;
			this.txtIsolation = txtIsolation;
			this.autocommit = autocommit;
			this.synCmdCount = new AtomicInteger(synCount);
			this.txReadonly = txReadonly;
			this.sqlSelectLimit = sqlSelectLimit;
		}

		/** 后续调用可在 MySQLConnection.updateConnectionInfo 中继续追踪。 */
		public boolean synAndExecuted(MySQLConnection conn) {
			int remains = synCmdCount.decrementAndGet();
			if (remains == 0) {// syn command finished
				this.updateConnectionInfo(conn);
				conn.metaDataSyned = true;
				return false;
			} else if (remains < 0) {
				return true;
			}
			return false;
		}

		/** 状态同步完成后把目标库、字符集、隔离级别等可复用信息写回后端连接，供下一次判断是否还需发同步命令。 */
		private void updateConnectionInfo(MySQLConnection conn)

		{
			if (schema != null) {
				conn.schema = schema;
				conn.oldSchema = conn.schema;
			}
			if (charsetIndex != null) {
				conn.setCharset(CharsetUtil.getCharset(charsetIndex));
			}
			if (txtIsolation != null) {
				conn.txIsolation = txtIsolation;
			}
			if (autocommit != null) {
				conn.autocommit = autocommit;
			}
			if (txReadonly != null) {
				conn.txReadonly = txReadonly;
			}
			if (sqlSelectLimit != null) {
				conn.sqlSelectLimit = sqlSelectLimit;
			}
		}

	}

	/**
	 * {@code sync == null} 成立时直接返回 {@code true}，其余输入继续走后面的分支。
	 * @return if synchronization finished and execute-sql has already been sent
	 *         before
	 */
	public boolean syncAndExcute() {
		StatusSync sync = this.statusSync;
		if (sync == null) {
			return true;
		} else {
			boolean executed = sync.synAndExecuted(this);
			if (executed) {
				statusSync = null;
			}
			return executed;
		}

	}

	/** 后续调用可在 MySQLConnection.synAndDoExecute 中继续追踪。 */
	public void execute(RouteResultsetNode rrn, ServerConnection sc,
			boolean autocommit) throws UnsupportedEncodingException {
		if (!modifiedSQLExecuted && rrn.isModifySQL()) {
			modifiedSQLExecuted = true;
		}
		String xaTXID = null;
		if(sc.getSession2().getXaTXID()!=null){
			xaTXID = sc.getSession2().getXaTXID()+",'"+getSchema()+"'";
		}
		synAndDoExecute(xaTXID, rrn, sc.getCharsetIndex(), sc.getTxIsolation(),
				autocommit, sc.isTxReadonly(), sc.getSqlSelectLimit());
	}

	/** 比较目标库及前端会话状态，必要时拼接同步命令。跟查真实查询结果时，要越过这些命令产生的中间 OK 包。 */
	private void synAndDoExecute(String xaTxID, RouteResultsetNode rrn,
			int clientCharSetIndex, int clientTxIsoLation,
			boolean clientAutoCommit, boolean clientTxReadonly, int clientSqlSelectLimit) {
		String xaCmd = null;

		boolean conAutoComit = this.autocommit;
		boolean conTxReadonly = this.txReadonly;
		int conSqlSelectLimit = this.sqlSelectLimit;
		String conSchema = this.schema;
		boolean strictTxIsolation = MycatServer.getInstance().getConfig().getSystem().isStrictTxIsolation();
		boolean expectAutocommit = false;
		// 如果在非自动提交情况下,如果需要严格保证事务级别,则需做下列判断
		if (strictTxIsolation) {
			expectAutocommit = isFromSlaveDB() || clientAutoCommit;
		} else {
			// never executed modify sql,so auto commit
			expectAutocommit = (!modifiedSQLExecuted || isFromSlaveDB() || clientAutoCommit);
		}
		if (expectAutocommit == false && xaTxID != null && xaStatus == TxState.TX_INITIALIZE_STATE) {
			//clientTxIsoLation = Isolations.SERIALIZABLE;
			xaCmd = "XA START " + xaTxID + ';';
			this.xaStatus = TxState.TX_STARTED_STATE;
		}
		int schemaSyn = conSchema.equals(oldSchema) ? 0 : 1;
		int charsetSyn = 0;
		if (this.charsetIndex != clientCharSetIndex) {
			//need to syn the charset of connection.
			//set current connection charset to client charset.
			//otherwise while sending commend to server the charset will not coincidence.
			setCharset(CharsetUtil.getCharset(clientCharSetIndex));
			charsetSyn = 1;
		}
		int txIsoLationSyn = (txIsolation == clientTxIsoLation) ? 0 : 1;
		int autoCommitSyn = (conAutoComit == expectAutocommit) ? 0 : 1;
		int txReadonlySyn = (conTxReadonly == clientTxReadonly) ? 0 : 1;
		int sqlSelectLimitSyn = (conSqlSelectLimit == clientSqlSelectLimit) ? 0 : 1;
		int synCount = schemaSyn + charsetSyn + txIsoLationSyn + autoCommitSyn + (xaCmd!=null?1:0) + txReadonlySyn
			+ sqlSelectLimitSyn;
//		if (synCount == 0 && this.xaStatus != TxState.TX_STARTED_STATE) {
		if (synCount == 0 ) {
			// not need syn connection
//			if (LOGGER.isDebugEnabled()) {
//				LOGGER.debug("not need syn connection :\n" + this+"\n to send query cmd:\n"+rrn.getStatement()
//						+"\n in pool\n"
//				+this.getPool().getConfig());
//			}
			if (rrn.getSqlType() == ServerParse.COMMAND) {
				this.sendComFieldListCmd(rrn.getStatement() + ";");
				return;
			}
			sendQueryCmd(rrn.getStatement());
			return;
		}
		CommandPacket schemaCmd = null;
		StringBuilder sb = new StringBuilder();
		if (schemaSyn == 1) {
			schemaCmd = getChangeSchemaCommand(conSchema);
			// getChangeSchemaCommand(sb, conSchema);
		}

		if (charsetSyn == 1) {
			getCharsetCommand(sb, clientCharSetIndex);
		}
		if (txIsoLationSyn == 1) {
			getTxIsolationCommand(sb, clientTxIsoLation);
		}
		if (autoCommitSyn == 1) {
			getAutocommitCommand(sb, expectAutocommit);
		}
		if (txReadonlySyn == 1) {
			getTxReadonly(sb, false);
		}
		if (sqlSelectLimitSyn == 1) {
			getSqlSelectLimit(sb, clientSqlSelectLimit);
		}
		if (xaCmd != null) {
			sb.append(xaCmd);
		}
		metaDataSyned = false;
		statusSync = new StatusSync(xaCmd != null,
									conSchema,
									clientCharSetIndex,
									clientTxIsoLation,
									expectAutocommit,
									synCount,
									clientTxReadonly, clientSqlSelectLimit);
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug("con need syn ,total syn cmd " + synCount
					+ " commands " + sb.toString() + "schema change:"
					+ (schemaCmd != null) + " con:" + this);
		}
		// syn schema
		if (schemaCmd != null) {
			schemaCmd.write(this);
		}

		if(rrn.getSqlType() == ServerParse.COMMAND ) {
			if(sb.length() > 0 ) {
				statusSync.synCmdCount.incrementAndGet();
				this.sendQueryCmd(sb.toString());
			}
			this.sendComFieldListCmd(rrn.getStatement()+";");
			return ;
		}
		// and our query sql to multi command at last
		sb.append(rrn.getStatement()+";");
		// syn and execute others
		this.sendQueryCmd(sb.toString());
		// waiting syn result...

	}

	private static CommandPacket getChangeSchemaCommand(String schema) {
		CommandPacket cmd = new CommandPacket();
		cmd.packetId = 0;
		cmd.command = MySQLPacket.COM_INIT_DB;
		cmd.arg = schema.getBytes();
		return cmd;
	}

	/**
	 * by wuzh ,execute a query and ignore transaction settings for performance
	 * 
	 * @param query
	 * @throws UnsupportedEncodingException
	 */
	public void query(String query) throws UnsupportedEncodingException {
		RouteResultsetNode rrn = new RouteResultsetNode("default",
				ServerParse.SELECT, query);

		synAndDoExecute(null, rrn, this.charsetIndex, this.txIsolation, true, this.txReadonly, this.sqlSelectLimit);

	}
	/**
	 * by zwy ,execute a query with charsetIndex
	 * 
	 * @param query
	 * @throws UnsupportedEncodingException
	 */
	@Override
	public void query(String query, int charsetIndex) {
		RouteResultsetNode rrn = new RouteResultsetNode("default",
				ServerParse.SELECT, query);

		synAndDoExecute(null, rrn, charsetIndex, this.txIsolation, true, this.txReadonly, this.sqlSelectLimit);
		
	}
	public long getLastTime() {
		return lastTime;
	}

	public void setLastTime(long lastTime) {
		this.lastTime = lastTime;
	}

	/** 先在连接缓冲中组织各响应片段，再提交给网络写出路径。 */
	public void quit() {
		if (isQuit.compareAndSet(false, true) && !isClosed()) {
			if (isAuthenticated) {
				write(writeToBuffer(QuitPacket.QUIT, allocate()));
				write(allocate());
			} else {
				close("normal");
			}
		}
	}

	/** 关闭后端连接时还需通知绑定的处理器，以便正在等待结果的前端会话结束或记下失败。 */
	@Override
	public void close(String reason) {
		if (!isClosed.get()) {
			isQuit.set(true);
			ResponseHandler tmpRespHandlers= respHandler;
			setResponseHandler(null);
			super.close(reason);
			pool.connectionClosed(this);
			if (tmpRespHandlers != null) {
				tmpRespHandlers.connectionClose(this, reason);
			}
			if( this.handler instanceof MySQLConnectionAuthenticator) {
				((MySQLConnectionAuthenticator) this.handler).connectionError(this, new Throwable(reason));
				
			}
		} else {
			//主要起一个清理资源的作用
			super.close(reason);
		}
	}

    /** 后续调用可在 MySQLConnection.close 中继续追踪。 */
    @Override
    public void closeWithoutRsp(String reason) {
        // TODO Auto-generated method stub
        this.respHandler = null;
        this.close(reason);
    }

	public void commit() {

		_COMMIT.write(this);

	}

	public boolean batchCmdFinished() {
		batchCmdCount--;
		return (batchCmdCount == 0);
	}

	public void execCmd(String cmd) {
		this.sendQueryCmd(cmd);
	}

	/** 后续调用可在 MySQLConnection.sendQueryCmd 中继续追踪。 */
	public void execBatchCmd(String[] batchCmds) {
		// "XA END "+xaID+";"+"XA PREPARE "+xaID
		this.batchCmdCount = batchCmds.length;
		StringBuilder sb = new StringBuilder();
		for (String sql : batchCmds) {
			sb.append(sql).append(';');
		}
		this.sendQueryCmd(sb.toString());
	}

	public void rollback() {
		_ROLLBACK.write(this);
	}

	/** 在后端连接上登记接收者，后续的字段、数据或错误由登记的处理器接收。 */
	public void release() {
		if (metaDataSyned == false) {// indicate connection not normalfinished
										// ,and
										// we can't know it's syn status ,so
										// close
										// it
			LOGGER.warn("can't sure connection syn result,so close it " + this);
			this.respHandler = null;
			this.close("syn status unkown ");
			return;
		}
		metaDataSyned = true;
		attachment = null;
		statusSync = null;
		modifiedSQLExecuted = false;		
		xaStatus = TxState.TX_INITIALIZE_STATE;
		setResponseHandler(null);
		pool.releaseChannel(this);
	}

	public boolean setResponseHandler(ResponseHandler queryHandler) {
		if (handler instanceof MySQLConnectionHandler) {
			((MySQLConnectionHandler) handler).setResponseHandler(queryHandler);
			respHandler = queryHandler;
			return true;
		} else if (queryHandler != null) {
			LOGGER.warn("set not MySQLConnectionHandler "
					+ queryHandler.getClass().getCanonicalName());
		}
		return false;
	}

	/**
	 * 写队列为空，可以继续写数据
	 */
	public void writeQueueAvailable() {
		if (respHandler != null) {
			respHandler.writeQueueAvailable();
		}
	}

	/**
	 * 记录sql执行信息
	 */
	public void recordSql(String host, String schema, String stmt) {
		// final long now = TimeUtil.currentTimeMillis();
		// if (now > this.lastTime) {
		// // long time = now - this.lastTime;
		// // SQLRecorder sqlRecorder = this.pool.getSqlRecorder();
		// // if (sqlRecorder.check(time)) {
		// // SQLRecord recorder = new SQLRecord();
		// // recorder.host = host;
		// // recorder.schema = schema;
		// // recorder.statement = stmt;
		// // recorder.startTime = lastTime;
		// // recorder.executeTime = time;
		// // recorder.dataNode = pool.getName();
		// // recorder.dataNodeIndex = pool.getIndex();
		// // sqlRecorder.add(recorder);
		// // }
		// }
		// this.lastTime = now;
	}

	/**
	 * {@code pass == null || pass.length() == 0} 成立时直接返回 {@code null}，其余输入继续走后面的分支。
	 */
	private static byte[] passwd(String pass, HandshakePacket hs)
			throws NoSuchAlgorithmException {
		if (pass == null || pass.length() == 0) {
			return null;
		}
		byte[] passwd = pass.getBytes();
		int sl1 = hs.seed.length;
		int sl2 = hs.restOfScrambleBuff.length;
		byte[] seed = new byte[sl1 + sl2];
		System.arraycopy(hs.seed, 0, seed, 0, sl1);
		System.arraycopy(hs.restOfScrambleBuff, 0, seed, sl1, sl2);
		return SecurityUtil.scramble411(passwd, seed);
	}

	/** 读取连接是否取自读源。 */
	@Override
	public boolean isFromSlaveDB() {
		return fromSlaveDB;
	}

	/** 读取连接是否已经被业务借用。 */
	@Override
	public boolean isBorrowed() {
		return borrowed;
	}

	/** 更新连接是否已经被业务借用。 */
	@Override
	public void setBorrowed(boolean borrowed) {
		this.lastTime = TimeUtil.currentTimeMillis();
		this.borrowed = borrowed;
	}

	@Override
	public String toString() {
		return "MySQLConnection@"+ hashCode() +" [id=" + id + ", lastTime=" + lastTime
				+ ", user=" + user
				+ ", schema=" + schema + ", old shema=" + oldSchema
				+ ", borrowed=" + borrowed + ", fromSlaveDB=" + fromSlaveDB
				+ ", threadId=" + threadId + ", charset=" + charset
				+ ", txIsolation=" + txIsolation + ", autocommit=" + autocommit + ", txReadonly=" + txReadonly
				+ ", attachment=" + attachment + ", respHandler=" + respHandler
				+ ", host=" + host + ", port=" + port + ", statusSync="
				+ statusSync + ", writeQueue=" + this.getWriteQueue().size()
				+ ", modifiedSQLExecuted=" + modifiedSQLExecuted + "]";
	}

	@Override
	public boolean isModifiedSQLExecuted() {
		return modifiedSQLExecuted;
	}

	/** 读取同后端连接同步的事务隔离级别。 */
	@Override
	public int getTxIsolation() {
		return txIsolation;
	}

    @Override
    public void disableRead() {
        this.getSocketWR().disableRead();
    }

    @Override
    public void enableRead() {
        this.getSocketWR().enableRead();
    }
	
	// 是否需要同步schmea
    public boolean isNeedSyncSchema() {
        return schema.equals(oldSchema) ? false : true;
    }

}
