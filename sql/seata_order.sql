/*
 Navicat Premium Data Transfer

 Source Server         : 127.0.0.1
 Source Server Type    : MySQL
 Source Server Version : 80402 (8.4.2)
 Source Host           : 127.0.0.1:3306
 Source Schema         : seata_order

 Target Server Type    : MySQL
 Target Server Version : 80402 (8.4.2)
 File Encoding         : 65001

 Date: 18/06/2026 19:40:35
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- Table structure for order_tbl
-- ----------------------------
DROP TABLE IF EXISTS `order_tbl`;
CREATE TABLE `order_tbl` (
  `id` int NOT NULL AUTO_INCREMENT,
  `user_id` varchar(255) DEFAULT NULL,
  `commodity_code` varchar(255) DEFAULT NULL,
  `count` int DEFAULT '0',
  `money` int DEFAULT '0',
  `transaction_mode` varchar(20) DEFAULT 'AT' COMMENT '事务模式：AT/TCC/SAGA/XA',
  `order_status` varchar(20) DEFAULT 'PENDING' COMMENT '订单状态：PENDING/CONFIRMED/CANCELLED/COMPLETED',
  `xid` varchar(128) DEFAULT NULL COMMENT '全局事务ID',
  `account_transferred` tinyint DEFAULT '0' COMMENT '账户金额是否已扣除',
  `stock_deducted` tinyint DEFAULT '0' COMMENT '库存是否已扣除',
  PRIMARY KEY (`id`),
  KEY `idx_xid` (`xid`),
  KEY `idx_mode` (`transaction_mode`),
  KEY `idx_orderStatus` (`order_status`)
) ENGINE=InnoDB AUTO_INCREMENT=12 DEFAULT CHARSET=utf8mb3;

-- ----------------------------
-- Table structure for undo_log
-- ----------------------------
DROP TABLE IF EXISTS `undo_log`;
CREATE TABLE `undo_log` (
  `branch_id` bigint NOT NULL COMMENT 'branch transaction id',
  `xid` varchar(128) NOT NULL COMMENT 'global transaction id',
  `context` varchar(128) NOT NULL COMMENT 'undo_log context,such as serialization',
  `rollback_info` longblob NOT NULL COMMENT 'rollback info',
  `log_status` int NOT NULL COMMENT '0:normal status,1:defense status',
  `log_created` datetime(6) NOT NULL COMMENT 'create datetime',
  `log_modified` datetime(6) NOT NULL COMMENT 'modify datetime',
  UNIQUE KEY `ux_undo_log` (`xid`,`branch_id`),
  KEY `ix_log_created` (`log_created`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='AT transaction mode undo table';

SET FOREIGN_KEY_CHECKS = 1;
