package com.minishop.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.minishop.entity.GoodsSku;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface GoodsSkuMapper extends BaseMapper<GoodsSku> {

    @Update("UPDATE goods_sku SET stock = stock - #{qty}, update_time = NOW() " +
            "WHERE id = #{id} AND deleted = 0 AND stock >= #{qty}")
    int deductStock(@Param("id") Long id, @Param("qty") int qty);

    @Update("UPDATE goods_sku SET stock = stock + #{qty}, update_time = NOW() " +
            "WHERE id = #{id} AND deleted = 0")
    int restoreStock(@Param("id") Long id, @Param("qty") int qty);
}
