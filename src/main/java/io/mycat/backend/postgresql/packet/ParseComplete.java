package io.mycat.backend.postgresql.packet;

import java.nio.ByteBuffer;

import io.mycat.backend.postgresql.utils.PIOUtils;

/** 服务器确认预编译解析完成。 */
public class ParseComplete extends PostgreSQLPacket {
	private char marker = PacketMarker.B_ParseComplete.getValue();
	private int length ;
	
	
	@Override
	public int getLength() {
		return length;
	}

	/** 报文类型标记为 {@code marker}，用于协议流中识别这一消息。 */
	@Override
	public char getMarker() {
		return marker;
	}

	/**
	 * {@code (char) buffer.get(offset) != PacketMarker.B_ParseComplete.getValue()} 成立时抛出 IllegalArgumentException，调用方从异常路径取得结果。
	 */
	public static ParseComplete parse(ByteBuffer buffer, int offset) {
		if ((char) buffer.get(offset) != PacketMarker.B_ParseComplete.getValue()) {
			throw new IllegalArgumentException("this packet not is ParseComplete");
		}
		ParseComplete parse = new ParseComplete();
		parse.length = PIOUtils.redInteger4(buffer, offset+1);
		return parse;
	}

}
