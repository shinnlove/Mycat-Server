package io.mycat.backend.mysql.listener;

/** 标识 SQL 从读取到结束的执行阶段，供监听器区分回调发生位置。 */
public enum SqlExecuteStage {
    READ, PARSE, ROUTE, EXECUTE, MERGE, END

}
