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
package io.mycat.net;

import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.InetSocketAddress;
import java.nio.channels.AsynchronousSocketChannel;
import java.nio.channels.NetworkChannel;
import java.nio.channels.SocketChannel;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import io.mycat.MycatServer;
import io.mycat.backend.BackendConnection;
import io.mycat.backend.mysql.CharsetUtil;
import io.mycat.backend.mysql.MySQLMessage;
import io.mycat.config.Capabilities;
import io.mycat.config.ErrorCode;
import io.mycat.config.Versions;
import io.mycat.net.handler.FrontendAuthenticator;
import io.mycat.net.handler.FrontendPrepareHandler;
import io.mycat.net.handler.FrontendPrivileges;
import io.mycat.net.handler.FrontendQueryHandler;
import io.mycat.net.handler.LoadDataInfileHandler;
import io.mycat.net.mysql.CommandPacket;
import io.mycat.net.mysql.EOFPacket;
import io.mycat.net.mysql.ErrorPacket;
import io.mycat.net.mysql.HandshakePacket;
import io.mycat.net.mysql.HandshakeV10Packet;
import io.mycat.net.mysql.MySQLPacket;
import io.mycat.net.mysql.OkPacket;
import io.mycat.route.RouteResultsetNode;
import io.mycat.server.parser.ServerParse;
import io.mycat.util.CompressUtil;
import io.mycat.util.RandomUtil;

/**
 * 接受 MySQL 客户端的前端连接。保存登录用户、逻辑库和字符集，按协议解出 SQL 并交给安装在连接上的查询处理器。
 * @author mycat
 */
public abstract class FrontendConnection extends AbstractConnection {
	
	private static final Logger LOGGER = LoggerFactory.getLogger(FrontendConnection.class);

	protected long idleTimeout;
	protected byte[] seed;
	protected String user;
	protected String schema;
	protected String executeSql;

	protected volatile long executeSqlId = 0;
	protected AtomicLong  responseSqlId = new AtomicLong(0); //新增executeSqlId ,repsonseSqlId 用于避免对一个sql 写回了多个错误的结果.
	
	protected FrontendPrivileges privileges;
	protected FrontendQueryHandler queryHandler;
	protected FrontendPrepareHandler prepareHandler;
	protected LoadDataInfileHandler loadDataInfileHandler;
	protected boolean isAccepted;
	protected boolean isAuthenticated;
    protected QueueFlowController flowController;
	private boolean allowMultiStatements = false;

	/**
	 * 在本次处理中把 host 置为 {@code remoteAddr.getHostString()}，再将 port 更新为 {@code localAddr.getPort()}。
	 */
	public FrontendConnection(NetworkChannel channel) throws IOException {
		super(channel);
		InetSocketAddress localAddr = (InetSocketAddress) channel.getLocalAddress();
		InetSocketAddress remoteAddr = null;
		if (channel instanceof SocketChannel) {
			remoteAddr = (InetSocketAddress) ((SocketChannel) channel).getRemoteAddress();	
			
		} else if (channel instanceof AsynchronousSocketChannel) {
			remoteAddr = (InetSocketAddress) ((AsynchronousSocketChannel) channel).getRemoteAddress();
		}
		
		this.host = remoteAddr.getHostString();
		this.port = localAddr.getPort();
		this.localPort = remoteAddr.getPort();
		this.handler = new FrontendAuthenticator(this);

        if (enableFlowController) {
            this.flowController = new QueueFlowController(this);
        }
	}

	/** 在 JDBCConnection.executeSQL 中读取 id，可从该调用定位这一状态的使用时机。 */
	public long getId() {
		return id;
	}

	public void setId(long id) {
		this.id = id;
		if(LOGGER.isDebugEnabled()) {
			LOGGER.debug(this + " localPort:" + this.localPort + " port"+this.port);		
		}
	}

	/** 在 MultiNodeQueryHandler.rowEofResponse 中读取 host，可从该调用定位这一状态的使用时机。 */
	public String getHost() {
		return host;
	}

	public void setHost(String host) {
		this.host = host;
	}

	/** 在 Heartbeat.responseMessage 中读取 port，可从该调用定位这一状态的使用时机。 */
	public int getPort() {
		return port;
	}

