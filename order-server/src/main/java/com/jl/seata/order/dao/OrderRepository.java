package com.jl.seata.order.dao;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.Statement;

@Repository
public class OrderRepository {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // ========================================
    // AT 模式原有方法（保留）
    // ========================================

    /**
     * AT模式：直接创建订单
     */
    public int createOrder(Order order) {
        String sql = "INSERT INTO order_tbl (user_id, commodity_code, count, money) VALUES (?, ?, ?, ?)";
        return jdbcTemplate.update(sql, order.getUserId(), order.getCommodityCode(), order.getCount(), order.getMoney());
    }

    // ========================================
    // TCC 模式新增方法
    // ========================================

    /**
     * 创建待确认订单
     *
     * @param xid           全局事务ID
     * @param userId        用户ID
     * @param commodityCode 商品编码
     * @param count         订单数量
     * @return 订单ID
     */
    public Integer createPendingOrder(String xid, String userId, String commodityCode, int count) {
        String sql = "INSERT INTO order_tbl (user_id, commodity_code, count, order_status, transaction_mode, xid) " +
                "VALUES (?, ?, ?, 'PENDING', 'TCC', ?)";

        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            java.sql.PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, userId);
            ps.setString(2, commodityCode);
            ps.setInt(3, count);
            ps.setString(4, xid);
            return ps;
        }, keyHolder);

        return keyHolder.getKey().intValue();
    }

    /**
     * 获取订单详情（用于调试）
     *
     * @param orderId 订单ID
     * @return 订单详情字符串
     */
    public String getOrderDetail(Integer orderId) {
        String sql = "SELECT id, user_id, commodity_code, count, order_status, transaction_mode, xid " +
                "FROM order_tbl WHERE id = ?";
        try {
            return jdbcTemplate.queryForObject(sql,
                    (rs, rowNum) -> String.format("订单ID：%d, 用户：%s, 商品：%s, 数量：%d, 状态：%s, 模式：%s, XID：%s",
                            rs.getInt("id"),
                            rs.getString("user_id"),
                            rs.getString("commodity_code"),
                            rs.getInt("count"),
                            rs.getString("order_status"),
                            rs.getString("transaction_mode"),
                            rs.getString("xid")
                    ),
                    orderId);
        } catch (Exception e) {
            return "订单不存在";
        }
    }

    /**
     * 确认订单
     *
     * @param xid 全局事务ID
     * @return 影响的行数
     */
    public int confirmOrder(String xid) {
        String sql = "UPDATE order_tbl SET order_status = 'CONFIRMED' " +
                "WHERE xid = ? AND order_status = 'PENDING' AND transaction_mode = 'TCC'";
        return jdbcTemplate.update(sql, xid);
    }

    /**
     * 根据xid获取订单状态
     *
     * @param xid 全局事务ID
     * @return 订单状态
     */
    public String getOrderStatusByXid(String xid) {
        String sql = "SELECT order_status FROM order_tbl WHERE xid = ? AND transaction_mode = 'TCC'";
        try {
            return jdbcTemplate.queryForObject(sql, String.class, xid);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 取消订单
     *
     * @param xid 全局事务ID
     * @return 影响的行数
     */
    public int cancelOrder(String xid) {
        String sql = "UPDATE order_tbl SET order_status = 'CANCELLED' " +
                "WHERE xid = ? AND order_status = 'PENDING' AND transaction_mode = 'TCC'";
        return jdbcTemplate.update(sql, xid);
    }
}
