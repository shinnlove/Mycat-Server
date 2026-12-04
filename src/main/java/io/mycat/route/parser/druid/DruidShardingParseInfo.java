package io.mycat.route.parser.druid;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.alibaba.druid.sql.visitor.SchemaStatVisitor;
import com.alibaba.druid.stat.TableStat;
import com.alibaba.druid.stat.TableStat.Name;

import io.mycat.route.util.RouterUtil;

/**
 * 携带单次解析的表、条件组和 SQL，路由计算从这些字段取得规则输入。
 * druid parser result
 * @author wang.dw
 *
 */
public class DruidShardingParseInfo {
	/**
	 * 一个sql中可能有多个WhereUnit（如子查询中的where可能导致多个）
	 */
	private List<WhereUnit> whereUnits = new ArrayList<WhereUnit>();
	
	private List<RouteCalculateUnit> routeCalculateUnits = new ArrayList<RouteCalculateUnit>();
	
	/**
	 * （共享属性）
	 */
	private String sql = "";
	
	//tables为路由计算共享属性，多组RouteCalculateUnit使用同样的tables
	private List<String> tables = new ArrayList<String>();
	
//	private RouteCalculateUnit routeCalculateUnit = new RouteCalculateUnit(this); 

	/**
	 * key table alias, value talbe realname;
	 */
	private Map<String, String> tableAliasMap = new LinkedHashMap<String, String>();

	private SchemaStatVisitor visitor;

	/** 在 RouterUtil.tryRouteForTables 中读取 tableAliasMap，可从该调用定位这一状态的使用时机。 */
	public Map<String, String> getTableAliasMap() {
		return tableAliasMap;
	}

	/**
	 * DefaultDruidParser.buildTableAliasMap 会在此写入 tableAliasMap，随后按当前对象的生命周期保存。
	 */
	public void setTableAliasMap(Map<String, String> tableAliasMap) {
		this.tableAliasMap = tableAliasMap;
	}

	/** 在 RouterUtil.tryRouteForTables 中读取 sql，可从该调用定位这一状态的使用时机。 */
	public String getSql() {
		return sql;
	}

	/** DefaultDruidParser.visitorParse 会在此写入 sql，随后按当前对象的生命周期保存。 */
	public void setSql(String sql) {
		this.sql = sql;
	}

	/** 在 RouterUtil.tryRouteForTables 中读取 tables，可从该调用定位这一状态的使用时机。 */
	public List<String> getTables() {
		return tables;
	}

	public void addTable(String tableName) {
		this.tables.add(tableName);
	}

	/** 按 0 从 routeCalculateUnits 查找对应项，返回该集合所保存的值。 */
	public RouteCalculateUnit getRouteCalculateUnit() {
		return routeCalculateUnits.get(0);
	}
	
	/**
	 * 在 DruidMycatRouteStrategy.directRoute 中读取 routeCalculateUnits，可从该调用定位这一状态的使用时机。
	 */
	public List<RouteCalculateUnit> getRouteCalculateUnits() {
		return routeCalculateUnits;
	}
	
	/**
	 * DefaultDruidParser.visitorParse 会在此写入 routeCalculateUnits，随后按当前对象的生命周期保存。
	 */
	public void setRouteCalculateUnits(List<RouteCalculateUnit> routeCalculateUnits) {
		this.routeCalculateUnits = routeCalculateUnits;
	}
	
	/** 追加一个可独立计算的条件分支。之后每个分支的候选节点在查询路由中去重。 */
	public void addRouteCalculateUnit(RouteCalculateUnit routeCalculateUnit) {
		this.routeCalculateUnits.add(routeCalculateUnit);
	}
	

	public void clear() {
		for(RouteCalculateUnit unit : routeCalculateUnits ) {
			unit.clear();
		}
	}
	
	/** DefaultDruidParser.visitorParse 会在此写入 visitor，随后按当前对象的生命周期保存。 */
	public void setVisitor(SchemaStatVisitor visitor) {
		
		this.visitor = visitor;
	}
	
	/** 在 DruidSelectParser.afterVisitorParser 中读取 visitor，可从该调用定位这一状态的使用时机。 */
	public SchemaStatVisitor getVisitor(){
		
		return this.visitor;
	}

	/** 遍历时，{@code RouterUtil.isSystemSchema(_tableName)} 成立便跳过当前项。 */
	public void addTables(Map<Name, TableStat> map, String sessionSchema) {
		
		int dotIndex;
		for(Name _name : map.keySet()){
			
			String _tableName = _name.getName().toString().toUpperCase();
			//系统表直接跳过，路由到默认datanode
			if(RouterUtil.isSystemSchema(_tableName)){
				continue;
			}
			if ((dotIndex = _tableName.indexOf('.')) != -1) {
				String schemaInSQL = _tableName.substring(0, dotIndex);
				if (schemaInSQL.equalsIgnoreCase(sessionSchema)) {
					_tableName = _tableName.substring(dotIndex + 1);
				}
			}
			addTable(_tableName);
		}
	}

}
