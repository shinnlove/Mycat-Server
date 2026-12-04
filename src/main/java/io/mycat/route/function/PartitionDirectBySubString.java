package io.mycat.route.function;

import io.mycat.config.model.rule.RuleAlgorithm;

/**
 * 截取指定长度的键片段并解析为节点序号，适用于键格式本身包含分片编码的业务。
 * 直接根据字符子串（必须是数字）计算分区号（由应用传递参数，显式指定分区号）。
 * <function name="sub" class="org.opencloudb.route.function.PartitionDirectBySubString">
 * <property name="startIndex">9</property> <!-- zero-based -->
 * <property name="size">2</property>
 * <property name="partitionCount">8</property>
 * <property name="defaultPartition">0</property>
 * </function>
 */
public class PartitionDirectBySubString extends AbstractPartitionAlgorithm implements RuleAlgorithm {
    // 字符子串起始索引（zero-based)
    private int startIndex;
    // 字串长度
    private int size;
    // 分区数量
    private int partitionCount;
    // 默认分区（在分区数量定义时，字串标示的分区编号不在分区数量内时，使用默认分区）
    private int defaultPartition;

    public void setStartIndex(String str) {
        startIndex = Integer.parseInt(str);
    }

    public void setSize(String str) {
        size = Integer.parseInt(str);
    }

    /** 更新分片算法配置的分段个数。 */
    public void setPartitionCount(String partitionCount) {
        this.partitionCount = Integer.parseInt(partitionCount);
    }

    public void setDefaultPartition(String defaultPartition) {
        this.defaultPartition = Integer.parseInt(defaultPartition);
    }

    @Override
    public void init() {

    }

    /** 点查从此进入。截取指定长度的键片段并解析为节点序号，适用于键格式本身包含分片编码的业务。返回的位置由绑定此函数的表解释。 */
    @Override
    public Integer calculate(String columnValue) {
        String partitionSubString = columnValue.substring(startIndex, startIndex + size);
        int partition = Integer.parseInt(partitionSubString, 10);
        return partitionCount > 0 && partition >= partitionCount
                ? defaultPartition : partition;
    }

	/** 将 {@code nPartition} 作为本算法能报告的分区数量，供装配阶段与表配置的可用位置比较。 */
	@Override
	public int getPartitionNum() {
		int nPartition = this.partitionCount;
		return nPartition;
	}
	
}
