package io.mycat.backend.jdbc;

import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import io.mycat.MycatServer;
import io.mycat.backend.BackendConnection;
import io.mycat.backend.mysql.PacketUtil;
import io.mycat.backend.mysql.nio.handler.ConnectionHeartBeatHandler;
import io.mycat.backend.mysql.nio.handler.ResponseHandler;
import io.mycat.config.ErrorCode;
import io.mycat.config.Isolations;
import io.mycat.net.NIOProcessor;
import io.mycat.net.mysql.EOFPacket;
import io.mycat.net.mysql.ErrorPacket;
import io.mycat.net.mysql.FieldPacket;
import io.mycat.net.mysql.OkPacket;
import io.mycat.net.mysql.ResultSetHeaderPacket;
import io.mycat.net.mysql.RowDataPacket;
import io.mycat.route.Procedure;
import io.mycat.route.ProcedureParameter;
import io.mycat.route.RouteResultsetNode;
import io.mycat.server.ServerConnection;
import io.mycat.server.parser.ServerParse;
import io.mycat.util.MysqlDefs;
import io.mycat.util.ObjectUtil;
import io.mycat.util.ResultSetUtil;
import io.mycat.util.StringUtil;
import io.mycat.util.TimeUtil;

/**
 * 将后端 JDBC 连接适配成 Mycat 的 BackendConnection。
 * Statement 和 ResultSet 在业务执行器中使用，再转为与原生后端一致的 ResponseHandler 回调。
 */
public class JDBCConnection implements BackendConnection {
	protected static final Logger LOGGER = LoggerFactory
			.getLogger(JDBCConnection.class);
	private JDBCDatasource pool;
	private volatile String schema;
	private volatile String dbType;
	private volatile String oldSchema;
	private byte packetId;
	private int txIsolation;
	private volatile boolean running = false;
	private volatile boolean borrowed;
	private long id = 0;
	private String host;
	private int port;
	private Connection con;
	private ResponseHandler respHandler;
	private volatile Object attachement;

	boolean headerOutputed = false;
	private volatile boolean modifiedSQLExecuted;
	private final long startTime;
	private long lastTime;
	private boolean isSpark = false;

	private NIOProcessor processor;
	private boolean setSchemaFail = false;

	private volatile int sqlSelectLimit = -1;
	private boolean fromSlaveDB;
	
	
	
	/** 在 ShowBackend.getRow 中读取 processor，可从该调用定位这一状态的使用时机。 */
	public NIOProcessor getProcessor() {
        return processor;
    }

    /** JDBCDatasource.createNewConnection 会在此写入 processor，随后按当前对象的生命周期保存。 */
    public void setProcessor(NIOProcessor processor) {
        this.processor = processor;
    }

    public JDBCConnection() {
		startTime = System.currentTimeMillis();
	}

	public Connection getCon() {
		return con;
	}

	/** JDBCDatasource.createNewConnection 会在此写入 con，随后按当前对象的生命周期保存。 */
	public void setCon(Connection con) {
		this.con = con;

	}

	/** 后续调用可在 JDBCConnection.rollback 中继续追踪。 */
	@Override
	public void close(String reason) {
		try {
			try {
				if (!isAutocommit()) {
					rollback();
					con.setAutoCommit(true);
				}
			}catch (Exception e){
				LOGGER.error("close jdbc connection, found it is in transcation so try to rollback");
			}
			con.close();
			if(processor!=null){
			    processor.removeConnection(this);
			}
			
		} catch (SQLException e) {
		}

	}

    /** 后续调用可在 JDBCConnection.close 中继续追踪。 */
    @Override
    public void closeWithoutRsp(String reason) {
        // TODO Auto-generated method stub
        close(reason);
    }

	/** JDBCDatasource.createNewConnection 会在此写入 id，随后按当前对象的生命周期保存。 */
	public void setId(long id) {
        this.id = id;
    }
	
	/** 在 ReloadConfig.reload_all 中读取 pool，可从该调用定位这一状态的使用时机。 */
	public JDBCDatasource getPool() {
        return pool;
    }

    /** JDBCDatasource.createNewConnection 会在此写入 pool，随后按当前对象的生命周期保存。 */
    public void setPool(JDBCDatasource pool) {
		this.pool = pool;
	}

