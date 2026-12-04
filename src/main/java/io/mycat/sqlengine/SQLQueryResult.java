package io.mycat.sqlengine;

/** 从 XARollbackCallback.onResult 可以跟到这里的 getErrMsg 调用。 */
public class SQLQueryResult<T> {
	private final T result;
	private final boolean success;
	
	private final String dataNode;	// dataNode or database name
	private String tableName;
	private String errMsg;

	public SQLQueryResult(T result, boolean success) {
		super();
		this.result = result;
		this.success = success;
		this.dataNode = null;
	}
	
	/** 构造时保留 result、success、dataNode、errMsg，这些值随同一实例传给后续操作。 */
	public SQLQueryResult(T result, boolean success, String dataNode,String errMsg) {
		super();
		this.result = result;
		this.success = success;
		this.dataNode= dataNode;
		this.errMsg=errMsg;
	}

	/** 在 XARollbackCallback.onResult 中读取 errMsg，可从该调用定位这一状态的使用时机。 */
	public String getErrMsg() {
		return errMsg;
	}

	/** MultiRowSQLQueryResultHandler.finished 会在此写入 errMsg，随后按当前对象的生命周期保存。 */
	public void setErrMsg(String errMsg) {
		this.errMsg = errMsg;
	}

	/** 在 PostgreSQLDetector.onResult 中读取 result，可从该调用定位这一状态的使用时机。 */
	public T getResult() {
		return result;
	}
	/** 在 XARollbackCallback.onResult 中读取 success，可从该调用定位这一状态的使用时机。 */
	public boolean isSuccess() {
		return success;
	}
	/** 读取逻辑节点名或当前配置指定的节点集合。 */
	public String getDataNode() {
		return dataNode;
	}
	/** 在 GlobalTableUtil.finished 中读取 tableName，可从该调用定位这一状态的使用时机。 */
	public String getTableName() {
		return tableName;
	}
	/** MySQLConsistencyChecker.setResult 会在此写入 tableName，随后按当前对象的生命周期保存。 */
	public void setTableName(String tableName) {
		this.tableName = tableName;
	}

}
