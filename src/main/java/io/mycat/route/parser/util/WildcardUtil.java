package io.mycat.route.parser.util;

/** 从 DruidSelectParser.repairExpr 可以跟到这里的 wildcard 调用。 */
public class WildcardUtil {
  
  /** 在 DruidSelectParser.repairExpr 中可查到这里的实参和返回后的处理。 */
  public static String wildcard(String name) {
    if (name.startsWith("`")) {
      name = name.replaceAll("`", "");
    } else if (name.startsWith("\"")) {
      name = name.replaceAll("\"", "");
    } else if (name.startsWith("'")) {
      name = name.replaceAll("'", "");
    }
    return name;
  }

  /** 后续调用可在 WildcardUtil.wildcard 中继续追踪。 */
  public static void wildcards(String[] names) {
    for (int i = 0; i < names.length; i++) {
      names[i] = wildcard(names[i]);
    }
  }
}
