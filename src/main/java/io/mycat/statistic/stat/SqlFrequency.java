package io.mycat.statistic.stat;

import java.util.concurrent.atomic.AtomicLong;

/** 从 UserSqlHighStat.addSql 可以跟到这里的 incCount 调用。 */
public class SqlFrequency implements Comparable<SqlFrequency>{
	private String sql;
	private AtomicLong count = new AtomicLong(0);
	private long lastTime = 0;
	private long executeTime = 0;
	private long allExecuteTime = 0;
	private long maxTime = 0;
	private long avgTime = 0;
	private long minTime = 0;
	private String host;
	
	/** 在 ShowSQLHigh.execute 中读取 sql，可从该调用定位这一状态的使用时机。 */
	public String getSql() {
		return sql;
	}

	/** UserSqlHighStat.addSql 会在此写入 sql，随后按当前对象的生命周期保存。 */
	public void setSql(String sql) {
		this.sql = sql;
	}

	public long getCount() {
		return this.count.get();
	}

	public void incCount() {
		this.count.getAndIncrement();
	}

	/** 在 ShowSQLHigh.execute 中读取 lastTime，可从该调用定位这一状态的使用时机。 */
	public long getLastTime() {
		return lastTime;
	}
	
	/** UserSqlHighStat.addSql 会在此写入 lastTime，随后按当前对象的生命周期保存。 */
	public void setLastTime(long lastTime) {
		this.lastTime = lastTime;
	}
	
	/** 在 ShowSQLHigh.execute 中读取 executeTime，可从该调用定位这一状态的使用时机。 */
	public long getExecuteTime() {
		return executeTime;
	}
	
	/** 在 ShowSQLHigh.execute 中读取 maxTime，可从该调用定位这一状态的使用时机。 */
	public long getMaxTime() {
		return maxTime;
	}
	
	/** 在 ShowSQLHigh.execute 中读取 minTime，可从该调用定位这一状态的使用时机。 */
	public long getMinTime() {
		return minTime;
	}
	
	/** 在 ShowSQLHigh.execute 中读取 avgTime，可从该调用定位这一状态的使用时机。 */
	public long getAvgTime() {
		return avgTime;
	}	
	
	/** 调用现场见 UserSqlHighStat.addSql，可从那里追踪本次操作所处的流程。 */
	public void setExecuteTime(long execTime) {
		if (execTime > this.maxTime) {
			this.maxTime = execTime;
		}
		if (this.minTime == 0) {
			this.minTime = execTime;
		}
		if (execTime > 0
				&& execTime < this.minTime) {
				this.minTime = execTime;
		}
		this.allExecuteTime+=execTime;
		if (count.get() > 0) {
			this.avgTime = this.allExecuteTime / this.count.get();
		}		
		this.executeTime = execTime;
	}

	@Override
	public int compareTo(SqlFrequency o) {
		long para = o.count.get() - count.get();
		long para2 = o.lastTime - lastTime;
		return  para == 0L ? (int)(para2 == 0L ? o.allExecuteTime - allExecuteTime : para2) : (int)para ;
	}

	/**
	 * 对象相等性检查中，{@code obj instanceof SqlFrequency} 成立时直接返回 {@code this.compareTo((SqlFrequency)obj) == 0}，其余输入继续走后面的分支。
	 */
	@Override
	public boolean equals(Object obj) {
		if(obj instanceof SqlFrequency) {
			return this.compareTo((SqlFrequency)obj) == 0;
		} else {
			return super.equals(obj);
		}
	}

	/** 在 ShowSQLHigh.execute 中读取 host，可从该调用定位这一状态的使用时机。 */
	public String getHost() {
		return host;
	}

	/** UserSqlHighStat.addSql 会在此写入 host，随后按当前对象的生命周期保存。 */
	public void setHost(String host) {
		this.host = host;
	}
}