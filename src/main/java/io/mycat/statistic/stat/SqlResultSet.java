package io.mycat.statistic.stat;
/**
 * 从 SqlResultSizeRecorder.addSql 可以跟到这里的 count 调用。
 * 结果集记录模型
 */
public class SqlResultSet {
	private String sql;
	private int resultSetSize = 0;
	private int count;
	
	/** 在 ShowSqlResultSet.execute 中读取 sql，可从该调用定位这一状态的使用时机。 */
	public String getSql() {
		return sql;
	}
	/** SqlResultSizeRecorder.addSql 会在此写入 sql，随后按当前对象的生命周期保存。 */
	public void setSql(String sql) {
		this.sql = sql;
	}
	/** 在 ShowSqlResultSet.execute 中读取 resultSetSize，可从该调用定位这一状态的使用时机。 */
	public int getResultSetSize() {
		return resultSetSize;
	}
	/** SqlResultSizeRecorder.addSql 会在此写入 resultSetSize，随后按当前对象的生命周期保存。 */
	public void setResultSetSize(int resultSetSize) {
		this.resultSetSize = resultSetSize;
	}
	/** 在 ShowSqlResultSet.execute 中读取 count，可从该调用定位这一状态的使用时机。 */
	public int getCount() {
		return count;
	}
	public void count() {
		this.count++;
	}
	
	
}