	/** JDBCDatasource.createNewConnection 会在此写入 host，随后按当前对象的生命周期保存。 */
	public void setHost(String host) {
		this.host = host;
	}

	/** JDBCDatasource.createNewConnection 会在此写入 port，随后按当前对象的生命周期保存。 */
	public void setPort(int port) {
		this.port = port;
	}

	/** 在 ConMap.getActiveCountForDs 中可查到这里的实参和返回后的处理。 */
	@Override
	public boolean isClosed() {
		try {
			return con == null || con.isClosed();
		} catch (SQLException e) {
			return true;
		}
	}

	/** 用当前时间与最近一次活动时刻比较，判定本轮空闲或超时检查的结果。 */
	@Override
	public void idleCheck() {
	    if(TimeUtil.currentTimeMillis() > lastTime + pool.getConfig().getIdleTimeout()){
	        close(" idle  check");
	    }
	}

	@Override
	public long getStartupTime() {
		return startTime;
	}

	@Override
	public String getHost() {
		return this.host;
	}

	@Override
	public int getPort() {
		return this.port;
	}

	@Override
	public int getLocalPort() {
		return 0;
	}

	@Override
	public long getNetInBytes() {

		return 0;
	}

	@Override
	public long getNetOutBytes() {
		return 0;
	}

	@Override
	public boolean isModifiedSQLExecuted() {
		return modifiedSQLExecuted;
	}

	/** 读取连接是否取自读源。 */
	@Override
	public boolean isFromSlaveDB() {
		return fromSlaveDB;
	}

	public String getDbType() {
		return this.dbType;
	}

	public void setDbType(String newDbType) {
		this.dbType = newDbType.toUpperCase();
		this.isSpark = dbType.equals("SPARK");

	}

	/** 在 ConMap.getActiveCountForSchema 中读取 schema，可从该调用定位这一状态的使用时机。 */
	@Override
	public String getSchema() {
		return this.schema;
	}

	@Override
	public void setSchema(String newSchema) {
		this.oldSchema = this.schema;
		this.schema = newSchema;

	}

	@Override
	public long getLastTime() {

		return lastTime;
	}

	@Override
	public boolean isClosedOrQuit() {
		return this.isClosed();
	}

	/** 更新本次连接使用者留给异步回调的关联对象。 */
	@Override
	public void setAttachment(Object attachment) {
		this.attachement = attachment;

	}

	/** 把关闭请求传给 this，由底层资源完成实际释放。 */
	@Override
	public void quit() {
		this.close("client quit");

	}

	@Override
	public void setLastTime(long currentTimeMillis) {
		this.lastTime = currentTimeMillis;

	}

	/** 在后端连接上登记接收者，后续的字段、数据或错误由登记的处理器接收。 */
	@Override
	public void release() {
		modifiedSQLExecuted = false;
		setResponseHandler(null);
		pool.releaseChannel(this);
	}

	public void setRunning(boolean running) {
		this.running = running;

	}

	@Override
	public boolean setResponseHandler(ResponseHandler commandHandler) {
		respHandler = commandHandler;
		return false;
	}

	/** 提交当前 JDBC 事务，把成功或失败转成统一的后端响应，使调用方可按节点协调事务结果。 */
	@Override
	public void commit() {
		try {
			if (con.getAutoCommit()) {
				LOGGER.warn("when jdbc con is autocommit call commit");
			} else {
				con.commit();
			}
			this.respHandler.okResponse(OkPacket.OK, this);
		} catch (SQLException e) {
			throw new RuntimeException(e);
		}
	}
    /**
     * {@code nativeIsolation== Isolations.REPEATED_READ} 成立时直接返回 {@code Connection.TRANSACTION_REPEATABLE_READ}，其余输入继续走后面的分支。
     */
    private  int convertNativeIsolationToJDBC(int nativeIsolation)
    {
        if(nativeIsolation== Isolations.REPEATED_READ)
        {
            return Connection.TRANSACTION_REPEATABLE_READ;
        }else
        if(nativeIsolation== Isolations.SERIALIZABLE)
        {
            return Connection.TRANSACTION_SERIALIZABLE;
        } else
        {
            return nativeIsolation;
        }
    }


