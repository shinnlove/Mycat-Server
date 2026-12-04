package io.mycat.config.util;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.Properties;

import org.slf4j.Logger; import org.slf4j.LoggerFactory;

import io.mycat.config.model.SystemConfig;

/**
 * 从 ReloadConfig.reload_all 可以跟到这里的 loadDnIndexProps 调用。
 * 
 * @author yanglixue
 *
 */
public class DnPropertyUtil {

	private static final Logger LOGGER = LoggerFactory.getLogger("DnPropertyUtil");
	
	/**
	 * {@code !file.exists()} 成立时直接返回 {@code prop}，其余输入继续走后面的分支。
	 * 调用处见 ReloadConfig.reload_all。
	 * 加载dnindex.properties属性文件
	 * @return 属性文件
	 */
	public static Properties loadDnIndexProps() {
		Properties prop = new Properties();
		File file = new File(SystemConfig.getHomePath(), "conf"
				+ File.separator + "dnindex.properties");
		if (!file.exists()) {
			return prop;
		}
		FileInputStream filein = null;
		try {
			filein = new FileInputStream(file);
			prop.load(filein);
		} catch (Exception e) {
			LOGGER.warn("load DataNodeIndex err:" + e);
		} finally {
			if (filein != null) {
				try {
					filein.close();
				} catch (IOException e) {
				}
			}
		}
		return prop;
	}
	
}
