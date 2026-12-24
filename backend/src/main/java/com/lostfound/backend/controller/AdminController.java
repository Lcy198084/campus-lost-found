package com.lostfound.backend.controller;

import com.lostfound.backend.common.PageResult;
import com.lostfound.backend.common.Result;
import com.lostfound.backend.dto.AuthDtos.UserView;
import com.lostfound.backend.dto.ClaimDtos.ClaimView;
import com.lostfound.backend.service.AdminService;
import com.lostfound.backend.service.ClaimService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理员后台接口，仅角色为 ADMIN 的用户可访问，权限在 AuthInterceptor 与各服务方法中双重校验。
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;
    private final ClaimService claimService;

    public AdminController(AdminService adminService, ClaimService claimService) {
        this.adminService = adminService;
        this.claimService = claimService;
    }

    @GetMapping("/overview")
    public Result<Map<String, Object>> overview() {
        return Result.ok(adminService.overview());
    }

    @GetMapping("/match-feedback/summary")
    public Result<Map<String, Object>> matchFeedbackSummary() {
        return Result.ok(adminService.feedbackSummary());
    }

    @GetMapping("/claims")
    public Result<PageResult<ClaimView>> claims(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.ok(claimService.adminList(status, page, size));
    }

    @GetMapping("/users")
    public Result<PageResult<UserView>> users(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.ok(adminService.listUsers(keyword, page, size));
    }

    @PatchMapping("/users/{id}/role")
    public Result<UserView> updateUserRole(@PathVariable Long id, @Valid @RequestBody RoleRequest request) {
        return Result.ok(adminService.updateUserRole(id, request.role()));
    }

    @GetMapping("/tasks/dead")
    public Result<Map<String, Object>> deadLetters(@RequestParam(defaultValue = "20") int limit) {
        return Result.ok(adminService.deadLetters(limit));
    }

    @PostMapping("/tasks/dead/requeue")
    public Result<Integer> requeueDeadLetters() {
        return Result.ok(adminService.requeueDeadLetters());
    }

    public record RoleRequest(@NotBlank(message = "不能为空") String role) {
    }
}