	/** {@code isTxReadonly() == txReadonly} 成立时提前结束本次操作，后面的处理只在此条件未命中时执行。 */
	private void syncTxReadonly(boolean txReadonly)
	{
		if(isTxReadonly() == txReadonly) {
			return;
		}
		try
		{
			con.setReadOnly(false);
		} catch (SQLException e)
		{
			LOGGER.warn("set setReadOnly error:",e);
		}
	}
    /** 后续调用可在 JDBCConnection.convertNativeIsolationToJDBC 中继续追踪。 */
    private void syncIsolation(int nativeIsolation)
    {
        int jdbcIsolation=convertNativeIsolationToJDBC(nativeIsolation);
        int srcJdbcIsolation=   getTxIsolation();
		if (jdbcIsolation == srcJdbcIsolation || "oracle".equalsIgnoreCase(getDbType())
				&& jdbcIsolation != Connection.TRANSACTION_READ_COMMITTED
				&& jdbcIsolation != Connection.TRANSACTION_SERIALIZABLE) {
			return;
		}
		try
        {
            con.setTransactionIsolation(jdbcIsolation);
        } catch (SQLException e)
        {
            LOGGER.warn("set txisolation error:",e);
        }
    }
	/** 后续调用可在 ShowVariables.execute 中继续追踪。 */
	private void executeSQL(RouteResultsetNode rrn, ServerConnection sc,
							boolean autocommit) throws IOException {
		String orgin = rrn.getStatement();
		// String sql = rrn.getStatement().toLowerCase();
		// LOGGER.info("JDBC SQL:"+orgin+"|"+sc.toString());
		if (!modifiedSQLExecuted && rrn.isModifySQL()) {
			modifiedSQLExecuted = true;
		}

		try {
            syncIsolation(sc.getTxIsolation()) ;
			syncTxReadonly(sc.isTxReadonly());
			if (!this.schema.equals(this.oldSchema)) {
				con.setCatalog(schema);
				if (!setSchemaFail) {
                    try {
                        con.setSchema(schema); //add@byron to test
                    } catch (Throwable e) {
                        LOGGER.error("JDBC setSchema Exception for " + schema, e);
                        setSchemaFail = true;
                    }
                }
				this.oldSchema = schema;
			}
			if (!this.isSpark) {
				con.setAutoCommit(autocommit);
			}
			int sqlType = rrn.getSqlType();
             if(rrn.isCallStatement()&&"oracle".equalsIgnoreCase(getDbType()))
             {
                 //存储过程暂时只支持oracle
                 ouputCallStatement(rrn,sc,orgin);
             }  else
			if (sqlType == ServerParse.SELECT || sqlType == ServerParse.SHOW) {
				if ((sqlType == ServerParse.SHOW) && (!dbType.equals("MYSQL"))) {
					// showCMD(sc, orgin);
					//ShowVariables.execute(sc, orgin);
					ShowVariables.execute(sc, orgin,this);
				} else if ("SELECT CONNECTION_ID()".equalsIgnoreCase(orgin)) {
					//ShowVariables.justReturnValue(sc,String.valueOf(sc.getId()));
					ShowVariables.justReturnValue(sc,String.valueOf(sc.getId()),this);
				} else {
					// JDBC SELECT 由结果集转换为 MySQL 协议字段和数据行，再回到单片或多片处理器。
					ouputResultSet(sc, orgin);
				}
			} else {
				executeddl(sc, orgin);
			}

		} catch (SQLException e) {

			String msg = e.getMessage();
			ErrorPacket error = new ErrorPacket();
			error.packetId = ++packetId;
			error.errno = e.getErrorCode();
			error.message = msg.getBytes();
			LOGGER.error("sql execute error, "+ msg , e);
			this.respHandler.errorResponse(error.writeToBytes(sc), this);
		}
		catch (Exception e) {
			String msg = e.getMessage();
			ErrorPacket error = new ErrorPacket();
			error.packetId = ++packetId;
			error.errno = ErrorCode.ER_UNKNOWN_ERROR;
			error.message = ((msg == null) ? e.toString().getBytes() : msg.getBytes());
			String err = null;
			if(error.message!=null){
			    err = new String(error.message);
			}
			LOGGER.error("sql execute error, "+ err , e);
			this.respHandler.errorResponse(error.writeToBytes(sc), this);
		}
		finally {
			this.running = false;
		}

	}

