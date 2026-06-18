package com.jl.seata.account.api;

import org.apache.seata.rm.tcc.api.BusinessActionContext;
import org.apache.seata.rm.tcc.api.BusinessActionContextParameter;
import org.apache.seata.rm.tcc.api.TwoPhaseBusinessAction;

public interface AccountServiceTcc {

    @TwoPhaseBusinessAction(name = "accountTcc", commitMethod = "commit", rollbackMethod = "rollback")
    boolean prepareFrozen(@BusinessActionContextParameter(paramName = "userId") String userId,
                          @BusinessActionContextParameter(paramName = "money") int money);

    /**
     * Confirm阶段：扣减冻结金额
     */
    boolean commit(BusinessActionContext context);

    /**
     * Cancel阶段：释放冻结金额
     */
    boolean rollback(BusinessActionContext context);

}
