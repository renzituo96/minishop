package com.minishop.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.minishop.entity.User;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;

public interface UserMapper extends BaseMapper<User> {

    @Update("UPDATE sys_user SET balance = balance - #{amount}, points = points + #{points}, update_time = NOW() " +
            "WHERE id = #{id} AND deleted = 0 AND balance >= #{amount}")
    int deductBalanceAndAddPoints(@Param("id") Long id, @Param("amount") BigDecimal amount, @Param("points") int points);

    @Update("UPDATE sys_user SET points = points + #{points}, update_time = NOW() " +
            "WHERE id = #{id} AND deleted = 0")
    int addPoints(@Param("id") Long id, @Param("points") int points);

    @Update("UPDATE sys_user SET balance = balance + #{amount}, update_time = NOW() " +
            "WHERE id = #{id} AND deleted = 0")
    int addBalance(@Param("id") Long id, @Param("amount") BigDecimal amount);

    @Update("UPDATE sys_user SET balance = balance + #{amount}, points = GREATEST(0, points - #{points}), update_time = NOW() " +
            "WHERE id = #{id} AND deleted = 0")
    int refundBalanceAndDeductPoints(@Param("id") Long id, @Param("amount") BigDecimal amount, @Param("points") int points);

    @Update("UPDATE sys_user SET points = GREATEST(0, points - #{points}), update_time = NOW() " +
            "WHERE id = #{id} AND deleted = 0")
    int deductPoints(@Param("id") Long id, @Param("points") int points);
}