	/** 本方法的后续处理可从 StringUtil.encode 继续跟踪。 */
	private FieldPacket getNewFieldPacket(String charset, String fieldName) {
		FieldPacket fieldPacket = new FieldPacket();
		fieldPacket.orgName = StringUtil.encode(fieldName, charset);
		fieldPacket.name = StringUtil.encode(fieldName, charset);
		fieldPacket.length = 20;
		fieldPacket.flags = 0;
		fieldPacket.decimals = 0;
		int javaType = 12;
		fieldPacket.type = (byte) (MysqlDefs.javaTypeMysql(javaType) & 0xff);
		return fieldPacket;
	}

	/** 通过 JDBC Statement 向实际数据库提交修改，受影响行数由后端返回。 */
	private void executeddl(ServerConnection sc, String sql)
			throws SQLException {
		Statement stmt = null;
		try {
			stmt = con.createStatement();
			int count = stmt.executeUpdate(sql,Statement.RETURN_GENERATED_KEYS);
			long lastInsertId = 0;
			if("mysql".equalsIgnoreCase(getDbType())) {
				ResultSet generatedKeys = stmt.getGeneratedKeys();
				if (generatedKeys != null){
					ResultSetMetaData metaData = generatedKeys.getMetaData();
					if (metaData.getColumnCount() == 1){
						lastInsertId = (generatedKeys.next() ? generatedKeys.getLong(1) : 0L);
					}
				}
			}
			OkPacket okPck = new OkPacket();
			okPck.affectedRows = count;
			okPck.insertId = lastInsertId;
			okPck.packetId = ++packetId;
			okPck.message = " OK!".getBytes();
			this.respHandler.okResponse(okPck.writeToBytes(sc), this);
		}catch (Exception e){
			LOGGER.error("",e);
			throw e;
		}finally {
			if (stmt != null) {
				try {
					stmt.close();
				} catch (SQLException e) {
					LOGGER.error("",e);
				}
			}
		}
	}


