package io.mycat.server.interceptor;
/**
 * 从 AbstractRouteStrategy.route 可以跟到这里的 interceptSQL 调用。
 * used for interceptor sql before execute ,can modify sql befor execute
 * @author wuzhih
 *
 */
public interface SQLInterceptor {

	/**
	 * return new sql to handler,ca't modify sql's type 
	 * @param sql
	 * @param sqlType
	 * @return new sql
	 */
	String interceptSQL(String sql ,int sqlType);
}
