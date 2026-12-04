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
package io.mycat.cache;

/**
 * 汇总缓存访问、命中及条目相关统计，供管理端读取。
 * cache static information
 * 
 * @author wuzhih
 * 
 */
public class CacheStatic {
	private long maxSize;
	private long memorySize;
	private long itemSize;
	private long accessTimes;
	private long putTimes;
	private long hitTimes;
	private long lastAccesTime;
	private long lastPutTime;

	public long getMemorySize() {
		return memorySize;
	}

	/** EnchachePool.clearCache 会在此写入 memorySize，随后按当前对象的生命周期保存。 */
	public void setMemorySize(long memorySize) {
		this.memorySize = memorySize;
	}

	/** 在 DefaultLayedCachePool.getCacheStatic 中读取 itemSize，可从该调用定位这一状态的使用时机。 */
	public long getItemSize() {
		return itemSize;
	}

	/** DefaultLayedCachePool.getCacheStatic 会在此写入 itemSize，随后按当前对象的生命周期保存。 */
	public void setItemSize(long itemSize) {
		this.itemSize = itemSize;
	}

	/**
	 * 在 DefaultLayedCachePool.getCacheStatic 中读取 accessTimes，可从该调用定位这一状态的使用时机。
	 */
	public long getAccessTimes() {
		return accessTimes;
	}

	/** DefaultLayedCachePool.getCacheStatic 会在此写入 accessTimes，随后按当前对象的生命周期保存。 */
	public void setAccessTimes(long accessTimes) {
		this.accessTimes = accessTimes;
	}

	/** 在 DefaultLayedCachePool.getCacheStatic 中读取 hitTimes，可从该调用定位这一状态的使用时机。 */
	public long getHitTimes() {
		return hitTimes;
	}

	/** DefaultLayedCachePool.getCacheStatic 会在此写入 hitTimes，随后按当前对象的生命周期保存。 */
	public void setHitTimes(long hitTimes) {
		this.hitTimes = hitTimes;
	}

	/**
	 * 在 DefaultLayedCachePool.getCacheStatic 中读取 lastAccesTime，可从该调用定位这一状态的使用时机。
	 */
	public long getLastAccesTime() {
		return lastAccesTime;
	}

	/**
	 * DefaultLayedCachePool.getCacheStatic 会在此写入 lastAccesTime，随后按当前对象的生命周期保存。
	 */
	public void setLastAccesTime(long lastAccesTime) {
		this.lastAccesTime = lastAccesTime;
	}

	/** 在 DefaultLayedCachePool.getCacheStatic 中读取 putTimes，可从该调用定位这一状态的使用时机。 */
	public long getPutTimes() {
		return putTimes;
	}

	/** DefaultLayedCachePool.getCacheStatic 会在此写入 putTimes，随后按当前对象的生命周期保存。 */
	public void setPutTimes(long putTimes) {
		this.putTimes = putTimes;
	}

	public void incAccessTimes() {
		this.accessTimes++;
		this.lastAccesTime = System.currentTimeMillis();
	}

	public void incHitTimes() {
		this.hitTimes++;
		this.accessTimes++;
		this.lastAccesTime = System.currentTimeMillis();
	}

	public void incPutTimes() {
		this.putTimes++;
		this.lastPutTime = System.currentTimeMillis();
	}

	/**
	 * 在 DefaultLayedCachePool.getCacheStatic 中读取 lastPutTime，可从该调用定位这一状态的使用时机。
	 */
	public long getLastPutTime() {
		return lastPutTime;
	}

	/** DefaultLayedCachePool.getCacheStatic 会在此写入 lastPutTime，随后按当前对象的生命周期保存。 */
	public void setLastPutTime(long lastPutTime) {
		this.lastPutTime = lastPutTime;
	}

	/** 在 ShowCache.getRow 中读取 maxSize，可从该调用定位这一状态的使用时机。 */
	public long getMaxSize() {
		return maxSize;
	}

	/** DefaultLayedCachePool.getCacheStatic 会在此写入 maxSize，随后按当前对象的生命周期保存。 */
	public void setMaxSize(long maxSize) {
		this.maxSize = maxSize;
	}

	/** 在本次处理中把 accessTimes 置为 {@code 0}，再将 hitTimes 更新为 {@code 0}。 */
	public void reset() {
		this.accessTimes = 0;
		this.hitTimes = 0;
		this.itemSize = 0;
		this.lastAccesTime = 0;
		this.lastPutTime = 0;
		this.memorySize = 0;
		this.putTimes = 0;

	}

	@Override
	public String toString() {
		return "CacheStatic [memorySize=" + memorySize + ", itemSize="
				+ itemSize + ", accessTimes=" + accessTimes + ", putTimes="
				+ putTimes + ", hitTimes=" + hitTimes + ", lastAccesTime="
				+ lastAccesTime + ", lastPutTime=" + lastPutTime + "]";
	}

}