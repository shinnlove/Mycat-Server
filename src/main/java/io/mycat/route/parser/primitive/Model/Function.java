package io.mycat.route.parser.primitive.Model;

import java.util.LinkedList;
import java.util.List;

/**
 * 从 FunctionParser.parseFunction 可以跟到这里的构造过程。
 * @author Hash Zhang
 * @version 1.0.0
 * @date 2016/7/26
 */
public class Function extends Identifier {
    private final List<Identifier> arguments;

    public Function(String name) {
        super(name);
        this.arguments = new LinkedList<>();
    }

    /** 在 FunctionParser.parseFunction 中读取 arguments，可从该调用定位这一状态的使用时机。 */
    public List<Identifier> getArguments() {
        return arguments;
    }
}