    private static int oracleCURSORTypeValue=-10;
    static
    {
        Object cursor = ObjectUtil.getStaticFieldValue("oracle.jdbc.OracleTypes", "CURSOR");
        if(cursor!=null) {
			oracleCURSORTypeValue = (int) cursor;
		}
    }
	/** 后续调用可在 Procedure.toPreCallSql 中继续追踪。 */
	private void ouputCallStatement(RouteResultsetNode rrn,ServerConnection sc, String sql)
			throws SQLException {

        CallableStatement stmt = null;
        ResultSet rs = null;
		try {
            Procedure procedure = rrn.getProcedure();
            Collection<ProcedureParameter> paramters=    procedure.getParamterMap().values();
            String callSql = procedure.toPreCallSql(null);
            stmt = con.prepareCall(callSql);
			if (sc.getSqlSelectLimit() > 0) {
				stmt.setMaxRows(sc.getSqlSelectLimit());
			}
            for (ProcedureParameter paramter : paramters)
            {
                if((ProcedureParameter.IN.equalsIgnoreCase(paramter.getParameterType())
                        ||ProcedureParameter.INOUT.equalsIgnoreCase(paramter.getParameterType())))
                {
                  Object value=  paramter.getValue()!=null ?paramter.getValue():paramter.getName();
                    stmt.setObject(paramter.getIndex(),value);
                }

                if(ProcedureParameter.OUT.equalsIgnoreCase(paramter.getParameterType())
                        ||ProcedureParameter.INOUT.equalsIgnoreCase(paramter.getParameterType())  )
                {
                    int jdbcType ="oracle".equalsIgnoreCase(getDbType())&& procedure.getListFields().contains(paramter.getName())?oracleCURSORTypeValue: paramter.getJdbcType();
                    stmt.registerOutParameter(paramter.getIndex(), jdbcType);
                }
            }

            boolean hadResults= stmt.execute();

            ByteBuffer byteBuf = sc.allocate();
            if(procedure.getSelectColumns().size()>0&&!procedure.isResultList())
            {
                List<FieldPacket> fieldPks = new LinkedList<FieldPacket>();
                for (ProcedureParameter paramter : paramters)
                {
                    if (!procedure.getListFields().contains(paramter.getName())&&(ProcedureParameter.OUT.equalsIgnoreCase(paramter.getParameterType())
                            || ProcedureParameter.INOUT.equalsIgnoreCase(paramter.getParameterType()))   )
                    {
                        FieldPacket packet = PacketUtil.getField(paramter.getName(), MysqlDefs.javaTypeMysql(paramter.getJdbcType()));
                        fieldPks.add(packet);
                    }
                }
                int colunmCount = fieldPks.size();

                ResultSetHeaderPacket headerPkg = new ResultSetHeaderPacket();
                headerPkg.fieldCount = fieldPks.size();
                headerPkg.packetId = ++packetId;

                byteBuf = headerPkg.write(byteBuf, sc, true);
                byteBuf.flip();
                byte[] header = new byte[byteBuf.limit()];
                byteBuf.get(header);
                byteBuf.clear();


                List<byte[]> fields = new ArrayList<byte[]>(fieldPks.size());
                Iterator<FieldPacket> itor = fieldPks.iterator();
                while (itor.hasNext()) {
                    FieldPacket curField = itor.next();
                    curField.packetId = ++packetId;
                    byteBuf = curField.write(byteBuf, sc, false);
                    byteBuf.flip();
                    byte[] field = new byte[byteBuf.limit()];
                    byteBuf.get(field);
                    byteBuf.clear();
                    fields.add(field);
                    itor.remove();
                }
                EOFPacket eofPckg = new EOFPacket();
                eofPckg.packetId = ++packetId;
                byteBuf = eofPckg.write(byteBuf, sc, false);
                byteBuf.flip();
                byte[] eof = new byte[byteBuf.limit()];
                byteBuf.get(eof);
                byteBuf.clear();
                this.respHandler.fieldEofResponse(header, fields, eof, this);
                RowDataPacket curRow = new RowDataPacket(colunmCount);
                for (String name : procedure.getSelectColumns())
                {
                    ProcedureParameter procedureParameter=   procedure.getParamterMap().get(name);
					Object object = stmt.getObject(procedureParameter.getIndex());
					if (object != null){
						curRow.add(StringUtil.encode(String.valueOf(object),
								sc.getCharset()));
					}else {
						curRow.add(null);
					}
                }

                curRow.packetId = ++packetId;
                byteBuf = curRow.write(byteBuf, sc, false);
                byteBuf.flip();
                byte[] row = new byte[byteBuf.limit()];
                byteBuf.get(row);
                byteBuf.clear();
                this.respHandler.rowResponse(row, this);

                eofPckg = new EOFPacket();
                eofPckg.packetId = ++packetId;
                if(procedure.isResultList())
                {
                    eofPckg.status = 42;
                }
                byteBuf = eofPckg.write(byteBuf, sc, false);
                byteBuf.flip();
                eof = new byte[byteBuf.limit()];
                byteBuf.get(eof);
                byteBuf.clear();
                this.respHandler.rowEofResponse(eof, this);
            }


            if(procedure.isResultList())
            {
                List<FieldPacket> fieldPks = new LinkedList<FieldPacket>();
                int listSize=procedure.getListFields().size();
                for (ProcedureParameter paramter : paramters)
                {
                    if (procedure.getListFields().contains(paramter.getName())&&(ProcedureParameter.OUT.equalsIgnoreCase(paramter.getParameterType())
                            || ProcedureParameter.INOUT.equalsIgnoreCase(paramter.getParameterType()))  )
                    {
                        listSize--;

                        Object object = stmt.getObject(paramter.getIndex());
                        rs= (ResultSet) object;
                        if(rs==null) {
							continue;
						}
                        ResultSetUtil.resultSetToFieldPacket(sc.getCharset(), fieldPks, rs,
                                this.isSpark);

                        int colunmCount = fieldPks.size();
                        ResultSetHeaderPacket headerPkg = new ResultSetHeaderPacket();
                        headerPkg.fieldCount = fieldPks.size();
                        headerPkg.packetId = ++packetId;

                        byteBuf = headerPkg.write(byteBuf, sc, true);
                        byteBuf.flip();
                        byte[] header = new byte[byteBuf.limit()];
                        byteBuf.get(header);
                        byteBuf.clear();


                        List<byte[]> fields = new ArrayList<byte[]>(fieldPks.size());
                        Iterator<FieldPacket> itor = fieldPks.iterator();
                        while (itor.hasNext()) {
                            FieldPacket curField = itor.next();
                            curField.packetId = ++packetId;
                            byteBuf = curField.write(byteBuf, sc, false);
                            byteBuf.flip();
                            byte[] field = new byte[byteBuf.limit()];
                            byteBuf.get(field);
                            byteBuf.clear();
                            fields.add(field);
                            itor.remove();
                        }
                        EOFPacket eofPckg = new EOFPacket();
                        eofPckg.packetId = ++packetId;
                        byteBuf = eofPckg.write(byteBuf, sc, false);
                        byteBuf.flip();
                        byte[] eof = new byte[byteBuf.limit()];
                        byteBuf.get(eof);
                        byteBuf.clear();
                        this.respHandler.fieldEofResponse(header, fields, eof, this);

                        // output row
                        while (rs.next()) {
                            RowDataPacket curRow = new RowDataPacket(colunmCount);
                            for (int i = 0; i < colunmCount; i++) {
                                int j = i + 1;
								Object object1 = rs.getObject(j);
								if (object1 == null){
									curRow.add(null);
								}else {
									curRow.add(StringUtil.encode(Objects.toString(object1),
											sc.getCharset()));
								}
                            }
                            curRow.packetId = ++packetId;
                            byteBuf = curRow.write(byteBuf, sc, false);
                            byteBuf.flip();
                            byte[] row = new byte[byteBuf.limit()];
                            byteBuf.get(row);
                            byteBuf.clear();
                            this.respHandler.rowResponse(row, this);
                        }
                        eofPckg = new EOFPacket();
                        eofPckg.packetId = ++packetId;
                        if(listSize!=0)
                        {
                            eofPckg.status = 42;
                        }
                        byteBuf = eofPckg.write(byteBuf, sc, false);
                        byteBuf.flip();
                        eof = new byte[byteBuf.limit()];
                        byteBuf.get(eof);
                        byteBuf.clear();
                        this.respHandler.rowEofResponse(eof, this);
                    }
                }

            }



            if(!procedure.isResultSimpleValue())
            {
                byte[] OK = new byte[] { 7, 0, 0, 1, 0, 0, 0, 2, 0, 0,
                        0 };
                OK[3]=++packetId;
                this.respHandler.okResponse(OK,this);
            }
            sc.recycle(byteBuf);
		} finally {
            if (rs != null) {
                try {
                    rs.close();
                } catch (SQLException e) {

                }
            }
			if (stmt != null) {
				try {
					stmt.close();
				} catch (SQLException e) {

				}
			}
		}
	}


