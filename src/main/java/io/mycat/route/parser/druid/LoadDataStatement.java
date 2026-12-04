package io.mycat.route.parser.druid;

import com.alibaba.druid.sql.dialect.mysql.ast.statement.MySqlLoadDataInFileStatement;


public class LoadDataStatement extends MySqlLoadDataInFileStatement
{

    /** 完成上述计算后以 {@code out.toString()} 作为此路径的返回值。 */
    public String toString()
    {
        StringBuilder out = new StringBuilder();
        this.accept(new LoadDataOutputVisitor(out));

        return out.toString();
    }
}
