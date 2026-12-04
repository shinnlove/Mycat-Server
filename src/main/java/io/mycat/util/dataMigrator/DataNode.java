package io.mycat.util.dataMigrator;

/**
 * 从 DataMigrator.makeClearDataGroup 可以跟到这里的 getIp 调用。
 * 数据节点，精确到库名称
 * @author haonan108
 *
 */
public class DataNode{

	private String name;
	private String ip;
	private int port;
	private String userName;
	private String pwd;
	private String db;
	private String dbType;
	private int index;
	
	/** 构造时保留 name、ip、port、userName、pwd，这些值随同一实例传给后续操作。 */
	public DataNode(String name,String ip, int port, String userName, String pwd, String db,String dbType,int index) {
		super();
		this.name = name;
		this.ip = ip;
		this.port = port;
		this.userName = userName;
		this.pwd = pwd;
		this.db = db;
		this.index = index;
		this.dbType = dbType;
	}

	/** 在 DataMigrator.makeClearDataGroup 中读取 ip，可从该调用定位这一状态的使用时机。 */
	public String getIp() {
		return ip;
	}

	public void setIp(String ip) {
		this.ip = ip;
	}

	/** 在 MysqlDataIO.importData 中读取 port，可从该调用定位这一状态的使用时机。 */
	public int getPort() {
		return port;
	}

	public void setPort(int port) {
		this.port = port;
	}

	/** 在 MysqlDataIO.importData 中读取 userName，可从该调用定位这一状态的使用时机。 */
	public String getUserName() {
		return userName;
	}

	public void setUserName(String userName) {
		this.userName = userName;
	}

	/** 在 MysqlDataIO.importData 中读取 pwd，可从该调用定位这一状态的使用时机。 */
	public String getPwd() {
		return pwd;
	}

	public void setPwd(String pwd) {
		this.pwd = pwd;
	}

	/** 在 MysqlDataIO.importData 中读取 db，可从该调用定位这一状态的使用时机。 */
	public String getDb() {
		return db;
	}

	public void setDb(String db) {
		this.db = db;
	}

	/** 在 DataMigrateRunner 的构造器 中读取 dbType，可从该调用定位这一状态的使用时机。 */
	public String getDbType() {
		return dbType;
	}

	public void setDbType(String dbType) {
		this.dbType = dbType;
	}
	
	/** 在 MigratorConditonFilesMaker.createTempFile 中读取 name，可从该调用定位这一状态的使用时机。 */
	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}
	
	//暂时只提供mysql驱动
	public String getUrl(){
		return "jdbc:mysql://"+ip+":"+port+"/"+db;
	}
	
	public int getIndex() {
		return index;
	}

	public void setIndex(int index) {
		this.index = index;
	}

	@Override
	public String toString(){
		return this.name;
	}

	/** 对象相等性检查中，{@code o == null} 成立时直接返回 {@code false}，其余输入继续走后面的分支。 */
	@Override
	public boolean equals(Object o){
		if(o == null) {
			return false;
		}
		if (this == o) {
			return true;
		}
		
		if(o instanceof DataNode){
			DataNode other = (DataNode)o;
			if (other.getUrl().equals(this.getUrl())){
				return true;
			}
		}
		return false;
	}
	
	@Override
	public int hashCode(){
		return this.getUrl().hashCode();
	}
	
}
