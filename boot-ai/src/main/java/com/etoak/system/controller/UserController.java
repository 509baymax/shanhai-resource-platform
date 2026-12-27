package com.etoak.system.controller;

import com.etoak.exception.CustomException;
import com.etoak.system.dto.LoginDTO;
import com.etoak.system.dto.RegisterDTO;
import com.etoak.system.dto.UserDTO;
import com.etoak.system.entity.User;
import com.etoak.system.enums.RoleEnum;
import com.etoak.system.service.UserService;
import com.etoak.system.vo.PageVO;
import com.etoak.system.vo.ResultVO;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * 用户管理 Controller
 * 统一返回 ResultVO，业务异常抛出 CustomException 由全局异常处理器处理
 */
@RestController
@RequestMapping("/api/user")
public class UserController {

    @Autowired
    UserService userService;

    /**
     * 用户分页列表（支持用户名、真实姓名模糊查询，角色、状态精确查询）
     */
    @GetMapping
    public ResultVO<PageVO<User>> list(@RequestParam(defaultValue = "1") Integer page,
                                       @RequestParam(defaultValue = "10") Integer pageSize,
                                       String username,
                                       String realname,
                                       Integer role,
                                       Integer status) {
        PageVO<User> pageVO = userService.pageList(page, pageSize, username, realname, role, status);
        return ResultVO.success(pageVO);
    }

    /**
     * 用户名重复校验：true=已存在，false=可使用
     */
    @GetMapping("/check")
    public ResultVO<Boolean> checkUsername(String username) {
        if (username == null || username.trim().isEmpty()) {
            return ResultVO.failed("用户名不能为空");
        }
        return ResultVO.success(userService.usernameExists(username.trim()));
    }

    /**
     * 根据id查询用户详情
     */
    @GetMapping("/{id}")
    public ResultVO<User> detail(@PathVariable Integer id) {
        User user = userService.getById(id);
        if (user == null) {
            throw new CustomException("用户不存在或已被删除");
        }
        user.setRoleName(RoleEnum.getName(user.getRole()));
        return ResultVO.success(user);
    }

    /**
     * 新增用户
     */
    @PostMapping
    public ResultVO<Void> save(@Valid @RequestBody UserDTO dto) {
        userService.addUser(dto);
        return ResultVO.success();
    }

    /**
     * 编辑用户（密码留空表示不修改）
     */
    @PutMapping
    public ResultVO<Void> update(@RequestAttribute("actor") User actor, @Valid @RequestBody UserDTO dto) {
        if (actor.getId().equals(dto.getId()) && (dto.getRole()!=1 || Integer.valueOf(0).equals(dto.getStatus())))
            throw new CustomException("不可撤销当前管理员权限");
        userService.modifyUser(dto);
        return ResultVO.success();
    }

    /**
     * 修改用户状态：0-禁用 1-启用
     */
    @PutMapping("/{id}/status/{status}")
    public ResultVO<Void> updateStatus(@RequestAttribute("actor") User actor, @PathVariable Integer id, @PathVariable Integer status) {
        if (actor.getId().equals(id)) throw new CustomException("不可停用自己");
        userService.changeStatus(id, status);
        return ResultVO.success();
    }

    /**
     * 删除用户
     */
    @DeleteMapping("/{id}")
    public ResultVO<Void> delete(@RequestAttribute("actor") User actor, @PathVariable Integer id) {
        if (id == null) {
            return ResultVO.failed("id不能为空");
        }
        User user = userService.getById(id);
        if (user == null) {
            throw new CustomException("用户不存在或已被删除");
        }
        if (actor.getId().equals(id)) throw new CustomException("不可删除自己");
        userService.removeById(id);
        return ResultVO.success();
    }

    /**
     * 用户注册
     */
    @PostMapping("/register")
    public ResultVO<Void> register(@Valid @RequestBody RegisterDTO dto) {
        userService.register(dto);
        return ResultVO.success();
    }

    /**
     * 用户登录
     */
    @PostMapping("/login")
    public ResultVO<User> login(jakarta.servlet.http.HttpServletRequest request, @Valid @RequestBody LoginDTO dto) {
        User user = userService.login(dto.getUsername().trim(), dto.getPassword());
        if (request.getSession(false)!=null) request.getSession().invalidate();
        request.getSession().setAttribute("uid", user.getId());
        return ResultVO.success(user);
    }
}
