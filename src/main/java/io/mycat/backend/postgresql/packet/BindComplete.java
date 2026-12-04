package io.mycat.backend.postgresql.packet;

import java.nio.ByteBuffer;

import io.mycat.backend.postgresql.utils.PIOUtils;

//		BindComplete (B)
//		Byte1('2')
//		标识消息为一个绑定结束标识符。
//		
//		Int32(4)
//		以字节记的消息长度，包括长度本身。


/***
 * 服务器确认 Bind 完成。
 * 绑定预编译sql成功
 * @author Coollf
 *
 */
public class BindComplete extends PostgreSQLPacket {
	private char marker = PacketMarker.B_BindComplete.getValue();
	private int length;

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
	 * {@code (char) buffer.get(offset) != PacketMarker.B_BindComplete.getValue()} 成立时抛出 IllegalArgumentException，调用方从异常路径取得结果。
	 */
	public static BindComplete parse(ByteBuffer buffer, int offset) {
		if ((char) buffer.get(offset) != PacketMarker.B_BindComplete.getValue()) {
			throw new IllegalArgumentException(
					"this packet not is BindComplete");
		}
		BindComplete parse = new BindComplete();
		parse.length = PIOUtils.redInteger4(buffer, offset + 1);
		return parse;
	}
}
