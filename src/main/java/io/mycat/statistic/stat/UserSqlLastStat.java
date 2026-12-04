package io.mycat.statistic.stat;

import java.util.*;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.ConcurrentSkipListSet;
import java.util.concurrent.locks.ReentrantLock;

/**
 * 从 UserStat 的构造器 可以跟到这里的构造过程。
 * 最后执行的 Sql
 * 
 * @author zhuam
 *
 */
public class UserSqlLastStat {
	private static final int MAX_RECORDS = 1024;
	private SortedSet<SqlLast> sqls;
	 
	public UserSqlLastStat(int count) {		
        this.sqls = new ConcurrentSkipListSet<>();
	}

	public List<SqlLast> getSqls() {
		List<SqlLast> keyList = new ArrayList<SqlLast>(sqls);
		return keyList;
	}

    public void add(String sql,  long executeTime, long startTime, long endTime,String host) {
    	SqlLast sqlLast = new SqlLast(sql, executeTime, startTime, endTime,host);
        sqls.add(sqlLast);
    }

    public void reset() {
    	this.clear();
    }
    
    public void clear() {
		sqls.clear();
	}

	/** 分支满足 {@code i == MAX_RECORDS} 时在此结束当前一层的扫描或分派。 */
	public void recycle(){
		if(sqls.size() > MAX_RECORDS){
			SortedSet<SqlLast> sqls2 = new ConcurrentSkipListSet<>();
			List<SqlLast> keyList = new ArrayList<SqlLast>(sqls);
			int i = 0;
			for(SqlLast key : keyList){
				if(i == MAX_RECORDS) {
					break;
				}
				sqls2.add(key);
				i++;
			}
			sqls = sqls2;
		}
	}
    /**
     * 记录SQL
     */
    public static class SqlLast implements Comparable<SqlLast>{
    	
    	private String sql;
    	private long executeTime;
    	private long startTime;
    	private long endTime;
		private String host;

		public SqlLast(String sql, long executeTime, long startTime, long endTime,String host) {
			super();
			this.sql = sql;
			this.executeTime = executeTime;
			this.startTime = startTime;
			this.endTime = endTime;
			this.host = host;
		}

		/** 在 ShowSQL.getRow 中读取 sql，可从该调用定位这一状态的使用时机。 */
		public String getSql() {
			return sql;
		}

		/** 在 ShowSQL.getRow 中读取 startTime，可从该调用定位这一状态的使用时机。 */
		public long getStartTime() {
			return startTime;
		}

		/** 在 ShowSQL.getRow 中读取 executeTime，可从该调用定位这一状态的使用时机。 */
		public long getExecuteTime() {
			return executeTime;
		}

		public long getEndTime() {
			return endTime;
		}

		/**
		 * 排序或比较以 {@code (int) ( st1 - this.getStartTime())} 的结果决定先后。
		 * 返回零表示在本比较规则下相等。
		 */
		@Override
		public int compareTo(SqlLast o) {
			long st1 = o == null ? 0 : o.getStartTime();
			return (int) ( st1 - this.getStartTime());
		}

		/**
		 * 对象相等性检查中，{@code obj instanceof SqlLast} 成立时直接返回 {@code this.compareTo((SqlLast)obj) == 0}，其余输入继续走后面的分支。
		 */
		@Override
		public boolean equals(Object obj) {
			if(obj instanceof SqlLast) {
				return this.compareTo((SqlLast)obj) == 0;
			} else {
				return super.equals(obj);
			}
		}

		/** 在 ShowSQL.getRow 中读取 host，可从该调用定位这一状态的使用时机。 */
		public String getHost() {
			return host;
		}
    }
    
}