	public void setPort(int port) {
		this.port = port;
	}

	/** 在 SingleNodeHandler.backConnectionErr 中读取 localPort，可从该调用定位这一状态的使用时机。 */
	public int getLocalPort() {
		return localPort;
	}

	public void setLocalPort(int localPort) {
		this.localPort = localPort;
	}

	public void setAccepted(boolean isAccepted) {
		this.isAccepted = isAccepted;
	}

	public void setProcessor(NIOProcessor processor) {
		super.setProcessor(processor);
		processor.addFrontend(this);
	}

	/**
	 * 在 FrontendCommandHandler.handle 中读取 loadDataInfileHandler，可从该调用定位这一状态的使用时机。
	 */
	public LoadDataInfileHandler getLoadDataInfileHandler() {
		return loadDataInfileHandler;
	}

	/**
	 * ServerConnectionFactory.getConnection 会在此写入 loadDataInfileHandler，随后按当前对象的生命周期保存。
	 */
	public void setLoadDataInfileHandler(LoadDataInfileHandler loadDataInfileHandler) {
		this.loadDataInfileHandler = loadDataInfileHandler;
	}

	/**
	 * ServerConnectionFactory.getConnection 会在此写入 queryHandler，随后按当前对象的生命周期保存。
	 */
	public void setQueryHandler(FrontendQueryHandler queryHandler) {
		this.queryHandler = queryHandler;
	}

	/**
	 * ServerConnectionFactory.getConnection 会在此写入 prepareHandler，随后按当前对象的生命周期保存。
	 */
	public void setPrepareHandler(FrontendPrepareHandler prepareHandler) {
		this.prepareHandler = prepareHandler;
	}

	/** FrontendAuthenticator.success 会在此写入 isAuthenticated，随后按当前对象的生命周期保存。 */
	public void setAuthenticated(boolean isAuthenticated) {
		this.isAuthenticated = isAuthenticated;
	}

	/** 在 FrontendAuthenticator.checkPassword 中读取 privileges，可从该调用定位这一状态的使用时机。 */
	public FrontendPrivileges getPrivileges() {
		return privileges;
	}

	/** ServerConnectionFactory.getConnection 会在此写入 privileges，随后按当前对象的生命周期保存。 */
	public void setPrivileges(FrontendPrivileges privileges) {
		this.privileges = privileges;
	}

	/** 在 MultiNodeQueryHandler.rowEofResponse 中读取 user，可从该调用定位这一状态的使用时机。 */
	public String getUser() {
		return user;
	}

	/** FrontendAuthenticator.success 会在此写入 user，随后按当前对象的生命周期保存。 */
	public void setUser(String user) {
		this.user = user;
	}

	/** 在 NonBlockingSession.execute 中读取 schema，可从该调用定位这一状态的使用时机。 */
	public String getSchema() {
		return schema;
	}

	/** FrontendAuthenticator.success 会在此写入 schema，随后按当前对象的生命周期保存。 */
	public void setSchema(String schema) {
		this.schema = schema;
	}

	/** 在 ShowConnectionSQL.execute 中读取 executeSql，可从该调用定位这一状态的使用时机。 */
	public String getExecuteSql() {
		return executeSql;
	}

	/** ServerQueryHandler.query 会在此写入 executeSql，随后按当前对象的生命周期保存。 */
	public void setExecuteSql(String executeSql) {
		this.executeSql = executeSql;
	}

	/** 在 FrontendAuthenticator.handle 中读取 seed，可从该调用定位这一状态的使用时机。 */
	public byte[] getSeed() {
		return seed;
	}

	/**
	 * {@code charset != null} 成立时直接返回 {@code setCharset(charset)}，其余输入继续走后面的分支。
	 */
	public boolean setCharsetIndex(int ci) {
		String charset = CharsetUtil.getCharset(ci);
		if (charset != null) {
			return setCharset(charset);
		} else {
			return false;
		}
	}

	/**
	 * 在 DruidMycatRouteStrategy.routeNormalSqlWithAST 中读取 allowMultiStatements，可从该调用定位这一状态的使用时机。
	 */
	public boolean isAllowMultiStatements() {
		return allowMultiStatements;
	}

