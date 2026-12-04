package io.mycat.config.loader.zkprocess.parse.entryparse.server.json;

import io.mycat.config.loader.zkprocess.entity.server.System;
import io.mycat.config.loader.zkprocess.parse.JsonProcessBase;
import io.mycat.config.loader.zkprocess.parse.ParseJsonServiceInf;

/**
 * 在配置同步时按 JSON 表示读写 System，网络上的配置内容需要经这一层还原成 Java 对象。
 * 进行datahost节点的转换
* 源文件名：DataHostJsonParse.java
* 文件版本：1.0.0
* 创建作者：liujun
* 创建日期：2016年9月17日
* 修改作者：liujun
* 修改日期：2016年9月17日
* 文件描述：TODO
* 版权所有：Copyright 2016 zjhz, Inc. All Rights Reserved.
*/
public class SystemJsonParse extends JsonProcessBase implements ParseJsonServiceInf<System> {

    /** 后续调用可在 JsonProcessBase.toJsonFromBean 中继续追踪。 */
    @Override
    public String parseBeanToJson(System t) {
        return this.toJsonFromBean(t);
    }

    @Override
    public System parseJsonToBean(String json) {

        return this.toBeanformJson(json, System.class);
    }

}
