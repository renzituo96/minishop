package com.minishop.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.minishop.entity.Coupon;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface CouponMapper extends BaseMapper<Coupon> {

    @Update("UPDATE coupon SET received_count = received_count + 1, update_time = NOW() " +
            "WHERE id = #{id} AND deleted = 0 AND status = 1 AND start_time <= NOW() AND end_time >= NOW() AND received_count < total_count")
    int incrementReceivedCount(@Param("id") Long id);
}
