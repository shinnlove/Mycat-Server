package io.mycat.backend.jdbc.mongodb;

import java.sql.SQLException;

/** 用 MongoDB 适配层专用的 SQLException 向上层传递驱动错误。 */
@SuppressWarnings("serial")
public class MongoSQLException extends SQLException
{

	public MongoSQLException(String msg)
    {
        super(msg);
    }

    public static class ErrorSQL extends MongoSQLException
    {

		ErrorSQL(String sql)
        {
            super(sql);
        }
    }
}
