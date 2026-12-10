package com.minishop.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.minishop.entity.TradeOrder;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface TradeOrderMapper extends BaseMapper<TradeOrder> {

    @Update("UPDATE trade_order SET pay_method = #{payMethod}, order_status = 'WAIT_SHIP', pay_time = NOW(), update_time = NOW() " +
            "WHERE id = #{id} AND user_id = #{userId} AND deleted = 0 AND order_status = 'WAIT_PAY'")
    int markPaid(@Param("id") Long id, @Param("userId") Long userId, @Param("payMethod") String payMethod);

    @Update("UPDATE trade_order SET order_status = 'CANCELLED', cancel_time = NOW(), update_time = NOW() " +
            "WHERE id = #{id} AND deleted = 0 AND order_status = 'WAIT_PAY'")
    int markCancelled(@Param("id") Long id);
}
