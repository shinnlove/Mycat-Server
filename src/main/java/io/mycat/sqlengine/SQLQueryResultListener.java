package io.mycat.sqlengine;


/** 从 MultiRowSQLQueryResultHandler.finished 可以跟到这里的 onResult 调用。 */
public interface SQLQueryResultListener<T> {

	public void onResult(T result);

}
