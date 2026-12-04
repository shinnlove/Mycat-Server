package io.mycat.statistic.stat;

import java.util.ArrayList;
import java.util.List;
import java.util.SortedSet;
import java.util.concurrent.ConcurrentSkipListSet;

/** 从 UserStat 的构造器 可以跟到这里的构造过程。 */
public class UserSqlLargeStat {
	
    private final int count;
    private SortedSet<SqlLarge> sqls;

    public UserSqlLargeStat(int count) {
        this.count = count;
        this.sqls = new ConcurrentSkipListSet<>();
    }

    public List<SqlLarge> getSqls() {
        List<SqlLarge> list = new ArrayList<>(sqls);
        return list;
    }

    public void add(String sql, long sqlRows, long executeTime, long startTime, long endTime,String host) {
    	SqlLarge sqlLarge = new SqlLarge(sql, sqlRows, executeTime, startTime, endTime,host);
    	this.add( sqlLarge );
    }
    
    public void add(SqlLarge sql) {
        sqls.add(sql);
    }
    
    public void reset() {
    	this.clear();
    }

    public void clear() {
        sqls.clear();
    }

    /** 分支满足 {@code i == count} 时在此结束当前一层的扫描或分派。 */
    public void recycle() {
        if(sqls.size() > count){
            SortedSet<SqlLarge> sqls2 = new ConcurrentSkipListSet<>();
            List<SqlLarge> keyList = new ArrayList<SqlLarge>(sqls);
            int i = 0;
            for(SqlLarge key : keyList){
                if(i == count) {
                    break;
                }
                sqls2.add(key);
                i++;
            }
            sqls = sqls2;
        }
    }
    
    /**
     * 记录 SQL 及返回行数
     */
    public static class SqlLarge implements Comparable<SqlLarge> {
    	
    	private String sql;
    	private long sqlRows;
    	private long executeTime;
    	private long startTime;
    	private long endTime;
		private String host;

		public SqlLarge(String sql, long sqlRows, long executeTime, long startTime, long endTime,String host) {
			super();
			this.sql = sql;
			this.sqlRows = sqlRows;
			this.executeTime = executeTime;
			this.startTime = startTime;
			this.endTime = endTime;
			this.host = host;
		}

		/** 在 ShowSQLLarge.getRow 中读取 sql，可从该调用定位这一状态的使用时机。 */
		public String getSql() {
			return sql;
		}

		/** 在 ShowSQLLarge.getRow 中读取 sqlRows，可从该调用定位这一状态的使用时机。 */
		public long getSqlRows() {
			return sqlRows;
		}

		/** 在 ShowSQLLarge.getRow 中读取 startTime，可从该调用定位这一状态的使用时机。 */
		public long getStartTime() {
			return startTime;
		}

		/** 在 ShowSQLLarge.getRow 中读取 executeTime，可从该调用定位这一状态的使用时机。 */
		public long getExecuteTime() {
			return executeTime;
		}

		public long getEndTime() {
			return endTime;
		}
		
		/**
		 * 排序或比较以 {@code para == 0 ? (o.sql.hashCode() - sql.hashCode()) :(int) (para)} 的结果决定先后。
		 * 返回零表示在本比较规则下相等。
		 */
		@Override
	    public int compareTo(SqlLarge o) {
            long para = o.sqlRows - sqlRows;
	        return para == 0 ? (o.sql.hashCode() - sql.hashCode()) :(int) (para);
	    }

	    @Override
	    public boolean equals(Object arg0) {
	        return super.equals(arg0);
	    }

	    @Override
	    public int hashCode() {
	        return super.hashCode();
	    }

		/** 在 ShowSQLLarge.execute 中读取 host，可从该调用定位这一状态的使用时机。 */
		public String getHost() {
			return host;
		}
    }
}