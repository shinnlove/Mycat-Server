package io.mycat.backend.mysql.nio.handler;

import java.util.ArrayList;
import java.util.List;

import com.alibaba.druid.sql.ast.expr.SQLCharExpr;

import io.mycat.backend.mysql.DataType;

/**
 * 从 DruidMycatRouteStrategy.middlerResultRoute 可以跟到这里的构造过程。
 * 查询中间结果处理器
 * @author huangyiming
 *
 * @param <T>
 */
public class MiddlerQueryResultHandler<T> implements MiddlerResultHandler<T> {

	List<SQLCharExpr> reusult = new ArrayList<>();
	DataType dataType;
	Class<T> clazz;
	private SecondHandler secondHandler;
	
	public MiddlerQueryResultHandler(SecondHandler secondHandler) {
 		this.secondHandler = secondHandler;
 		
 	  
 	}
	//确保只有一个构造函数入口
	private MiddlerQueryResultHandler(){
		
	}
	
	@Override
	public List<SQLCharExpr> getResult() {
 		return reusult;
	}
	/**
	 * 在 reusult 上执行 add，操作参数为 {@code new SQLCharExpr(t==null?null:t.toString())}。
	 */
	@Override
	public void add(T t ) {
 		reusult.add(new SQLCharExpr(t==null?null:t.toString()));
 	}	 
	 
	@Override
	public String getDataType() {
 		return dataType.name();
	}
	
	@Override
	public void secondEexcute() {
		secondHandler.doExecute(getResult());
	}
}
