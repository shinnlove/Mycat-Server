package io.mycat.sqlengine.mpp;

import java.io.Serializable;

/**
 * 从 DataNodeMergeManager.onRowMetaData 可以跟到这里的 getLeft 调用。
 * Created by v1.lion on 2015/6/10.
 */
public class HavingCols implements Serializable {
	String left;
	String right;
	String operator;
	public ColMeta colMeta;

	public HavingCols(String left, String right, String operator) {
		this.left = left;
		this.right = right;
		this.operator = operator;
	}

	/** 在 DataNodeMergeManager.onRowMetaData 中读取 left，可从该调用定位这一状态的使用时机。 */
	public String getLeft() {
		return left;
	}

	public void setLeft(String left) {
		this.left = left;
	}

	/** 在 RowDataPacketGrouper.filterHaving 中读取 right，可从该调用定位这一状态的使用时机。 */
	public String getRight() {
		return right;
	}

	public void setRight(String right) {
		this.right = right;
	}

	/** 在 RowDataPacketGrouper.filterHaving 中读取 operator，可从该调用定位这一状态的使用时机。 */
	public String getOperator() {
		return operator;
	}

	public void setOperator(String operator) {
		this.operator = operator;
	}

	/** 在 RowDataPacketGrouper.filterHaving 中读取 colMeta，可从该调用定位这一状态的使用时机。 */
	public ColMeta getColMeta() {
		return colMeta;
	}

	/** DataNodeMergeManager.onRowMetaData 会在此写入 colMeta，随后按当前对象的生命周期保存。 */
	public void setColMeta(ColMeta colMeta) {
		this.colMeta = colMeta;
	}
}
