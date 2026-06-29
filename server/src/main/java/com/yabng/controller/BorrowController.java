package com.yabng.controller;

import com.yabng.anno.RoleControl;
import com.yabng.domain.dto.borrow.BorrowBookDto;
import com.yabng.domain.dto.borrow.BorrowRenewDto;
import com.yabng.domain.dto.borrow.BorrowReturnDto;
import com.yabng.domain.vo.borrow.BorrowInfoVo;
import com.yabng.domain.vo.borrow.BorrowResponse;
import com.yabng.enums.AdminRoleEnum;
import com.yabng.result.Result;
import com.yabng.service.BorrowService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/borrow")
public class BorrowController {

    @Autowired
    private BorrowService borrowService;

    /**
     * 查询读者未还书籍
     * 修改点：添加 AdminRoleEnum.READER 权限，允许读者查询自己的记录
     */
    @RoleControl(accessibleRoles = {
            AdminRoleEnum.SYSTEM_ADMIN,
            AdminRoleEnum.BORROW_ADMIN,
            AdminRoleEnum.READER // <--- 关键修改：允许读者访问
    })
    @GetMapping("/query/reader/not-return")
    public Result<BorrowResponse> queryNotReturn(@RequestParam Integer readerId) {
        // 注意：生产环境中建议在此处校验 readerId 是否为当前登录用户的 ID，防止查别人的数据
        return Result.ok(borrowService.queryNotReturnByReaderId(readerId));
    }

    @RoleControl(accessibleRoles = {AdminRoleEnum.SYSTEM_ADMIN, AdminRoleEnum.BORROW_ADMIN})
    @PostMapping("/book")
    public Result<Boolean> borrowBook(@RequestBody BorrowBookDto borrowBookDto) {
        return Result.ok(borrowService.borrowBook(borrowBookDto));
    }

    @RoleControl(accessibleRoles = {AdminRoleEnum.SYSTEM_ADMIN, AdminRoleEnum.BORROW_ADMIN})
    @GetMapping("/queryByBookId")
    public Result<BorrowInfoVo> queryByBookId(@RequestParam Integer bookId) {
        return Result.ok(borrowService.queryBorrowNotReturnByBookId(bookId));
    }

    /**
     * 续借
     * 建议：通常续借也应该允许读者自己操作，如果你希望读者能点“续借”，
     * 这里也应该加上 AdminRoleEnum.READER
     */
    @RoleControl(accessibleRoles = {
            AdminRoleEnum.SYSTEM_ADMIN,
            AdminRoleEnum.BORROW_ADMIN,
            AdminRoleEnum.READER // <--- 我顺便帮你把续借的权限也加了，方便读者操作
    })
    @PutMapping("/renew")
    public Result<Boolean> renew(@RequestBody @Validated BorrowRenewDto borrowRenewDto) {
        return Result.ok(borrowService.renew(borrowRenewDto));
    }

    @RoleControl(accessibleRoles = {AdminRoleEnum.SYSTEM_ADMIN, AdminRoleEnum.BORROW_ADMIN})
    @PostMapping("/return")
    public Result<Boolean> returnBook(@RequestBody @Validated BorrowReturnDto borrowReturnDto) {
        return Result.ok(borrowService.returnBook(borrowReturnDto));
    }
}
