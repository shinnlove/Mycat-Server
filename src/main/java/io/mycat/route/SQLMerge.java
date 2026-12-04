/*
 * Copyright (c) 2020, OpenCloudDB/MyCAT and/or its affiliates. All rights reserved.
 * DO NOT ALTER OR REMOVE COPYRIGHT NOTICES OR THIS FILE HEADER.
 *
 * This code is free software;Designed and Developed mainly by many Chinese 
 * opensource volunteers. you can redistribute it and/or modify it under the 
 * terms of the GNU General Public License version 2 only, as published by the
 * Free Software Foundation.
 *
 * This code is distributed in the hope that it will be useful, but WITHOUT
 * ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License
 * version 2 for more details (a copy is included in the LICENSE file that
 * accompanied this code).
 *
 * You should have received a copy of the GNU General Public License version
 * 2 along with this work; if not, write to the Free Software Foundation,
 * Inc., 51 Franklin St, Fifth Floor, Boston, MA 02110-1301 USA.
 * 
 * Any questions about this component can be directed to it's project Web address 
 * https://code.google.com/p/opencloudb/.
 *
 */
package io.mycat.route;

import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.Map;

import io.mycat.sqlengine.mpp.HavingCols;

/** 保存多节点结果二次处理所需的列和运算信息，执行器据此决定如何汇总分片结果。 */
public class SQLMerge implements Serializable {
	private LinkedHashMap<String, Integer> orderByCols;
	private HavingCols havingCols;
	private Object[] havingColsName;			// Added by winbill, 20160314, for having clause
	private Map<String, Integer> mergeCols;
	private String[] groupByCols;
	private boolean hasAggrColumn;

	/** 读取按其顺序和方向执行结果排序的列。 */
	public LinkedHashMap<String, Integer> getOrderByCols() {
		return orderByCols;
	}

	/** 更新按其顺序和方向执行结果排序的列。 */
	public void setOrderByCols(LinkedHashMap<String, Integer> orderByCols) {
		this.orderByCols = orderByCols;
	}

	/** 读取归并阶段按聚合类型处理的列。 */
	public Map<String, Integer> getMergeCols() {
		return mergeCols;
	}

	/** 更新归并阶段按聚合类型处理的列。 */
	public void setMergeCols(Map<String, Integer> mergeCols) {
		this.mergeCols = mergeCols;
	}

	/** 读取结果需要按其取值合并的分组列。 */
	public String[] getGroupByCols() {
		return groupByCols;
	}

	/** 更新结果需要按其取值合并的分组列。 */
	public void setGroupByCols(String[] groupByCols) {
		this.groupByCols = groupByCols;
	}

	/** 读取投影中存在聚合列的标志。 */
	public boolean isHasAggrColumn() {
		return hasAggrColumn;
	}

	/** 更新投影中存在聚合列的标志。 */
	public void setHasAggrColumn(boolean hasAggrColumn) {
		this.hasAggrColumn = hasAggrColumn;
	}

	/** 在 RouteResultset.getHavingCols 中读取 havingCols，可从该调用定位这一状态的使用时机。 */
	public HavingCols getHavingCols() {
		return havingCols;
	}

	/** RouteResultset.setHavings 会在此写入 havingCols，随后按当前对象的生命周期保存。 */
	public void setHavingCols(HavingCols havingCols) {
		this.havingCols = havingCols;
	}

	public Object[] getHavingColsName() {
		return havingColsName;
	}

	/** RouteResultset.setHavingColsName 会在此写入 havingColsName，随后按当前对象的生命周期保存。 */
	public void setHavingColsName(Object[] havingColsName) {
		this.havingColsName = havingColsName;
	}
}