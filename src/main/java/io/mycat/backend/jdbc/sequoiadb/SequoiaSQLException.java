package io.mycat.backend.jdbc.sequoiadb;

import java.sql.SQLException;

/** 用 SequoiaDB 适配层专用的 SQLException 向上层传递驱动错误。 */
@SuppressWarnings("serial")
public class SequoiaSQLException extends SQLException
{

	public SequoiaSQLException(String msg)
    {
        super(msg);
    }

    public static class ErrorSQL extends SequoiaSQLException
    {

		ErrorSQL(String sql)
        {
            super(sql);
        }
    }
}
