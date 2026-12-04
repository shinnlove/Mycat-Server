package io.mycat.route.parser.primitive.Model;

/**
 * 从 FunctionParser.parseFunction 可以跟到这里的构造过程。
 * @author Hash Zhang
 * @version 1.0.0
 * @date 2016/7/26
 */
public class Identifier {
    private final String name;

    public Identifier(String name) {
        this.name = name;
    }

    /** 在 FunctionParser.getFields 中读取 name，可从该调用定位这一状态的使用时机。 */
    public String getName() {
        return name;
    }
}
