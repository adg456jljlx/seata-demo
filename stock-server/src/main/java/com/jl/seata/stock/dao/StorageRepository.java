package com.jl.seata.stock.dao;

import com.jl.seata.stock.base.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;

@Repository
@Slf4j
public class StorageRepository {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    /**
     * AT 模式直接扣减库存
     *
     * @param commodityCode 商品编码
     * @param count         购买数量
     */
    public void deduct(String commodityCode, int count) {
        log.info("库存扣减，请求参数：commodityCode={}，count={}", commodityCode, count);
        String querySql = "select * from storage_tbl WHERE commodity_code = ?";
        Storage storage = jdbcTemplate.queryForObject(querySql, new Object[]{commodityCode}, new StorageRowMapper());
        if (storage == null || (storage.getCount() - count) < 0) {
            throw new BusinessException(500, "库存不足");
        }
        int remain = storage.getCount() - count;
        String sql = "UPDATE storage_tbl SET count = ? WHERE commodity_code = ?";
        int update = jdbcTemplate.update(sql, remain, commodityCode);
        if (update > 0) {
            log.info("商品库存扣减成功");
        } else {
            throw new BusinessException(500, "商品库存扣减失败");
        }
    }

    // ========================================
    // TCC 模式新增方法
    // ========================================

    /**
     * 获取可用库存
     */
    public Integer getAvailableStock(String commodityCode) {
        String sql = "SELECT count FROM storage_tbl WHERE commodity_code = ?";
        return jdbcTemplate.queryForObject(sql, Integer.class, commodityCode);
    }

    /**
     * 冻结库存：从可用库存转入冻结库存
     *
     * @param commodityCode 商品编码
     * @param count         冻结数量
     * @return 影响的行数
     */
    public int freezeStock(String commodityCode, int count) {
        String sql = "UPDATE storage_tbl SET count = count - ?, frozen_count = frozen_count + ? WHERE commodity_code = ? AND count >= ?";
        return jdbcTemplate.update(sql, count, count, commodityCode, count);
    }

    /**
     * 获取冻结库存
     */
    public Integer getFrozenStock(String commodityCode) {
        String sql = "SELECT frozen_count FROM storage_tbl WHERE commodity_code = ?";
        return jdbcTemplate.queryForObject(sql, Integer.class, commodityCode);
    }

    /**
     * 扣减冻结库存：从冻结库存中真正扣除
     *
     * @param commodityCode 商品编码
     * @param count         扣减数量
     * @return 影响的行数
     */
    public int deductFrozenStock(String commodityCode, Integer count) {
        String sql = "UPDATE storage_tbl SET frozen_count = frozen_count - ? " +
                "WHERE commodity_code = ? AND frozen_count >= ?";
        return jdbcTemplate.update(sql, count, commodityCode, count);
    }

    /**
     * 释放冻结库存：从冻结库存转回可用库存
     *
     * @param commodityCode 商品编码
     * @param count         释放数量
     * @return 影响的行数
     */
    public int unfreezeStock(String commodityCode, Integer count) {
        String sql = "UPDATE storage_tbl SET count = count + ?, frozen_count = frozen_count - ? " +
                "WHERE commodity_code = ? AND frozen_count >= ?";
        return jdbcTemplate.update(sql, count, count, commodityCode, count);
    }

    private static class StorageRowMapper implements RowMapper<Storage> {

        @Override
        public Storage mapRow(ResultSet rs, int rowNum) throws SQLException {
            Storage storage = new Storage();
            storage.setId(rs.getInt("id"));
            storage.setCommodity_code(rs.getString("commodity_code"));
            storage.setCount(rs.getInt("count"));
            return storage;
        }
    }

}
