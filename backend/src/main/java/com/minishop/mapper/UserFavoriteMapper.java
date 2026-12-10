package com.minishop.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.minishop.entity.UserFavorite;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface UserFavoriteMapper extends BaseMapper<UserFavorite> {

    @Update("UPDATE user_favorite SET deleted = 0, update_time = NOW() " +
            "WHERE user_id = #{userId} AND goods_id = #{goodsId} AND deleted = 1")
    int restoreDeleted(@Param("userId") Long userId, @Param("goodsId") Long goodsId);
}
