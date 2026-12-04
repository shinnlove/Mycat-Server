package io.mycat.statistic.stat;

import java.util.concurrent.ConcurrentHashMap;

import com.alibaba.druid.DbType;
import com.alibaba.druid.sql.visitor.ParameterizedOutputVisitorUtils;

/**
 * 从 UserStat.update 可以跟到这里的 addSql 调用。
 * 大结果集 SQL
 *
 */
public class SqlResultSizeRecorder {
	
	private ConcurrentHashMap<String, SqlResultSet> sqlResultSetMap = new ConcurrentHashMap<String, SqlResultSet>();	
	

	
	/** 调用现场见 UserStat.update，可从那里追踪本次操作所处的流程。 */
	public void addSql(String sql,int resultSetSize ){
		SqlResultSet sqlResultSet;
		SqlParser sqlParserHigh = new SqlParser();
		sql=sqlParserHigh.mergeSql(sql);
		if(this.sqlResultSetMap.containsKey(sql)){
		    sqlResultSet =this.sqlResultSetMap.get(sql);
			sqlResultSet.count();
			sqlResultSet.setSql(sql);
			//System.out.println(sql);
			sqlResultSet.setResultSetSize(resultSetSize);
		}else{
		sqlResultSet = new SqlResultSet();
		sqlResultSet.setResultSetSize(resultSetSize);
		sqlResultSet.setSql(sql);
        this.sqlResultSetMap.put(sql, sqlResultSet);     
		}
	}		

	
	/**
	 * 获取 SQL 大结果集记录
	 */
	public ConcurrentHashMap<String, SqlResultSet>  getSqlResultSet() {
		
        return sqlResultSetMap;
	}	
	
	
	public void clearSqlResultSet() {		
		sqlResultSetMap.clear();
	}
	
   class SqlParser {
		
		public String fixSql(String sql) {
			if ( sql != null)
				return sql.replace("\n", " ");
			return sql;
	    }
		
		/** 后续调用可在 SqlResultSizeRecorder.fixSql 中继续追踪。 */
		public String mergeSql(String sql) {
			
			String newSql = ParameterizedOutputVisitorUtils.parameterize(sql, DbType.mysql);
			return fixSql( newSql );
	    }

	}
	
}