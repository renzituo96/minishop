package com.minishop.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.minishop.common.exception.BusinessException;
import com.minishop.common.result.PageResult;
import com.minishop.common.result.ResultCode;
import com.minishop.common.security.JwtTokenProvider;
import com.minishop.common.security.LoginAttemptGuard;
import com.minishop.converter.ShopConverter;
import com.minishop.converter.UserConverter;
import com.minishop.dto.LoginDTO;
import com.minishop.dto.UserCreateDTO;
import com.minishop.dto.UserUpdateDTO;
import com.minishop.entity.Shop;
import com.minishop.entity.User;
import com.minishop.mapper.ShopMapper;
import com.minishop.mapper.UserMapper;
import com.minishop.service.UserService;
import com.minishop.vo.LoginVO;
import com.minishop.vo.ShopVO;
import com.minishop.vo.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;
    private final ShopMapper shopMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final LoginAttemptGuard loginAttemptGuard;

    private static final BigDecimal REGISTER_GIFT_BALANCE = new BigDecimal("1000.00");
    private static final int REGISTER_GIFT_POINTS = 100;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(UserCreateDTO dto) {
        return createInternal(dto, BigDecimal.ZERO, 0);
    }

    private Long createInternal(UserCreateDTO dto, BigDecimal initialBalance, int initialPoints) {
        // 1. 业务校验：用户名是否已存在
        Long count = userMapper.selectCount(
                new LambdaQueryWrapper<User>().eq(User::getUsername, dto.getUsername().trim()));
        if (count != null && count > 0) {
            throw new BusinessException(ResultCode.USERNAME_EXISTS);
        }

        // 2. DTO -> Entity
        User user = UserConverter.toEntity(dto);
        user.setBalance(initialBalance);
        user.setPoints(initialPoints);
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setCreateTime(LocalDateTime.now());
        user.setUpdateTime(LocalDateTime.now());

        // 3. 持久化
        userMapper.insert(user);

        // 4. 返回主键
        return user.getId();
    }

    @Override
    public UserVO getById(Long id) {
        // 1. 查库
        User user = userMapper.selectById(id);
        // 2. 不存在则抛业务异常
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }
        // 3. Entity -> VO
        return UserConverter.toVO(user);
    }

    @Override
    public List<UserVO> list() {
        return userMapper.selectList(
                        new LambdaQueryWrapper<User>().orderByDesc(User::getCreateTime))
                .stream()
                .map(UserConverter::toVO)
                .collect(Collectors.toList());
    }

    @Override
    public PageResult<UserVO> page(Integer pageNum, Integer pageSize, String keyword, String role) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(User::getUsername, keyword.trim())
                    .or().like(User::getNickname, keyword.trim())
                    .or().like(User::getPhone, keyword.trim()));
        }
        if (StringUtils.hasText(role)) {
            wrapper.eq(User::getRole, role.trim().toUpperCase());
        }
        wrapper.orderByDesc(User::getCreateTime);

        int pn = pageNum != null && pageNum > 0 ? pageNum : 1;
        int ps = pageSize != null && pageSize > 0 ? Math.min(pageSize, 100) : 10;
        Page<User> page = userMapper.selectPage(new Page<>(pn, ps), wrapper);
        List<UserVO> records = page.getRecords().stream()
                .map(UserConverter::toVO)
                .collect(Collectors.toList());
        return PageResult.of(page, records);
    }

    @Override
    public LoginVO login(LoginDTO dto) {
        // 1. 业务校验：账号锁定检查、用户存在性、密码、状态与角色
        String username = dto.getUsername().trim();
        loginAttemptGuard.checkNotLocked(username);

        User user = userMapper.selectOne(
                new LambdaQueryWrapper<User>().eq(User::getUsername, username));
        if (user == null || !passwordEncoder.matches(dto.getPassword(), user.getPassword())) {
            loginAttemptGuard.recordFailure(username);
            throw new BusinessException(ResultCode.INVALID_CREDENTIALS);
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BusinessException(ResultCode.USER_DISABLED);
        }
        if (StringUtils.hasText(dto.getExpectedRole())
                && !dto.getExpectedRole().equalsIgnoreCase(user.getRole())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "当前账号角色无权登录该端");
        }
        loginAttemptGuard.clear(username);

        // 2. 生成 JWT 并查询关联店铺
        int tokenVersion = user.getTokenVersion() != null ? user.getTokenVersion() : 0;
        String token = jwtTokenProvider.createToken(user.getId(), user.getUsername(), user.getRole(), tokenVersion);
        ShopVO shopVO = null;
        if ("SELLER".equalsIgnoreCase(user.getRole())) {
            Shop shop = shopMapper.selectOne(
                    new LambdaQueryWrapper<Shop>().eq(Shop::getOwnerUserId, user.getId()));
            shopVO = ShopConverter.toVO(shop);
        }

        // 3. Entity -> VO 返回
        return new LoginVO(token, UserConverter.toVO(user), shopVO);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LoginVO register(UserCreateDTO dto) {
        // 注册仅开放 BUYER 角色，防止越权注册管理员，并赠送演示余额与积分
        dto.setRole("BUYER");
        Long userId = createInternal(dto, REGISTER_GIFT_BALANCE, REGISTER_GIFT_POINTS);
        User user = userMapper.selectById(userId);
        int tokenVersion = user.getTokenVersion() != null ? user.getTokenVersion() : 0;
        String token = jwtTokenProvider.createToken(user.getId(), user.getUsername(), user.getRole(), tokenVersion);
        return new LoginVO(token, UserConverter.toVO(user), null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserVO updateProfile(Long userId, UserUpdateDTO dto) {
        // 1. 查库并校验
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }

        // 2. 更新属性
        user.setNickname(dto.getNickname().trim());
        user.setPhone(dto.getPhone());
        user.setEmail(dto.getEmail());
        if (StringUtils.hasText(dto.getAvatar())) {
            user.setAvatar(dto.getAvatar());
        }
        if (StringUtils.hasText(dto.getPassword())) {
            user.setPassword(passwordEncoder.encode(dto.getPassword()));
            user.setTokenVersion((user.getTokenVersion() != null ? user.getTokenVersion() : 0) + 1);
        }
        user.setUpdateTime(LocalDateTime.now());

        // 3. 持久化
        userMapper.updateById(user);

        // 4. Entity -> VO
        return UserConverter.toVO(user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long id, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "用户状态参数非法");
        }
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }
        user.setStatus(status);
        if (status == 0) {
            user.setTokenVersion((user.getTokenVersion() != null ? user.getTokenVersion() : 0) + 1);
        }
        user.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void recharge(Long userId, BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "充值金额必须大于0");
        }
        int updated = userMapper.addBalance(userId, amount);
        if (updated == 0) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteById(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }
        user.setTokenVersion((user.getTokenVersion() != null ? user.getTokenVersion() : 0) + 1);
        user.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(user);
        userMapper.deleteById(id);
    }
}
