package io.mycat.route.parser.druid.impl;

import com.alibaba.druid.util.JdbcConstants;

/** 在通用 SELECT 解析上处理 Postgresql 方言，分页和结果集合并仍需与 RouteResultset 的语义配合。 */
public class DruidSelectPostgresqlParser extends DruidSelectParser
{


    protected String getCurentDbType()
    {
		return JdbcConstants.POSTGRESQL.name();
    }


}
