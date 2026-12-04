package io.mycat.util.dataMigrator;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicLong;

import com.alibaba.druid.util.JdbcUtils;

import io.mycat.route.function.AbstractPartitionAlgorithm;


/**
 * 从 ConfigComparer.loadMigratorTable 可以跟到这里的构造过程。
 * 表迁移信息，包括:
 * 表名、迁移前后的数据节点、表数据量、迁移前后数据分布对比
 * @author haonan108
 *
 */

public class TableMigrateInfo {

	private String schemaName;
	private String tableName;
	private List<DataNode> oldDataNodes;
	private List<DataNode> newDataNodes;
	private AtomicLong size = new AtomicLong();
	
	private List<DataNodeMigrateInfo> dataNodesDetail = new ArrayList<>();//节点间数据迁移详细信息
	
	private AbstractPartitionAlgorithm newRuleAlgorithm;
	private String column;
	
	private boolean isExpantion; //true:扩容 false：缩容
	
	private volatile boolean isError; 
	
    private StringBuffer errMessage = new StringBuffer();
    
    private String tableStructure = ""; //记录建表信息，迁移后的节点表不存在的话自动建表
    
    private Map<String,String> dnMigrateSize;
	
	/**
	 * 构造时保留 schemaName、tableName、oldDataNodes、newDataNodes、newRuleAlgorithm，这些值随同一实例传给后续操作。
	 */
	public TableMigrateInfo(String schemaName, String tableName, List<DataNode> oldDataNodes,
			List<DataNode> newDataNodes, AbstractPartitionAlgorithm newRuleAlgorithm, String column) {
		super();
		this.schemaName = schemaName;
		this.tableName = tableName;
		this.oldDataNodes = oldDataNodes;
		this.newDataNodes = newDataNodes;
		this.newRuleAlgorithm = newRuleAlgorithm;
		this.column = column;
		if(newDataNodes.size()>oldDataNodes.size()){
			isExpantion = true;
		}else{
			isExpantion = false;
		}
		dnMigrateSize = new TreeMap<>(new Comparator<String>() {
			/** 排序或比较以 {@code o1.compareTo(o2)} 的结果决定先后。返回零表示在本比较规则下相等。 */
			@Override
			public int compare(String o1, String o2) {
				return o1.compareTo(o2);
			}
		});
	}
	
	//读取表结构
	public  void setTableStructure() throws SQLException{
		DataNode dn = this.getOldDataNodes().get(0);
		Connection con = null;
		try {
			con = DataMigratorUtil.getMysqlConnection(dn);
			List<Map<String, Object>> list = DataMigratorUtil.executeQuery(con, "show create table "+tableName);
			Map<String, Object> m  = list.get(0);
			String str = m.get("Create Table").toString();
			str = str.replaceAll("CREATE TABLE", "Create Table if not exists");
			setTableStructure(str);
		} catch (SQLException e) {
			throw e;
		}finally {
			JdbcUtils.close(con);
		}
	}
	
	//缩容后，找出被移除的节点
	public List<DataNode> getRemovedDataNodes(){
		List<DataNode> list = new ArrayList<>();
		list.addAll(oldDataNodes);
		list.removeAll(newDataNodes);
		return list;
	}
	
	//扩容后，找出除旧节点以外新增加的节点
	public List<DataNode> getNewAddDataNodes(){
		List<DataNode> list = new ArrayList<>();
		list.addAll(newDataNodes);
		list.removeAll(oldDataNodes);
		return list;
	}
	
	//对新增的节点创建表：create table if not exists 
	public void createTableToNewDataNodes() throws SQLException{
		if(this.isExpantion){
			List<DataNode> newDataNodes = getNewAddDataNodes();
			for(DataNode dn:newDataNodes){
				DataMigratorUtil.createTable(dn, this.tableStructure);
			}
		}
	}
	
	//打印迁移信息
	@SuppressWarnings({ "unchecked", "rawtypes" })
	public void printMigrateInfo(){
		Map<String,String> map = new LinkedHashMap();
		map.put("tableSize", size.get()+"");
		map.put("migrate before", oldDataNodes.toString());
		map.put("migrate after", newDataNodes.toString());
		map.put("rule function", newRuleAlgorithm.getClass().getSimpleName());
		String title = getSchemaAndTableName()+" migrate info";
		System.out.println(DataMigratorUtil.printMigrateInfo(title, map, "="));
	}
	
