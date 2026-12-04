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
package io.mycat.config.model.rule;

import io.mycat.route.function.AbstractPartitionAlgorithm;

import java.io.Serializable;

/**
 * 把一列分片键、XML 中的算法名和已初始化的函数实例绑定在一起。SQL 解析器找到该列的值后即可进入 calculate。
 * 分片规则，column是用于分片的数据库物理字段
 * @author mycat
 */
public class RuleConfig implements Serializable {
	private final String column;
	private final String functionName;
	private AbstractPartitionAlgorithm ruleAlgorithm;

	/**
	 * {@code functionName == null} 成立时抛出 IllegalArgumentException，调用方从异常路径取得结果。
	 */
	public RuleConfig(String column, String functionName) {
		if (functionName == null) {
			throw new IllegalArgumentException("functionName is null");
		}
		this.functionName = functionName;
		if (column == null || column.length() <= 0) {
			throw new IllegalArgumentException("no rule column is found");
		}
		this.column = column;
	}

	

	/** 在 XMLSchemaLoader.loadTable 中读取 ruleAlgorithm，可从该调用定位这一状态的使用时机。 */
	public AbstractPartitionAlgorithm getRuleAlgorithm() {
		return ruleAlgorithm;
	}



	/** XMLRuleLoader.loadTableRules 会在此写入 ruleAlgorithm，随后按当前对象的生命周期保存。 */
	public void setRuleAlgorithm(AbstractPartitionAlgorithm ruleAlgorithm) {
		this.ruleAlgorithm = ruleAlgorithm;
	}



	/**
	 * 在 RouterUtil.ruleCalculate 中读取 column，可从该调用定位这一状态的使用时机。
	 * @return unmodifiable, upper-case
	 */
	public String getColumn() {
		return column;
	}

	/**
	 * 在 XMLSchemaLoader.checkRuleSuitTable 中读取 functionName，可从该调用定位这一状态的使用时机。
	 */
	public String getFunctionName() {
		return functionName;
	}


	
	@Override
	public int hashCode() {
		final int prime = 31;
		int result = 1;
		result = prime * result + ((column == null) ? 0 : column.hashCode());
		result = prime * result + ((functionName == null) ? 0 : functionName.hashCode());
		result = prime * result + ((ruleAlgorithm == null) ? 0 : ruleAlgorithm.hashCode());
		return result;
	}


	//huangyiming add 判断分片规则是否相同,暂时根据这个去判断
	/** 对象相等性检查中，{@code this == obj} 成立时直接返回 {@code true}，其余输入继续走后面的分支。 */
	@Override
	public boolean equals(Object obj) {
		if (this == obj)
			return true;
		if (obj == null)
			return false;
		if (getClass() != obj.getClass())
			return false;
		RuleConfig other = (RuleConfig) obj;
		if (column == null) {
			if (other.column != null)
				return false;
		} else if (!column.equals(other.column))
			return false;
		if (functionName == null) {
			if (other.functionName != null)
				return false;
		} else if (!functionName.equals(other.functionName))
			return false;
		if (ruleAlgorithm == null) {
			if (other.ruleAlgorithm != null)
				return false;
		} else if (!ruleAlgorithm.equals(other.ruleAlgorithm))
			return false;
		return true;
	}

	

}
