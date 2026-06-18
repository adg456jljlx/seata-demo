package com.jl.seata.stock.api;

import org.apache.seata.rm.tcc.api.BusinessActionContext;
import org.apache.seata.rm.tcc.api.BusinessActionContextParameter;
import org.apache.seata.rm.tcc.api.TwoPhaseBusinessAction;

public interface StorageServiceTcc {

    /**
     * Try阶段：冻结库存
     *
     * @param commodityCode 商品编码
     * @param count         冻结数量
     * @return 是否成功
     */
    @TwoPhaseBusinessAction(name = "storageTcc", commitMethod = "commit", rollbackMethod = "rollback")
    boolean prepareDeduct(@BusinessActionContextParameter(paramName = "commodityCode") String commodityCode,
                          @BusinessActionContextParameter(paramName = "count") int count);

    /**
     * Confirm阶段：扣减冻结库存
     * 真正的库存扣减操作
     *
     * @param context 业务上下文
     * @return 是否成功
     */
    boolean commit(BusinessActionContext context);


    /**
     * Cancel阶段：释放冻结库存
     * 回滚冻结操作，将库存恢复
     *
     * @param context 业务上下文
     * @return 是否成功
     */
    boolean rollback(BusinessActionContext context);


}
