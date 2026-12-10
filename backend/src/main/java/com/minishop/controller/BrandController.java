package com.minishop.controller;

import com.minishop.common.result.Result;
import com.minishop.common.security.RequireAuth;
import com.minishop.dto.BrandDTO;
import com.minishop.service.BrandService;
import com.minishop.vo.BrandVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/brands")
@RequiredArgsConstructor
public class BrandController {

    private final BrandService brandService;

    @PostMapping
    @RequireAuth(roles = {"ADMIN"})
    public Result<Long> create(@Valid @RequestBody BrandDTO dto) {
        return Result.success(brandService.create(dto));
    }

    @PutMapping("/{id}")
    @RequireAuth(roles = {"ADMIN"})
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody BrandDTO dto) {
        brandService.update(id, dto);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    @RequireAuth(roles = {"ADMIN"})
    public Result<Void> delete(@PathVariable Long id) {
        brandService.delete(id);
        return Result.success();
    }

    @GetMapping("/{id}")
    public Result<BrandVO> getById(@PathVariable Long id) {
        return Result.success(brandService.getById(id));
    }

    @GetMapping
    public Result<List<BrandVO>> list(@RequestParam(required = false) String keyword) {
        return Result.success(brandService.list(keyword));
    }
}
