package com.farm.utils;

public interface ILock {
    /**
     * 尝试获取锁
     * @param timeoutSec 超时时间，超时则会自动释放锁
     * @return true成功，false失败
     */
    boolean tryLock(long timeoutSec);

    /**
     * 释放锁
     */
    void unlock();
}
