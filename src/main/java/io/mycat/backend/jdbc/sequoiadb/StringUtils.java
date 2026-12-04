package io.mycat.backend.jdbc.sequoiadb;


/** 从 SequoiaDriver.connect 可以跟到这里的 startsWithIgnoreCase 调用。 */
public class StringUtils {
	

	public static boolean startsWithIgnoreCase(String searchIn, int startAt,
			String searchFor) {
		return searchIn.regionMatches(true, startAt, searchFor, 0, searchFor
				.length());
	}

	public static boolean startsWithIgnoreCase(String searchIn, String searchFor) {
		return startsWithIgnoreCase(searchIn, 0, searchFor);
	}
}