    /** 读取 JDBC 元数据与每行内容，构造 MySQL 字段和行数据，依次通知同一个响应处理器，最后发送行结束通知。 */
    private void ouputResultSet(ServerConnection sc, String sql)
            throws SQLException {
        ResultSet rs = null;
        Statement stmt = null;

		try {
			stmt = con.createStatement();
			if (sc.getSqlSelectLimit() > 0) {
				stmt.setMaxRows(sc.getSqlSelectLimit());
			}
			rs = stmt.executeQuery(sql);

			List<FieldPacket> fieldPks = new LinkedList<FieldPacket>();
			ResultSetUtil.resultSetToFieldPacket(sc.getCharset(), fieldPks, rs,
					this.isSpark);
			int colunmCount = fieldPks.size();
			ByteBuffer byteBuf = sc.allocate();
			ResultSetHeaderPacket headerPkg = new ResultSetHeaderPacket();
			headerPkg.fieldCount = fieldPks.size();
			headerPkg.packetId = ++packetId;

			byteBuf = headerPkg.write(byteBuf, sc, true);
			byteBuf.flip();
			byte[] header = new byte[byteBuf.limit()];
			byteBuf.get(header);
			byteBuf.clear();
			List<byte[]> fields = new ArrayList<byte[]>(fieldPks.size());
			Iterator<FieldPacket> itor = fieldPks.iterator();
			while (itor.hasNext()) {
				FieldPacket curField = itor.next();
				curField.packetId = ++packetId;
				byteBuf = curField.write(byteBuf, sc, false);
				byteBuf.flip();
				byte[] field = new byte[byteBuf.limit()];
				byteBuf.get(field);
				byteBuf.clear();
				fields.add(field);
			}
			EOFPacket eofPckg = new EOFPacket();
			eofPckg.packetId = ++packetId;
			byteBuf = eofPckg.write(byteBuf, sc, false);
			byteBuf.flip();
			byte[] eof = new byte[byteBuf.limit()];
			byteBuf.get(eof);
			byteBuf.clear();
			this.respHandler.fieldEofResponse(header, fields, eof, this);

			// output row
			while (rs.next()) {
				RowDataPacket curRow = new RowDataPacket(colunmCount);
				for (int i = 0; i < colunmCount; i++) {
					int j = i + 1;
					if(MysqlDefs.isBianry((byte) fieldPks.get(i).type)) {
							curRow.add(rs.getBytes(j));
					} else if(fieldPks.get(i).type == MysqlDefs.FIELD_TYPE_DECIMAL ||
							fieldPks.get(i).type == (MysqlDefs.FIELD_TYPE_NEW_DECIMAL - 256)) { // field type is unsigned byte
						// ensure that do not use scientific notation format
						BigDecimal val = rs.getBigDecimal(j);
						curRow.add(StringUtil.encode(val != null ? val.toPlainString() : null,
								sc.getCharset()));
					} else {
						   curRow.add(StringUtil.encode(rs.getString(j),
								   sc.getCharset()));
					}

				}
				curRow.packetId = ++packetId;
				byteBuf = curRow.write(byteBuf, sc, false);
				byteBuf.flip();
				byte[] row = new byte[byteBuf.limit()];
				byteBuf.get(row);
				byteBuf.clear();
				this.respHandler.rowResponse(row, this);
			}

			fieldPks.clear();

			// end row
			eofPckg = new EOFPacket();
			eofPckg.packetId = ++packetId;
			byteBuf = eofPckg.write(byteBuf, sc, false);
			byteBuf.flip();
			eof = new byte[byteBuf.limit()];
			byteBuf.get(eof);
			sc.recycle(byteBuf);
			this.respHandler.rowEofResponse(eof, this);
		} finally {
			if (rs != null) {
				try {
					rs.close();
				} catch (SQLException e) {

				}
			}
			if (stmt != null) {
				try {
					stmt.close();
				} catch (SQLException e) {

				}
			}
		}
	}

