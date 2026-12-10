package com.minishop.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.minishop.entity.UserCoupon;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface UserCouponMapper extends BaseMapper<UserCoupon> {

    @Update("UPDATE user_coupon SET status = 'USED', used_order_id = #{orderId}, used_time = NOW(), update_time = NOW() " +
            "WHERE id = #{id} AND user_id = #{userId} AND deleted = 0 AND status = 'UNUSED' AND end_time >= NOW()")
    int markUsed(@Param("id") Long id, @Param("userId") Long userId, @Param("orderId") Long orderId);

    @Update("UPDATE user_coupon SET status = CASE WHEN end_time >= NOW() THEN 'UNUSED' ELSE 'EXPIRED' END, " +
            "used_order_id = NULL, used_time = NULL, update_time = NOW() " +
            "WHERE id = #{id} AND deleted = 0 AND status = 'USED'")
    int restoreCoupon(@Param("id") Long id);
}
