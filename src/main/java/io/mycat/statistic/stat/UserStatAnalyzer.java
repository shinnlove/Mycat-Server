package io.mycat.statistic.stat;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.ExecutionException;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import io.mycat.server.parser.ServerParse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 从 ShowSqlResultSet.execute 可以跟到这里的 getInstance 调用。
 * 按访问用户 计算SQL的运行状态
 * 
 * @author Ben
 *
 */
public class UserStatAnalyzer implements QueryResultListener {
	
	private Cache<String, UserStat> userStatMap = CacheBuilder.newBuilder().maximumSize(8192).build();
	
    private final static UserStatAnalyzer instance  = new UserStatAnalyzer();

	private static final Logger LOGGER = LoggerFactory.getLogger(UserStatAnalyzer.class);

    private UserStatAnalyzer() {
    }
    
    /** 在 ShowSqlResultSet.execute 中读取 instance，可从该调用定位这一状态的使用时机。 */
    public static UserStatAnalyzer getInstance() {
        return instance;
    }  
	
	/** 把本次操作得到的数据封装为新的 UserStat 返回给调用方。 */
	@Override
	public void onQueryResult(QueryResult query) {		
		switch( query.getSqlType() ) {
    	case ServerParse.SELECT:		
    	case ServerParse.UPDATE:			
    	case ServerParse.INSERT:		
    	case ServerParse.DELETE:
    	case ServerParse.REPLACE:
			String host = query.getHost();
			if (host==null){
				host = "";
			}

        String schema = query.getSchema();
    		String user = query.getUser();
    		int sqlType = query.getSqlType();
    		String sql = query.getSql();
    		long sqlRows = query.getSqlRows();
    		long netInBytes = query.getNetInBytes();
    		long netOutBytes = query.getNetOutBytes();
    		long startTime = query.getStartTime();
    		long endTime = query.getEndTime();
    		int resultSetSize=query.getResultSize();
    		try {
				UserStat userStat = userStatMap.get(user, new Callable<UserStat>() {
					/** 每次调用都构造新的 UserStat，返回对象的生命周期由接收方管理。 */
					@Override
					public UserStat call() throws Exception {
						return new UserStat(user);
					}
				});
				userStat.update(schema,sqlType, sql, sqlRows, netInBytes, netOutBytes, startTime, endTime, resultSetSize, host);
			}catch (ExecutionException e){
				LOGGER.error("new UserStat occurs error",e);
			}
      break;
		}
	}
	
	public Map<String, UserStat> getUserStatMap() {
		return userStatMap.asMap();
	}

}
