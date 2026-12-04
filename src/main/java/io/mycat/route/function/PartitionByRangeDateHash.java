package io.mycat.route.function;

import com.google.common.hash.Hashing;

import io.mycat.config.model.rule.RuleAlgorithm;

import org.slf4j.Logger; import org.slf4j.LoggerFactory;

import java.text.ParseException;
import java.text.SimpleDateFormat;

import java.util.TimeZone;

/**
 * 按与起始日期相隔的时间划组，再在组内对时间戳做一致性哈希。一个时间组可以对应多个节点，范围查询使用整组的候选边界。
 * 先根据日期分组，再根据时间hash使得短期内数据分布的更均匀
 * 优点可以避免扩容时的数据迁移，又可以一定程度上避免范围分片的热点问题
 * 要求日期格式尽量精确些，不然达不到局部均匀的目的
 *
 *
 */
public class PartitionByRangeDateHash extends AbstractPartitionAlgorithm implements RuleAlgorithm
{
    private static final Logger LOGGER = LoggerFactory
            .getLogger(PartitionByRangeDateHash.class);

    private String sBeginDate;
    private String sPartionDay;
    private String dateFormat;

    private long beginDate;
    private long partionTime;

    private static final long oneDay = 86400000;
    private static final TimeZone UTC = TimeZone.getTimeZone("UTC");

    private String groupPartionSize;
    private int intGroupPartionSize;

    private ThreadLocal<SimpleDateFormat> formatter;

    /**
     * 检测到 {@code intGroupPartionSize <= 0} 时抛出 RuntimeException，该输入不会沿当前分支继续处理。
     */
    @Override
    public void init()
    {
        try
        {
            SimpleDateFormat sdfInit = new SimpleDateFormat(dateFormat);
            sdfInit.setTimeZone(UTC);
            beginDate = sdfInit.parse(sBeginDate).getTime();
            intGroupPartionSize = Integer.parseInt(groupPartionSize);
            formatter = new ThreadLocal<SimpleDateFormat>() {
                @Override
                protected SimpleDateFormat initialValue() {
                    SimpleDateFormat sdf = new SimpleDateFormat(dateFormat);
                    sdf.setTimeZone(UTC); 
                    return sdf;
                }
            };
            if (intGroupPartionSize <= 0)
            {
                throw new RuntimeException("groupPartionSize must >0,but cur is " + intGroupPartionSize);
            }
        } catch (ParseException e)
        {
            throw new IllegalArgumentException(e);
        }
        partionTime = Integer.parseInt(sPartionDay) * oneDay;
    }

    /** 点查从此进入。按与起始日期相隔的时间划组，再在组内对时间戳做一致性哈希。返回的位置由绑定此函数的表解释。 */
    @Override
    public Integer calculate(String columnValue)  {
        try
        {
            long targetTime = formatter.get().parse(
                    columnValue).getTime();
            int targetPartition = (int) ((targetTime - beginDate) / partionTime);
            int innerIndex =  Hashing.consistentHash(targetTime,intGroupPartionSize);
            return targetPartition * intGroupPartionSize + innerIndex;

        } catch (ParseException e)
        {
            throw new IllegalArgumentException(new StringBuilder().append("columnValue:").append(columnValue).append(" Please check if the format satisfied.").toString(),e);
        }
    }

    public Integer calculateStart(String columnValue)
    {
        try
        {
            long targetTime = formatter.get().parse(columnValue).getTime();
            int targetPartition = (int) ((targetTime - beginDate) / partionTime);
            return targetPartition * intGroupPartionSize;

        } catch (ParseException e)
        {
            throw new IllegalArgumentException(e);

        }
    }

    public Integer calculateEnd(String columnValue)
    {
        try
        {
            long targetTime = formatter.get().parse(columnValue).getTime();
            int targetPartition = (int) ((targetTime - beginDate) / partionTime);
            return (targetPartition+1) * intGroupPartionSize  - 1;

        } catch (ParseException e)
        {
            throw new IllegalArgumentException(e);

        }
    }

    /** 以起始日期所在组的首下标和结束日期所在组的末下标取闭区间。点查的组内哈希位置不能用作区间的边界。 */
    @Override
    public Integer[] calculateRange(String beginValue, String endValue)
    {
        Integer begin = 0, end = 0;
        begin = calculateStart(beginValue);
        end = calculateEnd(endValue);

        if (begin == null || end == null)
        {
            return new Integer[0];
        }

        if (end >= begin)
        {
            int len = end - begin + 1;
            Integer[] re = new Integer[len];

            for (int i = 0; i < len; i++)
            {
                re[i] = begin + i;
            }

            return re;
        } else
        {
            return null;
        }
    }

    public long getBeginDate()
    {
        return beginDate;
    }

    /** 更新日期分片用作计算原点的起始日期。 */
    public void setsBeginDate(String sBeginDate)
    {
        this.sBeginDate = sBeginDate;
    }

    public void setsPartionDay(String sPartionDay)
    {
        this.sPartionDay = sPartionDay;
    }

    /** 更新解析分片键时采用的日期文本格式。 */
    public void setDateFormat(String dateFormat)
    {
        this.dateFormat = dateFormat;
    }

    /** 读取日期组内部的哈希分区数。 */
    public String getGroupPartionSize()
    {
        return groupPartionSize;
    }

    /** 更新日期组内部的哈希分区数。 */
    public void setGroupPartionSize(String groupPartionSize)
    {
        this.groupPartionSize = groupPartionSize;
    }
}
