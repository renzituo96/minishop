package com.minishop.controller;

import com.minishop.common.result.Result;
import com.minishop.common.security.RequireAuth;
import com.minishop.common.security.UserContext;
import com.minishop.dto.CommentCreateDTO;
import com.minishop.service.CommentService;
import com.minishop.vo.CommentVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/comments")
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    @PostMapping
    @RequireAuth
    public Result<Long> create(@Valid @RequestBody CommentCreateDTO dto) {
        return Result.success(commentService.create(UserContext.requireUserId(), dto));
    }

    @PatchMapping("/{id}/reply")
    @RequireAuth(roles = {"SELLER"})
    public Result<Void> reply(@PathVariable Long id, @RequestBody Map<String, String> body) {
        commentService.reply(UserContext.requireUserId(), id, body.get("replyContent"));
        return Result.success();
    }

    @GetMapping("/goods/{goodsId}")
    public Result<List<CommentVO>> listByGoods(@PathVariable Long goodsId) {
        return Result.success(commentService.listByGoods(goodsId));
    }

    @GetMapping("/seller")
    @RequireAuth(roles = {"SELLER"})
    public Result<List<CommentVO>> listBySeller() {
        return Result.success(commentService.listBySeller(UserContext.requireUserId()));
    }

    @GetMapping("/my")
    @RequireAuth
    public Result<List<CommentVO>> listMy() {
        return Result.success(commentService.listByUser(UserContext.requireUserId()));
    }
}
