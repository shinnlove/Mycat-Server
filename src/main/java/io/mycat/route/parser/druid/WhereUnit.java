package io.mycat.route.parser.druid;

import java.util.ArrayList;
import java.util.List;

import com.alibaba.druid.sql.ast.SQLExpr;
import com.alibaba.druid.sql.ast.expr.SQLBinaryOpExpr;
import com.alibaba.druid.stat.TableStat.Condition;

/**
 * 暂存包含 OR 的谓词结构以及已拆出的条件组，供 AST 访问器生成多个独立路由单元。
 * Where条件单元
 * 
 * @author wang.dw
 * @date 2015-3-17 下午4:21:21
 * @version 0.1.0 
 * @copyright wonhigh.cn
 * 
 * 示例：
SELECT id,traveldate
FROM   travelrecord
WHERE  id = 1
       AND ( fee > 0
              OR days > 0
              OR ( traveldate > '2015-05-04 00:00:07.375'
                   AND ( user_id <= 2
                          OR fee = days
                          OR fee > 0 ) ) )
       AND name = 'zhangsan'
ORDER  BY traveldate DESC
LIMIT  20 
 * 
 * 
 * 
 */
public class WhereUnit {
	/**
	 * 完整的where条件
	 */
	private SQLBinaryOpExpr whereExpr;
	
	/**
	 * 还能继续再分的表达式:可能还有or关键字
	 */
	private SQLBinaryOpExpr canSplitExpr;
	
	private List<SQLExpr> splitedExprList = new ArrayList<SQLExpr>();
	
	private List<List<Condition>> conditionList = new ArrayList<List<Condition>>();
	
	/**
	 * whereExpr并不是一个where的全部，有部分条件在outConditions
	 */
	private List<Condition> outConditions = new ArrayList<Condition>();

	/**
	 * 按照or拆分后的条件片段中可能还有or语句，这样的片段实际上是嵌套的or语句，将其作为内层子whereUnit，不管嵌套多少层，循环处理
	 */
	private List<WhereUnit> subWhereUnits = new ArrayList<WhereUnit>();
	
	private boolean finishedParse = false;
	
	/**
	 * 在 MycatSchemaStatVisitor.mergeOneWhereUnit 中读取 outConditions，可从该调用定位这一状态的使用时机。
	 */
	public List<Condition> getOutConditions() {
		return outConditions;
	}

	public void addOutConditions(List<Condition> outConditions) {
		this.outConditions.addAll(outConditions);
	}
	
	/**
	 * 在 MycatSchemaStatVisitor.splitUntilNoOr 中读取 finishedParse，可从该调用定位这一状态的使用时机。
	 */
	public boolean isFinishedParse() {
		return finishedParse;
	}

	/**
	 * MycatSchemaStatVisitor.buildWhereUnits 会在此写入 finishedParse，随后按当前对象的生命周期保存。
	 */
	public void setFinishedParse(boolean finishedParse) {
		this.finishedParse = finishedParse;
	}

	public WhereUnit() {
	}
	
	public WhereUnit(SQLBinaryOpExpr whereExpr) {
		this.whereExpr = whereExpr;
		this.canSplitExpr = whereExpr;
	}

	public SQLBinaryOpExpr getWhereExpr() {
		return whereExpr;
	}

	public void setWhereExpr(SQLBinaryOpExpr whereExpr) {
		this.whereExpr = whereExpr;
	}

	/**
	 * 在 MycatSchemaStatVisitor.splitUntilNoOr 中读取 canSplitExpr，可从该调用定位这一状态的使用时机。
	 */
	public SQLBinaryOpExpr getCanSplitExpr() {
		return canSplitExpr;
	}

	/**
	 * MycatSchemaStatVisitor.splitUntilNoOr 会在此写入 canSplitExpr，随后按当前对象的生命周期保存。
	 */
	public void setCanSplitExpr(SQLBinaryOpExpr canSplitExpr) {
		this.canSplitExpr = canSplitExpr;
	}

	/**
	 * 在 MycatSchemaStatVisitor.loopFindSubWhereUnit 中读取 splitedExprList，可从该调用定位这一状态的使用时机。
	 */
	public List<SQLExpr> getSplitedExprList() {
		return splitedExprList;
	}

	public void addSplitedExpr(SQLExpr splitedExpr) {
		this.splitedExprList.add(splitedExpr);
	}

	/**
	 * 在 MycatSchemaStatVisitor.mergeOneWhereUnit 中读取 conditionList，可从该调用定位这一状态的使用时机。
	 */
	public List<List<Condition>> getConditionList() {
		return conditionList;
	}

	/**
	 * MycatSchemaStatVisitor.mergeOneWhereUnit 会在此写入 conditionList，随后按当前对象的生命周期保存。
	 */
	public void setConditionList(List<List<Condition>> conditionList) {
		this.conditionList = conditionList;
	}
	
	public void addSubWhereUnit(WhereUnit whereUnit) {
		this.subWhereUnits.add(whereUnit);
	}
	
	/**
	 * 在 MycatSchemaStatVisitor.loopFindSubWhereUnit 中读取 subWhereUnits，可从该调用定位这一状态的使用时机。
	 */
	public List<WhereUnit> getSubWhereUnit() {
		return this.subWhereUnits;
	}
}
