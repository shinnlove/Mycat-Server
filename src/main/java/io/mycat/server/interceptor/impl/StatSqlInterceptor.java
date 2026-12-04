package io.mycat.server.interceptor.impl;

import io.mycat.server.interceptor.SQLInterceptor;

public class StatSqlInterceptor implements SQLInterceptor {

	/** 后续调用可在 DefaultSqlInterceptor.processEscape 中继续追踪。 */
	@Override
	public String interceptSQL(String sql, int sqlType) {
		// TODO Auto-generated method stub
		final int atype = sqlType;
        final String sqls = DefaultSqlInterceptor.processEscape(sql);
        return sql;
	}

}
