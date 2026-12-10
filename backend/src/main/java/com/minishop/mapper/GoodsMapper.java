package com.minishop.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.minishop.entity.Goods;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface GoodsMapper extends BaseMapper<Goods> {

    @Update("UPDATE goods SET stock = GREATEST(0, stock - #{qty}), sales_count = sales_count + #{qty}, update_time = NOW() " +
            "WHERE id = #{id} AND deleted = 0")
    int deductStockAndAddSales(@Param("id") Long id, @Param("qty") int qty);

    @Update("UPDATE goods SET stock = stock + #{qty}, sales_count = GREATEST(0, sales_count - #{qty}), update_time = NOW() " +
            "WHERE id = #{id} AND deleted = 0")
    int restoreStockAndSubSales(@Param("id") Long id, @Param("qty") int qty);
}
