package com.minishop.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.minishop.entity.SeckillGoods;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface SeckillGoodsMapper extends BaseMapper<SeckillGoods> {

    @Update("UPDATE seckill_goods SET sold_count = sold_count + #{qty}, update_time = NOW() " +
            "WHERE id = #{id} AND deleted = 0 AND audit_status = 'APPROVED' AND sold_count + #{qty} <= seckill_stock")
    int incrementSoldCount(@Param("id") Long id, @Param("qty") int qty);

    @Update("UPDATE seckill_goods SET sold_count = GREATEST(0, sold_count - #{qty}), update_time = NOW() " +
            "WHERE id = #{id} AND deleted = 0")
    int decrementSoldCount(@Param("id") Long id, @Param("qty") int qty);
}
