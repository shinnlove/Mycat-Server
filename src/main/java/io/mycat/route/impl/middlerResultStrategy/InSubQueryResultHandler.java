package io.mycat.route.impl.middlerResultStrategy;

import java.util.List;

import com.alibaba.druid.sql.ast.SQLExprImpl;
import com.alibaba.druid.sql.ast.SQLObject;
import com.alibaba.druid.sql.ast.SQLStatement;
import com.alibaba.druid.sql.ast.expr.SQLBinaryOpExpr;
import com.alibaba.druid.sql.ast.expr.SQLInListExpr;
import com.alibaba.druid.sql.ast.expr.SQLInSubQueryExpr;
import com.alibaba.druid.sql.ast.expr.SQLNullExpr;
import com.alibaba.druid.sql.ast.statement.SQLSelect;
import com.alibaba.druid.sql.dialect.mysql.ast.statement.MySqlSelectQueryBlock;


/** 为 InSubQuery 表达式处理已完成的子查询，将中间值重新写入外层 SQL 表达式再继续路由。 */
public class InSubQueryResultHandler implements RouteMiddlerReaultHandler {
	
	/** 将子查询返回值展开成 IN 的候选列表，外层语句随后可按具体值重新计算分片。 */
	@Override
	public String dohandler(SQLStatement statement,SQLSelect sqlselect,SQLObject parent,List param) {
		SQLExprImpl inlistExpr = null;
		if(null==param||param.isEmpty()){
			inlistExpr = new SQLNullExpr();
		}else{
			inlistExpr = new SQLInListExpr();
			((SQLInListExpr)inlistExpr).setTargetList(param);
			((SQLInListExpr)inlistExpr).setExpr(((SQLInSubQueryExpr)parent).getExpr());
			((SQLInListExpr)inlistExpr).setNot(((SQLInSubQueryExpr)parent).isNot());
			((SQLInListExpr)inlistExpr).setParent(sqlselect.getParent());
		}
		if(parent.getParent() instanceof MySqlSelectQueryBlock){
			((MySqlSelectQueryBlock)parent.getParent()).setWhere(inlistExpr);
		}else if(parent.getParent() instanceof SQLBinaryOpExpr){
			SQLBinaryOpExpr pp = ((SQLBinaryOpExpr)parent.getParent());
			if(pp.getLeft().equals(parent)){
				pp.setLeft(inlistExpr);
			}else if(pp.getRight().equals(parent)){
				pp.setRight(inlistExpr);
			}
		}
		return statement.toString();
	}

}
