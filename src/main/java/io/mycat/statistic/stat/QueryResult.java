package io.mycat.statistic.stat;

/**
 * 从 MultiNodeQueryHandler.rowEofResponse 可以跟到这里的构造过程。
 * SQL 执行结果
 * 
 * @author zhuam
 *
 */
public class QueryResult {
    private String schema;      // 逻辑schema
	private String user;		//用户
	private int sqlType;		//SQL类型
	private String sql;			//SQL
	private long sqlRows;		//SQL 返回或影响的结果集长度
	private long netInBytes;	//NET IN 字节数
	private long netOutBytes;	//NET OUT 字节数
	private long startTime;		//开始时间
	private long endTime;		//结束时间
	private int resultSize;     //结果集大小
	private String host;

    /** 构造时保留 user、sqlType、sql、sqlRows、netInBytes，这些值随同一实例传给后续操作。 */
    public QueryResult(String schema, String user, int sqlType, String sql, long sqlRows,
                       long netInBytes, long netOutBytes, long startTime, long endTime
            , int resultSize, String host) {
		super();
        this.schema = schema == null ? "" : schema;
		this.user = user;
		this.sqlType = sqlType;
		this.sql = sql;
		this.sqlRows = sqlRows;
		this.netInBytes = netInBytes;
		this.netOutBytes = netOutBytes;
		this.startTime = startTime;
		this.endTime = endTime;
		this.resultSize=resultSize;
		this.host = host;
	}

	/** 在 UserStatAnalyzer.onQueryResult 中读取 user，可从该调用定位这一状态的使用时机。 */
	public String getUser() {
		return user;
	}

	/** 读取由前端分类或路由计划携带的 SQL 类型码。 */
	public int getSqlType() {
		return sqlType;
	}

	/** 在 QueryConditionAnalyzer.onQueryResult 中读取 sql，可从该调用定位这一状态的使用时机。 */
	public String getSql() {
		return sql;
	}

	/** 在 UserStatAnalyzer.onQueryResult 中读取 sqlRows，可从该调用定位这一状态的使用时机。 */
	public long getSqlRows() {
		return sqlRows;
	}

	/** 在 UserStatAnalyzer.onQueryResult 中读取 netInBytes，可从该调用定位这一状态的使用时机。 */
	public long getNetInBytes() {
		return netInBytes;
	}

	/** 在 UserStatAnalyzer.onQueryResult 中读取 netOutBytes，可从该调用定位这一状态的使用时机。 */
	public long getNetOutBytes() {
		return netOutBytes;
	}
	
	/** 在 UserStatAnalyzer.onQueryResult 中读取 startTime，可从该调用定位这一状态的使用时机。 */
	public long getStartTime() {
		return startTime;
	}

	/** 在 UserStatAnalyzer.onQueryResult 中读取 endTime，可从该调用定位这一状态的使用时机。 */
	public long getEndTime() {
		return endTime;
	}
	
	/** 在 UserStatAnalyzer.onQueryResult 中读取 resultSize，可从该调用定位这一状态的使用时机。 */
	public int getResultSize() {
		return resultSize;
	}

	/** 在 UserStatAnalyzer.onQueryResult 中读取 host，可从该调用定位这一状态的使用时机。 */
	public String getHost() {
		return host;
	}

    /** 在 UserStatAnalyzer.onQueryResult 中读取 schema，可从该调用定位这一状态的使用时机。 */
    public String getSchema() {
        return schema;
    }

}