	@Override
	public void query(final String sql) throws UnsupportedEncodingException {
		if(respHandler instanceof ConnectionHeartBeatHandler)
		{
			justForHeartbeat(sql);
		}    else
		{
			throw new UnsupportedOperationException("global seq and share join and special io.mycat.backend.mysql.nio.handler.ResponseHandler  are not unsupported in jdbc driver yet ");
		}
	}
	/** 后续调用可在 ErrorPacket.writeToBytes 中继续追踪。 */
	private void justForHeartbeat(String sql)
			  {

		Statement stmt = null;

		try {
			stmt = con.createStatement();
			stmt.execute(sql);
			if(!isAutocommit()){ //如果在写库上，如果是事务方式的连接，需要进行手动commit
			    con.commit();
			}
			this.respHandler.okResponse(OkPacket.OK, this);

		}
		catch (Exception e)
		{
			String msg = e.getMessage();
			ErrorPacket error = new ErrorPacket();
			error.packetId = ++packetId;
			error.errno = ErrorCode.ER_UNKNOWN_ERROR;
			error.message = msg.getBytes();
			this.respHandler.errorResponse(error.writeToBytes(), this);
		}
		finally {
			if (stmt != null) {
				try {
					stmt.close();
				} catch (SQLException e) {

				}
			}
		}
	}
	@Override
	public Object getAttachment() {
		return this.attachement;
	}

	@Override
	public String getCharset() {
		return null;
	}

