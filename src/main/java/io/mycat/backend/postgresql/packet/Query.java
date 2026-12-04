package io.mycat.backend.postgresql.packet;

import java.nio.ByteBuffer;

import io.mycat.backend.postgresql.utils.PIOUtils;

/**********
 * 查询数据包
 * 
 * @author Coollf
 */
// Query (F)
// Byte1('Q')
// 标识消息是一个简单查询。
//
// Int32
// 以字节记的消息内容的长度，包括长度自身。
//
// String
// 查询字串自身。
/** 简单查询消息，将 SQL 文本发往后端。 */
public class Query extends PostgreSQLPacket {

	private String sql;

	/** 计算结果由 {@code 4 + (sql == null ? 0 : (sql.getBytes(UTF8).length))} 确定。 */
	@Override
	public int getLength() {
		return 4 + (sql == null ? 0 : (sql.getBytes(UTF8).length)); // length + string
															// length
	}

	/** 报文类型标记为 {@code PacketMarker.F_Query.getValue()}，用于协议流中识别这一消息。 */
	@Override
	public char getMarker() {
		return PacketMarker.F_Query.getValue();
	}

	public Query(String sql) {
		this.sql = sql.trim() + "\0";
	}

	/** 后续调用可在 PIOUtils.SendInteger4 中继续追踪。 */
	public void write(ByteBuffer buffer) {
		PIOUtils.SendChar(getMarker(), buffer);
		PIOUtils.SendInteger4(getLength(), buffer);
		PIOUtils.SendString(sql, buffer);
	}

}
