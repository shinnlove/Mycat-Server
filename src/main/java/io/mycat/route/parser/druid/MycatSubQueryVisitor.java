package io.mycat.route.parser.druid;

import com.alibaba.druid.sql.ast.expr.SQLBinaryOpExpr;
import com.alibaba.druid.sql.dialect.mysql.visitor.MySqlSchemaStatVisitor;

/**
 * 从 MycatSchemaStatVisitor.setSubQueryRelationOrFlag 可以跟到这里的 isRelationOr 调用。
 * 子查询访问器
 */
public class MycatSubQueryVisitor extends MySqlSchemaStatVisitor{
	
	private boolean relationOr;
	
	/** 访问 SQLBinaryOpExpr 时继续遍历其子节点，以免重复收集或遗漏条件。 */
	@Override
	public boolean visit(SQLBinaryOpExpr x) {

		switch (x.getOperator()) {
	            case Equality:
	            case LessThanOrEqualOrGreaterThan:
	            case GreaterThan:
	            case GreaterThanOrEqual:
	            case LessThan:
	            case LessThanOrEqual:
	            case NotLessThan:
	            case LessThanOrGreater:
   			 	case NotEqual:
   			 	case NotGreaterThan:	            	
	                break;
	            case BooleanOr:
	            	relationOr = true;
	            	break;
	            case Like:
	            case NotLike:
	            default:
	                break;
	        }
	        return true;
	}

	/**
	 * 在 MycatSchemaStatVisitor.setSubQueryRelationOrFlag 中读取 relationOr，可从该调用定位这一状态的使用时机。
	 */
	public boolean isRelationOr() {
		return relationOr;
	}
	
	
}
