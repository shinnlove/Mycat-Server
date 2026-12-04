package io.mycat.route.impl.middlerResultStrategy;

import java.util.List;

import com.alibaba.druid.sql.ast.SQLExpr;
import com.alibaba.druid.sql.ast.SQLExprImpl;
import com.alibaba.druid.sql.ast.SQLObject;
import com.alibaba.druid.sql.ast.SQLStatement;
import com.alibaba.druid.sql.ast.expr.SQLBinaryOpExpr;
import com.alibaba.druid.sql.ast.expr.SQLBinaryOperator;
import com.alibaba.druid.sql.ast.expr.SQLNullExpr;
import com.alibaba.druid.sql.ast.expr.SQLValuableExpr;
import com.alibaba.druid.sql.ast.statement.SQLSelect;

/**
 * 为 SQLAll 表达式处理已完成的子查询，将中间值重新写入外层 SQL 表达式再继续路由。
 * 对于 = 
	select * from test where id = all (select id from mytab where xxx)   --->
	改写后 sql为   all: select * from test where id = val1 and id = val2 …
 * @author lyj
 *
 */
public class SQLAllResultHandler implements RouteMiddlerReaultHandler{

	/** 把 ALL 子查询的中间值放回比较表达式。遍历收集值后重建可执行条件。 */
	@Override
	public String dohandler(SQLStatement statement, SQLSelect sqlselect, SQLObject parent, List param) {
		if(parent.getParent() instanceof SQLBinaryOpExpr){
			
			SQLExprImpl inlistExpr = null;
			if(null==param||param.isEmpty()){
				inlistExpr = new SQLNullExpr();
				SQLBinaryOpExpr xp = (SQLBinaryOpExpr)parent.getParent();
				xp.setOperator(SQLBinaryOperator.Is);
				if(xp.getRight().equals(parent)){
					xp.setRight(inlistExpr);
				}else if(xp.getLeft().equals(parent)){
					xp.setLeft(inlistExpr);
				}
			}else{
				int len = param.size();
				
				SQLBinaryOpExpr xp = (SQLBinaryOpExpr)parent.getParent();
				SQLExpr left = null;
				if(xp.getRight().equals(parent)){
					left = xp.getLeft();
				}else if(xp.getLeft().equals(parent)){
					left = xp.getRight();
				}
								
				SQLBinaryOpExpr p = xp;
				for(int i=0;i<len;i++){
					if(i<(len-1)){
						
						SQLBinaryOpExpr rightop = new SQLBinaryOpExpr();
						rightop.setOperator(SQLBinaryOperator.Equality);
						SQLValuableExpr expr = (SQLValuableExpr) param.get(i);
						rightop.setRight(expr);
						rightop.setParent(p);
						rightop.setLeft(left);
						p.setRight(rightop);
						p.setOperator(SQLBinaryOperator.BooleanAnd);
						
						SQLBinaryOpExpr lefeop = new SQLBinaryOpExpr();
						lefeop.setParent(p);
						lefeop.setOperator(SQLBinaryOperator.Equality);
						p.setLeft(lefeop);
						p = (SQLBinaryOpExpr) p.getLeft();
					}else{
						p.setLeft(left);
						p.setOperator(SQLBinaryOperator.Equality);
						SQLValuableExpr expr = (SQLValuableExpr) param.get(i);
						p.setRight(expr);
					}
				}
			}
		}
		return statement.toString();
	}

}