	/**
	 * 在线程池中执行阻塞的 JDBC 调用。
	 * 要看默认示例的实际取数过程，继续跟 executeSQL 与 ouputResultSet。
	 */
	@Override
	public void execute(final RouteResultsetNode node,
						final ServerConnection source, final boolean autocommit)
			throws IOException {
		this.sqlSelectLimit = source.getSqlSelectLimit();
    	Runnable runnable = new Runnable() {
			@Override
			public void run() {
				try {
					executeSQL(node, source, autocommit);
				} catch (IOException e) {
					throw new RuntimeException(e);
				}
			}
		};

		// JDBC 读写会阻塞，在线程池处理，数据到达后再回调结果处理器。
		MycatServer.getInstance().getBusinessExecutor().execute(runnable);
	}

	@Override
	public void recordSql(String host, String schema, String statement) {

	}

	@Override
	public boolean syncAndExcute() {
		return true;
	}

	/** 通过当前 JDBC 连接回滚后端工作，再将执行结果交给本次事务的响应处理器。 */
	@Override
	public void rollback() {
		try {
			con.rollback();

			this.respHandler.okResponse(OkPacket.OK, this);
		} catch (SQLException e) {
			throw new RuntimeException(e);
		}
	}

	public boolean isRunning() {
		return this.running;
	}

	/** 读取连接是否已经被业务借用。 */
	@Override
	public boolean isBorrowed() {
		return this.borrowed;
	}

	/** 更新连接是否已经被业务借用。 */
	@Override
	public void setBorrowed(boolean borrowed) {
		this.borrowed = borrowed;

	}

	@Override
	public int getTxIsolation() {
		if (con != null) {
			try {
				return con.getTransactionIsolation();
			} catch (SQLException e) {
				return 0;
			}
		} else {
			return -1;
		}
	}

	/** {@code con == null} 成立时直接返回 {@code true}，其余输入继续走后面的分支。 */
	@Override
	public boolean isAutocommit() {
		if (con == null) {
			return true;
		} else {
			try {
				return con.getAutoCommit();
			} catch (SQLException e) {

			}
		}
		return true;
	}

	@Override
	public boolean isTxReadonly() {
		if (con == null) {
			return true;
		} else {
			try {
				return con.isReadOnly();
			} catch (SQLException e) {

			}
		}
		return true;
	}

	@Override
	public int getSqlSelectLimit() {
		return sqlSelectLimit;
	}

	@Override
	public long getId() {
		return id;
	}

	@Override
    public String toString() {
        return "JDBCConnection [id=" + id +",autocommit="+this.isAutocommit()+",pool=" + pool + ", schema=" + schema + ", dbType=" + dbType + ", oldSchema="
                + oldSchema + ", packetId=" + packetId + ", txIsolation=" + txIsolation + ", running=" + running
                + ", borrowed=" + borrowed + ", host=" + host + ", port=" + port + ", con=" + con
                + ", respHandler=" + respHandler + ", attachement=" + attachement + ", headerOutputed="
                + headerOutputed + ", modifiedSQLExecuted=" + modifiedSQLExecuted + ", startTime=" + startTime
                + ", lastTime=" + lastTime + ", isSpark=" + isSpark + ", processor=" + processor + "]";
    }

	@Override
	public void discardClose(String reason) {
		// TODO Auto-generated method stub
		
	}

	/** 后续调用可在 JDBCConnection.query 中继续追踪。 */
	@Override
	public void query(String sql, int charsetIndex) {
		try {
			query(sql);
		} catch (UnsupportedEncodingException e) {
			e.printStackTrace();
			LOGGER.debug("UnsupportedEncodingException :"+ e.getMessage());
		}		
	}

	/** 通过实际 JDBC 连接状态或探测操作判断底层连接能否继续提供服务。 */
	@Override
	public boolean checkAlive() {
		try {
			if(!con.isClosed()){
				if(pool.getConfig().isCheckAlive()){
					try(Statement statement = con.createStatement()){
						statement.execute(pool.getHeartbeat().getHeartbeatSQL());
					}
				}
				return true;
			}else {
				return false;
			}
		} catch (SQLException e) {
			LOGGER.error("connection is closed",e);
			return false;
		}
	}

    @Override
    public void disableRead() {
        // TODO Auto-generated method stub

    }

    @Override
    public void enableRead() {
        // TODO Auto-generated method stub

    }

	/** 更新连接是否取自读源。 */
	public void setFromSlaveDB(boolean fromSlaveDB) {
		this.fromSlaveDB = fromSlaveDB;
	}
}
