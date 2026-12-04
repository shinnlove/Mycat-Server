package io.mycat.route.impl.middlerResultStrategy;

import java.util.List;

import com.alibaba.druid.sql.ast.SQLObject;
import com.alibaba.druid.sql.ast.SQLStatement;
import com.alibaba.druid.sql.ast.statement.SQLSelect;

/** 从 DruidMycatRouteStrategy.buildSql 可以跟到这里的 dohandler 调用。 */
public interface RouteMiddlerReaultHandler {
	
	/**
	 * 处理中间结果
	 * @param statement
	 * @param sqlselect
	 * @param param
	 * @return
	 */
	String dohandler(SQLStatement statement,SQLSelect sqlselect,SQLObject parent,List param);

}
