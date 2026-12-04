package io.mycat.backend.postgresql.packet;

import java.nio.ByteBuffer;

/** 携带后端通知信息。 */
public class NoticeResponse extends PostgreSQLPacket {
	/**
	 * 长度
	 */
	int length;

	/**
	 * 标记
	 */
	byte mark;

	private String msg;

	@Override
	public int getLength() {
		return length;
	}

	/** 报文类型标记为 {@code PacketMarker.B_NoticeResponse.getValue()}，用于协议流中识别这一消息。 */
	@Override
	public char getMarker() {
		return PacketMarker.B_NoticeResponse.getValue();
	}

	/**
	 * {@code PacketMarker.B_NoticeResponse.getValue() != (char) buffer.get(offset)} 成立时抛出 IllegalArgumentException，调用方从异常路径取得结果。
	 * 调用处见 PacketUtils.parsePacket。
	 */
	public static NoticeResponse parse(ByteBuffer buffer, int offset) {
		if (PacketMarker.B_NoticeResponse.getValue() != (char) buffer.get(offset)) {
			throw new IllegalArgumentException("this packet not is NoticeResponse");
		}
		NoticeResponse noticeResponse = new NoticeResponse();
		noticeResponse.length = buffer.getInt(offset + 1);
		noticeResponse.mark = buffer.get(offset + 1 + 4);
		if (noticeResponse.mark != 0) {
			byte[] str = new byte[noticeResponse.length - 4 - 1];
			for (int i = 0; i < str.length; i++) {
				str[i] = buffer.get(offset + 1 + 4 + 1 + i);
			}
			noticeResponse.msg = new String(str,UTF8);
		}
		return noticeResponse;
	}

	public String getMsg() {
		return msg;
	}

}
