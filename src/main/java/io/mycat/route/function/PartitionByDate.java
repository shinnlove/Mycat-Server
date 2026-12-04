package io.mycat.route.function;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.*;

import org.slf4j.Logger; import org.slf4j.LoggerFactory;

import io.mycat.config.model.rule.RuleAlgorithm;

/**
 * 按起始日期与分段天数计算位置，可配置结束日期影响循环分片，区间查询需覆盖涉及的时间段。
 * 例子 按日期列分区  格式 between操作解析的范例
 *
 * @author lxy
 * @author Sean xiaoyouyy
 */
public class PartitionByDate extends AbstractPartitionAlgorithm implements RuleAlgorithm {
	private static final Logger LOGGER = LoggerFactory.getLogger(PartitionByDate.class);

	private String sBeginDate;
	private String sEndDate;
	private String sPartionDay;
	private String dateFormat;

	private long beginDate;
	private long partionTime;
	private long endDate;
	private int nCount;

	private ThreadLocal<SimpleDateFormat> formatter;

	private static final long oneDay = 86400000;
	//支持自然日分区属性
	private String sNaturalDay;
	//是否自然日分区
	private boolean bNaturalDay;
	//自然日差额最少是28天
	private static final int naturalLimitDay =28;
	//开启自然日模式
	private static final String  naturalDayOpen ="1";

	private String oldsPartionDay;
	/** 读取起始、结束日期与每段天数等设置，构造供点查与范围路由重用的日期边界。 */
	@Override
	public void init() {
		try {
			//Support  Natural Day
			if(naturalDayOpen.equals(sNaturalDay)){
				bNaturalDay =true;
				oldsPartionDay=sPartionDay;
				sPartionDay="1";
			}
			if(sBeginDate!=null&&!sBeginDate.equals("")) {
				partionTime = Integer.parseInt(sPartionDay) * oneDay;
				beginDate = new SimpleDateFormat(dateFormat).parse(sBeginDate).getTime();
			}
			if(sEndDate!=null&&!sEndDate.equals("")&&beginDate>0){
				endDate = new SimpleDateFormat(dateFormat).parse(sEndDate).getTime();
				nCount = (int) ((endDate - beginDate) / partionTime) + 1;
				if(bNaturalDay&&nCount<naturalLimitDay){
					bNaturalDay =false;
					partionTime = Integer.parseInt(oldsPartionDay) * oneDay;
					nCount = (int) ((endDate - beginDate) / partionTime) + 1;
				}
			}
			formatter = new ThreadLocal<SimpleDateFormat>() {
				/** 每次调用都构造新的 SimpleDateFormat，返回对象的生命周期由接收方管理。 */
				@Override
				protected SimpleDateFormat initialValue() {
					return new SimpleDateFormat(dateFormat);
				}
			};
		} catch (ParseException e) {
			throw new java.lang.IllegalArgumentException(e);
		}
	}

	/**
	 * 点查从此进入。
	 * 按起始日期与分段天数计算位置，可配置结束日期影响循环分片，区间查询需覆盖涉及的时间段。
	 * 返回的位置由绑定此函数的表解释。
	 */
	@Override
	public Integer calculate(String columnValue)  {
		try {
			int targetPartition ;
			if(bNaturalDay){
				Calendar curTime = Calendar.getInstance();
				curTime.setTime(formatter.get().parse(columnValue));
				targetPartition = curTime.get(Calendar.DAY_OF_MONTH);
				return  targetPartition-1;
			}
			long targetTime = formatter.get().parse(columnValue).getTime();
			targetPartition = (int) ((targetTime - beginDate) / partionTime);
			if(targetTime>endDate && nCount!=0) {
				targetPartition = targetPartition % nCount;
			}
			return targetPartition;

		} catch (ParseException e) {
			throw new IllegalArgumentException(new StringBuilder().append("columnValue:").append(columnValue).append(" Please check if the format satisfied.").toString(),e);
		}
	}

	/** 后续调用可在 PartitionByDate.calculate 中继续追踪。 */
	@Override
	public Integer[] calculateRange(String beginValue, String endValue)  {
		SimpleDateFormat format = new SimpleDateFormat(this.dateFormat);
		try {
			Date beginDate = format.parse(beginValue);
			Date endDate = format.parse(endValue);
			Calendar cal = Calendar.getInstance();
			List<Integer> list = new ArrayList<Integer>();
			while(beginDate.getTime() <= endDate.getTime()){
				Integer nodeValue = this.calculate(format.format(beginDate));
				if(Collections.frequency(list, nodeValue) < 1) list.add(nodeValue);
				cal.setTime(beginDate);
				cal.add(Calendar.DATE, 1);
				beginDate = cal.getTime();
			}

			Integer[] nodeArray = new Integer[list.size()];
			for (int i=0;i<list.size();i++) {
				nodeArray[i] = list.get(i);
			}

			return nodeArray;
		} catch (ParseException e) {
			LOGGER.error("error",e);
			return new Integer[0];
		}
	}

	/** 将 {@code count > 0 ? count : -1} 作为本算法能报告的分区数量，供装配阶段与表配置的可用位置比较。 */
	@Override
	public int getPartitionNum() {
		int count = this.nCount;
		return count > 0 ? count : -1;
	}

	/** 更新日期分片用作计算原点的起始日期。 */
	public void setsBeginDate(String sBeginDate) {
		this.sBeginDate = sBeginDate;
	}

	public void setsPartionDay(String sPartionDay) {
		this.sPartionDay = sPartionDay;
	}

	/** 更新解析分片键时采用的日期文本格式。 */
	public void setDateFormat(String dateFormat) {
		this.dateFormat = dateFormat;
	}
	/** 读取用于约束日期分片范围的结束日期。 */
	public String getsEndDate() {
		return this.sEndDate;
	}
	/** 更新用于约束日期分片范围的结束日期。 */
	public void setsEndDate(String sEndDate) {
		this.sEndDate = sEndDate;
	}

	public String getsNaturalDay() {
		return sNaturalDay;
	}

	public void setsNaturalDay(String sNaturalDay) {
		this.sNaturalDay = sNaturalDay;
	}
}