	/** 后续调用可在 DataMigratorUtil.printMigrateInfo 中继续追踪。 */
	public void printMigrateSchedule(){
		String title = getSchemaAndTableName()+" migrate schedule";
		System.out.println(DataMigratorUtil.printMigrateInfo(title, dnMigrateSize, "->"));
	}
	
	/**
	 * 是否为扩容，true：扩容，false：缩容
	 * @return
	 */
	public boolean isExpantion(){
		return isExpantion;
	}

	/** 在 DataMigrator.migrateData 中读取 dataNodesDetail，可从该调用定位这一状态的使用时机。 */
	public List<DataNodeMigrateInfo> getDataNodesDetail() {
		return dataNodesDetail;
	}

	public void setDataNodesDetail(List<DataNodeMigrateInfo> dataNodesDetail) {
		this.dataNodesDetail = dataNodesDetail;
	}

	/**
	 * 在 MigratorConditonFilesMaker.createDirIfNotExist 中读取 schemaName，可从该调用定位这一状态的使用时机。
	 */
	public String getSchemaName() {
		return schemaName;
	}

	public void setSchemaName(String schemaName) {
		this.schemaName = schemaName;
	}

	/** 在 DataMigrator.migrateData 中读取 tableName，可从该调用定位这一状态的使用时机。 */
	public String getTableName() {
		return tableName;
	}

	public void setTableName(String tableName) {
		this.tableName = tableName;
	}

	/** 在 DataMigrator.changeSize 中读取 oldDataNodes，可从该调用定位这一状态的使用时机。 */
	public List<DataNode> getOldDataNodes() {
		return oldDataNodes;
	}

	public void setOldDataNodes(List<DataNode> oldDataNodes) {
		this.oldDataNodes = oldDataNodes;
	}

	/** 在 DataMigrator.validate 中读取 newDataNodes，可从该调用定位这一状态的使用时机。 */
	public List<DataNode> getNewDataNodes() {
		return newDataNodes;
	}

	public void setNewDataNodes(List<DataNode> newDataNodes) {
		this.newDataNodes = newDataNodes;
	}

	/**
	 * 在 MigratorConditonFilesMaker 的构造器 中读取 newRuleAlgorithm，可从该调用定位这一状态的使用时机。
	 */
	public AbstractPartitionAlgorithm getNewRuleAlgorithm() {
		return newRuleAlgorithm;
	}

	public void setNewRuleAlgorithm(AbstractPartitionAlgorithm newRuleAlgorithm) {
		this.newRuleAlgorithm = newRuleAlgorithm;
	}

	/** 在 MigratorConditonFilesMaker 的构造器 中读取 column，可从该调用定位这一状态的使用时机。 */
	public String getColumn() {
		return column;
	}

	public void setColumn(String column) {
		this.column = column;
	}
	
	/** 计算结果由 {@code "["+schemaName+":"+tableName+"]"} 确定。 */
	public String getSchemaAndTableName(){
		return "["+schemaName+":"+tableName+"]";
	}

	/** 在 DataMigrator.validate 中读取 errMessage，可从该调用定位这一状态的使用时机。 */
	public StringBuffer getErrMessage() {
		return errMessage;
	}

	public void setErrMessage(String errMessage) {
		this.errMessage = new StringBuffer(errMessage);
	}

	/** 在 DataMigrator.validate 中读取 size，可从该调用定位这一状态的使用时机。 */
	public AtomicLong getSize() {
		return size;
	}
	
	public void setSize(long size){
		this.size = new AtomicLong(size);
	}

	/** 在 DataMigrator.migrateData 中读取 isError，可从该调用定位这一状态的使用时机。 */
	public boolean isError() {
		return isError;
	}

	/** DataMigrator.validate 会在此写入 isError，随后按当前对象的生命周期保存。 */
	public void setError(boolean isError) {
		this.isError = isError;
	}

	public String getTableStructure() {
		return tableStructure;
	}

	public void setTableStructure(String tableStructure) {
		this.tableStructure = tableStructure;
	}

	public void setSize(AtomicLong size) {
		this.size = size;
	}

	/**
	 * 在 MigratorConditonFilesMaker.statisticalData 中读取 dnMigrateSize，可从该调用定位这一状态的使用时机。
	 */
	public Map<String, String> getDnMigrateSize() {
		return dnMigrateSize;
	}

	public void setDnMigrateSize(Map<String, String> dnMigrateSize) {
		this.dnMigrateSize = dnMigrateSize;
	}
	
}