	public void setAllowMultiStatements(boolean allowMultiStatements) {
		this.allowMultiStatements = allowMultiStatements;
	}

	/** 错误直接写回当前前端连接，调用处可继续检查传入的 MySQL 错误码及对应触发条件。 */
	public void writeErrMessage(int errno, String msg) {
		if(this.canResponse()){
				LOGGER.error("{}{} write errorMsg:{} error",this, msg+ getStack());
			writeErrMessage((byte) 1, errno, msg);
		} else {
				LOGGER.error("{} write errorMsg:{} error",this,msg);
		}
	}

	//前端sql已经返回结果集 则调用这个函数 避免向前端返回多次结果。
	//modify by zwy
	public void setResponseId() {
		//this.responseSqlId = this.executeSqlId;
		this.canResponse();
	}
	public String getStack() {
		StackTraceElement stack[] = Thread.currentThread().getStackTrace();  
		StringBuilder sb = new StringBuilder();
        for(int i=0;i<stack.length;i++){
        	sb.append(stack[i].getClassName()+" ."+stack[i].getMethodName()+stack[i].getLineNumber()+"\n");
        }
        return sb.toString();
	}
	//modify by zwy 2018.07
	/**
	 * 用比较并更新决定哪个并发调用取得本轮状态转换，观察返回值可定位竞争分支。
	 * 对应调用见 MultiNodeQueryHandler.rowEofResponse。
	 */
	public boolean canResponse() {
		
//			return true;
		long resId = this.responseSqlId.get();
		if(this.executeSqlId > resId) {
			boolean t = this.responseSqlId.compareAndSet(resId, this.executeSqlId); 
			if(false) {
				StackTraceElement stack[] = Thread.currentThread().getStackTrace();  
				StringBuilder sb = new StringBuilder();
                for(int i=0;i<stack.length;i++){
                	sb.append(stack[i].getClassName()+" ."+stack[i].getMethodName()+stack[i].getLineNumber()+"\n");
                }				
				LOGGER.debug("can Response " + this.toString() + "  "+ getStack());
			}
			return t;
		}else {
			return false;
		}
	}
	/** 后续调用可在 ErrorPacket.write 中继续追踪。 */
	public void writeErrMessage(byte id, int errno, String msg) {
		ErrorPacket err = new ErrorPacket();
		err.packetId = id;
		err.errno = errno;
		err.message = encodeString(msg, charset);
		err.write(this);
	}
	
	/**
	 * 错误直接写回当前前端连接，调用处可继续检查传入的 MySQL 错误码及对应触发条件。
	 * 对应调用见 FrontendCommandHandler.handle。
	 */
	public void initDB(byte[] data) {
		
		MySQLMessage mm = new MySQLMessage(data);
		mm.position(5);
		String db = mm.readString();

		// 检查schema的有效性
		if (db == null || !privileges.schemaExists(db)) {
			writeErrMessage(ErrorCode.ER_BAD_DB_ERROR, "Unknown database '" + db + "'");
			return;
		}
		
		if (!privileges.userExists(user, host)) {
			writeErrMessage(ErrorCode.ER_ACCESS_DENIED_ERROR, "Access denied for user '" + user + "'");
			return;
		}
		
		Set<String> schemas = privileges.getUserSchemas(user);
		if (schemas == null || schemas.size() == 0 || schemas.contains(db)) {
			this.schema = db;
			write(writeToBuffer(OkPacket.OK, allocate()));
		} else {
			String s = "Access denied for user '" + user + "' to database '" + db + "'";
			writeErrMessage(ErrorCode.ER_DBACCESS_DENIED_ERROR, s);
		}
	}


	public void loadDataInfileStart(String sql) {
		if (loadDataInfileHandler != null) {
			try {
				loadDataInfileHandler.start(sql);
			} catch (Exception e) {
				LOGGER.error("load data error", e);
				writeErrMessage(ErrorCode.ERR_HANDLE_DATA, e.getMessage());
			}

		} else {
			writeErrMessage(ErrorCode.ER_UNKNOWN_COM_ERROR, "load data infile sql is not  unsupported!");
		}
	}

