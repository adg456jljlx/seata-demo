package com.jl.seata.order.api;

import org.apache.seata.rm.tcc.api.BusinessActionContext;
import org.apache.seata.rm.tcc.api.BusinessActionContextParameter;
import org.apache.seata.rm.tcc.api.TwoPhaseBusinessAction;

public interface OrderServiceTcc {

    /**
     * Try阶段：创建待确认订单
     *
     * @param userId        用户ID
     * @param commodityCode 商品编码
     * @param count         订单数量
     * @return 是否成功
     */
    @TwoPhaseBusinessAction(name = "orderTcc", commitMethod = "commit", rollbackMethod = "rollback")
    boolean
    prepareCreate(@BusinessActionContextParameter(paramName = "userId") String userId,
                  @BusinessActionContextParameter(paramName = "commodityCode") String commodityCode,
                  @BusinessActionContextParameter(paramName = "count") int count);

    /**
     * Confirm阶段：确认订单
     * 将订单状态从 PENDING 改为 CONFIRMED
     *
     * @param context 业务上下文
     * @return 是否成功
     */
    boolean commit(BusinessActionContext context);

    /**
     * Cancel阶段：取消订单
     * 将订单状态从 PENDING 改为 CANCELLED
     *
     * @param context 业务上下文
     * @return 是否成功
     */
    boolean rollback(BusinessActionContext context);

}
