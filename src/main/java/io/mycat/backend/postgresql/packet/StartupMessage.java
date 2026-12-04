package io.mycat.backend.postgresql.packet;

import java.util.List;

/** 建立会话时传递协议版本、用户名、数据库等启动信息。 */
public class StartupMessage extends PostgreSQLPacket {
	private char marker = PacketMarker.F_StartupMessage.getValue(); //标准
	public int major; // 协议版本

	public List<String[]> params; // 协议参数

	@Override
	public int getLength() {
		return 0;
	}

	/** 报文类型标记为 {@code marker}，用于协议流中识别这一消息。 */
	@Override
	@Deprecated
	public char getMarker() {
		return marker;
	}
}