	public void loadDataInfileData(byte[] data) {
		if (loadDataInfileHandler != null) {
			try {
				loadDataInfileHandler.handle(data);
			} catch (Exception e) {
				LOGGER.error("load data error", e);
				writeErrMessage(ErrorCode.ERR_HANDLE_DATA, e.getMessage());
			}
		} else {
			writeErrMessage(ErrorCode.ER_UNKNOWN_COM_ERROR, "load data infile  data is not  unsupported!");
		}

	}

	public void loadDataInfileEnd(byte packID) {
		if (loadDataInfileHandler != null) {
			try {
				loadDataInfileHandler.end(packID);
			} catch (Exception e) {
				LOGGER.error("load data error", e);
				writeErrMessage(ErrorCode.ERR_HANDLE_DATA, e.getMessage());
			}
		} else {
			writeErrMessage(ErrorCode.ER_UNKNOWN_COM_ERROR, "load data infile end is not  unsupported!");
		}
	}
	
	
	/** 文本查询以当前连接字符集解码，字符串形式继续进入查询处理器。不同重载承担收包、线程切换和 SQL 检查。 */
	public void query(String sql) {
		
		if (sql == null || sql.length() == 0) {
			writeErrMessage(ErrorCode.ER_NOT_ALLOWED_COMMAND, "Empty SQL");
			return;
		}
		
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug(new StringBuilder().append(this).append(" ").append(sql).toString());
		}
		
		// remove last ';'
		if (sql.endsWith(";")) {
			sql = sql.substring(0, sql.length() - 1);
		}
		// remove like '/* ApplicationName=DBeaver 6.0.1 - Main */' tool app hints
		if(sql.indexOf("/* ApplicationName") >=0) {
			sql = sql.replaceFirst("\\/\\*.*\\*\\/\\s*", "");
		}
		
		// 记录SQL
		this.setExecuteSql(sql);
		
		// 防火墙策略( SQL 黑名单/ 注入攻击)
		if ( !privileges.checkFirewallSQLPolicy( user, sql ) ) {
			writeErrMessage(ErrorCode.ERR_WRONG_USED, 
					"The statement is unsafe SQL, reject for user '" + user + "'");
			return;
		}		
		
		// DML 权限检查
		try {
			boolean isPassed = privileges.checkDmlPrivilege(user, schema, sql);
			if ( !isPassed ) {
				writeErrMessage(ErrorCode.ERR_WRONG_USED, 
						"The statement DML privilege check is not passed, reject for user '" + user + "'");
				return;
			}
		 } catch( com.alibaba.druid.sql.parser.ParserException e1) {
	        	writeErrMessage(ErrorCode.ERR_WRONG_USED,  e1.getMessage());
	        	LOGGER.error("parse exception", e1 );
				return;
	     }
		
