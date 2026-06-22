package com.huangtiange.parkour.model;

/**
 * 功能：用户模型。
 * 实现方式：保存登录用户的编号和用户名，供界面和 DAO 之间传递。
 */
public class User {
    private final long id;
    private final String username;

    /**
     * 功能：执行 User 相关逻辑。
     * 实现方式：根据当前对象状态和传入参数完成对应业务处理。
     */
    public User(long id, String username) {
        this.id = id;
        this.username = username;
    }

    /**
     * 功能：获取Id值。
     * 实现方式：直接返回对象中保存的字段或计算后的结果。
     */
    public long getId() {
        return id;
    }

    /**
     * 功能：获取Username值。
     * 实现方式：直接返回对象中保存的字段或计算后的结果。
     */
    public String getUsername() {
        return username;
    }
}
