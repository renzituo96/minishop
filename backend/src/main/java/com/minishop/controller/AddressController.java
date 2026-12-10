package com.minishop.controller;

import com.minishop.common.result.Result;
import com.minishop.common.security.RequireAuth;
import com.minishop.common.security.UserContext;
import com.minishop.dto.AddressDTO;
import com.minishop.service.AddressService;
import com.minishop.vo.AddressVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/addresses")
@RequiredArgsConstructor
@RequireAuth
public class AddressController {

    private final AddressService addressService;

    @PostMapping
    public Result<Long> create(@Valid @RequestBody AddressDTO dto) {
        return Result.success(addressService.create(UserContext.requireUserId(), dto));
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody AddressDTO dto) {
        addressService.update(UserContext.requireUserId(), id, dto);
        return Result.success();
    }

    @PatchMapping("/{id}/default")
    public Result<Void> setDefault(@PathVariable Long id) {
        addressService.setDefault(UserContext.requireUserId(), id);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        addressService.delete(UserContext.requireUserId(), id);
        return Result.success();
    }

    @GetMapping
    public Result<List<AddressVO>> listMy() {
        return Result.success(addressService.listMy(UserContext.requireUserId()));
    }
}
