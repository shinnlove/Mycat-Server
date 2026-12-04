package io.mycat.route.parser.druid;

import io.mycat.route.parser.druid.impl.MysqlMethodInvocationHandler;
import io.mycat.route.parser.druid.impl.OracleMethodInvocationHandler;
import io.mycat.route.parser.druid.impl.PgsqlMethodInvocationHandler;

/**
 * 从 DefaultDruidParser 的构造器 可以跟到这里的 getForMysql 调用。
 * 按不同的db生成对应的sql函数处理器
 *
 * @author zhuyiqiang
 * @version 2018/9/5
 */
public class SqlMethodInvocationHandlerFactory {
    private static MysqlMethodInvocationHandler mysql = new MysqlMethodInvocationHandler();
    private static OracleMethodInvocationHandler oracle = new OracleMethodInvocationHandler();
    private static PgsqlMethodInvocationHandler pgsql = new PgsqlMethodInvocationHandler();

    /** 在 DefaultDruidParser 的构造器 中读取 mysql，可从该调用定位这一状态的使用时机。 */
    public static MysqlMethodInvocationHandler getForMysql() {
        return mysql;
    }

    /**
     * 在 DruidParserFactory.getDruidParserForMultiDB 中读取 oracle，可从该调用定位这一状态的使用时机。
     */
    public static OracleMethodInvocationHandler getForOracle() {
        return oracle;
    }

    /**
     * 在 DruidParserFactory.getDruidParserForMultiDB 中读取 pgsql，可从该调用定位这一状态的使用时机。
     */
    public static PgsqlMethodInvocationHandler getForPgsql() {
        return pgsql;
    }
}