		// 执行查询
		if (queryHandler != null) {			
			queryHandler.setReadOnly(privileges.isReadOnly(user));
			queryHandler.query(sql);
			
		} else {
			writeErrMessage(ErrorCode.ER_UNKNOWN_COM_ERROR, "Query unsupported!");
		}		
	}
	
	/** 文本查询以当前连接字符集解码，字符串形式继续进入查询处理器。不同重载承担收包、线程切换和 SQL 检查。 */
	public void query(byte[] data) {
		
		// 取得语句
		final String sql;		
		try {
			MySQLMessage mm = new MySQLMessage(data);
			mm.position(5);
			sql = mm.readString(charset);
		} catch (UnsupportedEncodingException e) {
			writeErrMessage(ErrorCode.ER_UNKNOWN_CHARACTER_SET, "Unknown charset '" + charset + "'");
			return;
		}		
		
		MycatServer.getInstance().getBusinessExecutor().execute(new Runnable() {
            @Override
            public void run() {
                try {
                    FrontendConnection.this.query( sql );
                  } catch (Throwable t) {
                    FrontendConnection.this.writeErrMessage(ErrorCode.ERR_HANDLE_DATA, t.getMessage());
                    FrontendConnection.LOGGER.error("uncaught exception executing sql:"+FrontendConnection.this + ",[ " + sql+ "]", t);
                  }  
                
            }
        });
	}

	public void stmtPrepare(byte[] data) {
		if (prepareHandler != null) {
			// 取得语句
			MySQLMessage mm = new MySQLMessage(data);
			mm.position(5);
			String sql = null;
			try {
				sql = mm.readString(charset);
			} catch (UnsupportedEncodingException e) {
				writeErrMessage(ErrorCode.ER_UNKNOWN_CHARACTER_SET,
						"Unknown charset '" + charset + "'");
				return;
			}
			if (sql == null || sql.length() == 0) {
				writeErrMessage(ErrorCode.ER_NOT_ALLOWED_COMMAND, "Empty SQL");
				return;
			}
			
			// 记录SQL
			this.setExecuteSql(sql);
			
			// 执行预处理
			prepareHandler.prepare(sql);
		} else {
			writeErrMessage(ErrorCode.ER_UNKNOWN_COM_ERROR, "Prepare unsupported!");
		}
	}
	
	public void stmtSendLongData(byte[] data) {
		if(prepareHandler != null) {
			prepareHandler.sendLongData(data);
		} else {
			writeErrMessage(ErrorCode.ER_UNKNOWN_COM_ERROR, "Prepare unsupported!");
		}
	}
	
	public void stmtReset(byte[] data) {
		if(prepareHandler != null) {
			prepareHandler.reset(data);
		} else {
			writeErrMessage(ErrorCode.ER_UNKNOWN_COM_ERROR, "Prepare unsupported!");
		}
	}

	public void stmtExecute(byte[] data) {
		if (prepareHandler != null) {
			prepareHandler.execute(data);
		} else {
			writeErrMessage(ErrorCode.ER_UNKNOWN_COM_ERROR, "Prepare unsupported!");
		}
	}

	public void stmtClose(byte[] data) {
		if (prepareHandler != null) {
			prepareHandler.close( data );
		} else {
			writeErrMessage(ErrorCode.ER_UNKNOWN_COM_ERROR, "Prepare unsupported!");
		}
	}
	/** 
	 * 用来模拟mysql协议命令中的com_field_list，方便通过发sql测试 
	 * https://dev.mysql.com/doc/internals/en/com-field-list.html
	 */
	public void fieldList(byte[] data) {
		// 取得语句
		String sql = null;		
		try {
			MySQLMessage mm = new MySQLMessage(data);
			mm.position(5);
			sql = mm.readString(charset);
			sql = ServerParse.COM_FIELD_LIST_FLAG + sql;
		} catch (UnsupportedEncodingException e) {
			writeErrMessage(ErrorCode.ER_UNKNOWN_CHARACTER_SET, "Unknown charset '" + charset + "'");
			return;
		}		
		this.query( sql );
	}

	/** 先在连接缓冲中组织各响应片段，再提交给网络写出路径。 */
	public void ping() {
		write(writeToBuffer(OkPacket.OK, allocate()));
	}

	public void heartbeat(byte[] data) {
		write(writeToBuffer(OkPacket.OK, allocate()));
	}

	public void kill(byte[] data) {
		close("kill command");
	}

	public void unknown(byte[] data) {
		writeErrMessage(ErrorCode.ER_UNKNOWN_COM_ERROR, "Unknown command");
	}

	/** 复制时以 rand1 为来源、seed 为目标，区段由传入的偏移与长度确定。 */
	@Override
	public void register() throws IOException {
		if (!isClosed.get()) {

			// 生成认证数据
			byte[] rand1 = RandomUtil.randomBytes(8);
			byte[] rand2 = RandomUtil.randomBytes(12);

			// 保存认证数据
			byte[] seed = new byte[rand1.length + rand2.length];
			System.arraycopy(rand1, 0, seed, 0, rand1.length);
			System.arraycopy(rand2, 0, seed, rand1.length, rand2.length);
			this.seed = seed;

			// 发送握手数据包
			boolean useHandshakeV10 = MycatServer.getInstance().getConfig().getSystem().getUseHandshakeV10() == 1;
			if(useHandshakeV10) {
				HandshakeV10Packet hs = new HandshakeV10Packet();
				hs.packetId = 0;
				hs.protocolVersion = Versions.PROTOCOL_VERSION;
				hs.serverVersion = Versions.SERVER_VERSION;
				hs.threadId = id;
				hs.seed = rand1;
				hs.serverCapabilities = getServerCapabilities();
				hs.serverCharsetIndex = (byte) (charsetIndex & 0xff);
				hs.serverStatus = 2;
				hs.restOfScrambleBuff = rand2;
				hs.write(this);
			} else {
				HandshakePacket hs = new HandshakePacket();
				hs.packetId = 0;
				hs.protocolVersion = Versions.PROTOCOL_VERSION;
				hs.serverVersion = Versions.SERVER_VERSION;
				hs.threadId = id;
				hs.seed = rand1;
				hs.serverCapabilities = getServerCapabilities();
				hs.serverCharsetIndex = (byte) (charsetIndex & 0xff);
				hs.serverStatus = 2;
				hs.restOfScrambleBuff = rand2;
				hs.write(this);
			}

			// asynread response
			this.asynRead();
		}
	}

	/** 后续调用可在 CompressUtil.decompressMysqlPacket 中继续追踪。 */
	@Override
	public void handle(final byte[] data) {
		this.executeSqlId ++;
		if (isSupportCompress()) {			
			List<byte[]> packs = CompressUtil.decompressMysqlPacket(data, decompressUnfinishedDataQueue);
			for (byte[] pack : packs) {
				if (pack.length != 0) {
					rawHandle(pack);
				}
			}
			
		} else {
			rawHandle(data);
		}
	}

	/** 完整的前端协议包已经取得，从连接上已安装的处理器进入认证、普通命令或导入处理分支。 */
	public void rawHandle(final byte[] data) {

		//load data infile  客户端会发空包 长度为4
		if (data.length == 4 && data[0] == 0 && data[1] == 0 && data[2] == 0) {
			// load in data空包
			loadDataInfileEnd(data[3]);
			return;
		}
		//修改quit的判断,当load data infile 分隔符为\001 时可能会出现误判断的bug.
		if (data.length>4 && data[0] == 1 && data[1] == 0 && data[2]== 0 && data[3] == 0 &&data[4] == MySQLPacket.COM_QUIT) {
			this.getProcessor().getCommands().doQuit();
			this.close("quit cmd");
			return;
		}
		handler.handle(data);
	}

	/** 将前端代理支持的协议特性叠加成能力位图，在登录握手中让客户端知道可以协商的选项。 */
	protected int getServerCapabilities() {
		int flag = 0;
		flag |= Capabilities.CLIENT_LONG_PASSWORD;
		flag |= Capabilities.CLIENT_FOUND_ROWS;
		flag |= Capabilities.CLIENT_LONG_FLAG;
		flag |= Capabilities.CLIENT_CONNECT_WITH_DB;
		// flag |= Capabilities.CLIENT_NO_SCHEMA;
		boolean usingCompress= MycatServer.getInstance().getConfig().getSystem().getUseCompression()==1 ;
		if (usingCompress) {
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
		// flag |= ServerDefs.CLIENT_RESERVED;
		flag |= Capabilities.CLIENT_SECURE_CONNECTION;
        // flag |= Capabilities.CLIENT_MULTI_STATEMENTS;
        flag |= Capabilities.CLIENT_MULTI_RESULTS;
        boolean useHandshakeV10 = MycatServer.getInstance().getConfig().getSystem().getUseHandshakeV10() == 1;
        if(useHandshakeV10) {
        	flag |= Capabilities.CLIENT_PLUGIN_AUTH;
        }
		return flag;
	}

	protected boolean isConnectionReset(Throwable t) {
		if (t instanceof IOException) {
			String msg = t.getMessage();
			return (msg != null && msg.contains("Connection reset by peer"));
		}
		return false;
	}

	/** 把本次操作得到的数据封装为新的 StringBuilder 返回给调用方。 */
	@Override
	public String toString() {
		return new StringBuilder().append("[thread=")
				.append(Thread.currentThread().getName()).append(",class=")
				.append(getClass().getSimpleName()).append(",id=").append(id)
				.append(",host=").append(host).append(",port=").append(port)
				.append(",schema=").append(schema).append(']').toString();
	}

	/** {@code src == null} 成立时直接返回 {@code null}，其余输入继续走后面的分支。 */
	private final static byte[] encodeString(String src, String charset) {
		if (src == null) {
			return null;
		}
		if (charset == null) {
			return src.getBytes();
		}
		try {
			return src.getBytes(charset);
		} catch (UnsupportedEncodingException e) {
			return src.getBytes();
		}
	}

	/** 把关闭请求传给 super，由底层资源完成实际释放。 */
	@Override
	public void close(String reason) {
		super.close(isAuthenticated ? reason : "");
	}

	/**
	 * 设置是否允许批量执行命令
	 * @param data
	 */
	public void setOption(byte[] data) {
		CommandPacket command = new CommandPacket();
		command.read(data);
		int option = 0;
		try {
			option = command.arg[0];
			if (option == 0) {
				this.allowMultiStatements = true;
			} else if (option == 1) {
				this.allowMultiStatements = false;
			}
			EOFPacket eof = new EOFPacket();
			eof.packetId = 1;
			eof.warningCount = option;
			write(eof.write(allocate(), this, true));
		} catch (Throwable e) {
			writeErrMessage(ErrorCode.ER_UNKNOWN_COM_ERROR, "Com Set Option Error");
			return;
		}
	}
  
    /**
     * https://dev.mysql.com/doc/dev/mysql-server/8.0.11/page_protocol_com_reset_connection.html
     * https://dev.mysql.com/doc/refman/5.7/en/mysql-reset-connection.html
     *
                  与连接有关的状态受到以下影响：
        -将回滚所有活动的事务，并重置自动提交模式。           
        - 所有表锁均已释放。            
        -会话系统变量将重新初始化为相应的全局系统变量的值，包括由诸如之类的语句隐式设置的系统变量SET NAMES。           
        -用户变量设置丢失。             
        -准备好的语句被释放。
        ........
         */
    public void resetConnection() {
        // 字符集恢复为UTF8
        setCharset("utf8");
        write(writeToBuffer(OkPacket.OK, allocate()));
    }

    public boolean isEnableFlowController() {
        return enableFlowController;
    }

    public void setEnableFlowController(boolean enableFlowController) {
        this.enableFlowController = enableFlowController;
    }

    public QueueFlowController getFlowController() {
        return flowController;
    }

    /**
    * 
    * 队列流量控制器，防止队列过大内存OOM，功能：
    * 1）超过最大阀值，关闭NIO读事件，停止从网络读取mysql数据
    * 2）队列恢复到可继续写的阀值，重启NIO读事件，继续写队列
    */
    public class QueueFlowController {

        private volatile boolean readIOStopped; // 读事件的IO是否已经停止
        private Collection<BackendConnection> relationedBackendConns;// 关联的后端连接
        private final FrontendConnection frontendConn;

        public QueueFlowController(FrontendConnection c) {
            this.readIOStopped = false;
            this.relationedBackendConns = new ArrayList<BackendConnection>();
            this.frontendConn = c;
        }

        /**
         *恢复所有后端连接的读事件
         */
        private void recoverIORead() {
            if (readIOStopped) {
                synchronized (relationedBackendConns) {
                    if (readIOStopped) {// 再次判断，防止并发多次执行
                        readIOStopped = false;
                        for (final BackendConnection conn : relationedBackendConns) {
                            conn.enableRead();
                        }
                        relationedBackendConns.clear();
                        LOGGER.info("The connection[{}] has removed flow control.", frontendConn.toString());
                    }
                }
            }
        }

        private void stopIORead(final Collection<BackendConnection> conns) {
            if (null != conns && conns.size() > 0) {
                synchronized (relationedBackendConns) {
                    if (!readIOStopped) {// 再次判断，防止并发多次执行
                        readIOStopped = true;
                        for (BackendConnection conn : conns) {
                            conn.disableRead();
                            this.relationedBackendConns.add(conn);
                        }
                        LOGGER.info("Now the connection[{}]  is under flow control", frontendConn.toString());
                    }
                }
            }
        }
        /**
         * 检查writeQueue的流量控制阈值
         * 
         * @param connection
         */
        public void check(Map<RouteResultsetNode, BackendConnection> target) {
            int size = writeQueue.size();
            if (!readIOStopped && size > writeQueueStopThreshold) {
                stopIORead(target.values());
            } else {
                if (readIOStopped && size <= writeQueueRecoverThreshold) {
                    recoverIORead();
                }
            }
        }
    }
}