package com.etoak.system.service.impl;

import cn.hutool.core.util.StrUtil;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.etoak.exception.CustomException;
import com.etoak.system.dto.RegisterDTO;
import com.etoak.system.dto.UserDTO;
import com.etoak.system.entity.User;
import com.etoak.system.enums.RoleEnum;
import com.etoak.system.mapper.UserMapper;
import com.etoak.system.service.UserService;
import com.etoak.system.vo.PageVO;
import org.springframework.stereotype.Service;

/**
 * 用户 Service 实现类
 */
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {
    private static final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    /**
     * 启用状态
     */
    private static final int STATUS_ENABLE = 1;

    /**
     * 禁用状态
     */
    private static final int STATUS_DISABLE = 0;

    @Override
    public User getByUsername(String username) {
        if (StrUtil.isBlank(username)) {
            return null;
        }
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getUsername, username);
        return this.getOne(queryWrapper);
    }

    @Override
    public boolean usernameExists(String username) {
        return this.getByUsername(username) != null;
    }

    @Override
    public PageVO<User> pageList(Integer page, Integer pageSize,
                                 String username, String realname,
                                 Integer role, Integer status) {
        // 分页参数兜底，防止空参或非法参数
        int pageNum = (page == null || page < 1) ? 1 : page;
        int size = (pageSize == null || pageSize < 1) ? 10 : pageSize;

        Page<User> pageObj = new Page<>(pageNum, size);
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.like(StrUtil.isNotBlank(username), User::getUsername, username)
                .like(StrUtil.isNotBlank(realname), User::getRealname, realname)
                .eq(role != null, User::getRole, role)
                .eq(status != null, User::getStatus, status)
                .orderByDesc(User::getId);

        this.page(pageObj, queryWrapper);

        // role 数字值 -> 角色名称
        pageObj.getRecords().forEach(this::fillRoleName);

        PageVO<User> pageVO = new PageVO<>();
        pageVO.setPage(pageNum);
        pageVO.setPageSize(size);
        pageVO.setTotal(pageObj.getTotal());
        pageVO.setRecords(pageObj.getRecords());
        return pageVO;
    }

    @Override
    public void addUser(UserDTO dto) {
        // 基础参数校验
        checkUserParam(dto);
        if (StrUtil.isBlank(dto.getPassword())) {
            throw new CustomException("密码不能为空");
        }
        if (dto.getPassword().length() < 6 || dto.getPassword().length() > 20) {
            throw new CustomException("密码长度需为6-20位");
        }
        // 重复用户名检测
        if (usernameExists(dto.getUsername().trim())) {
            throw new CustomException("用户名「" + dto.getUsername() + "」已存在");
        }

        User user = new User();
        user.setUsername(dto.getUsername().trim());
        user.setRealname(dto.getRealname().trim());
        user.setRole(dto.getRole());
        // 密码 BCrypt 散列存储
        user.setPassword(encoder.encode(dto.getPassword()));
        user.setStatus(dto.getStatus() == null ? STATUS_ENABLE : dto.getStatus());

        this.save(user);
    }

    @Override
    public void modifyUser(UserDTO dto) {
        if (dto.getId() == null) {
            throw new CustomException("用户id不能为空");
        }
        User dbUser = this.getById(dto.getId());
        if (dbUser == null) {
            throw new CustomException("用户不存在或已被删除");
        }
        checkUserParam(dto);

        // 重复用户名检测（排除当前用户）
        User sameNameUser = getByUsername(dto.getUsername().trim());
        if (sameNameUser != null && !sameNameUser.getId().equals(dto.getId())) {
            throw new CustomException("用户名「" + dto.getUsername() + "」已存在");
        }

        User user = new User();
        user.setId(dto.getId());
        user.setUsername(dto.getUsername().trim());
        user.setRealname(dto.getRealname().trim());
        user.setRole(dto.getRole());
        if (dto.getStatus() != null) {
            user.setStatus(dto.getStatus());
        }
        // 密码留空表示不修改；填写了新密码则 BCrypt 散列后更新
        if (StrUtil.isNotBlank(dto.getPassword())) {
            if (dto.getPassword().length() < 6 || dto.getPassword().length() > 20) {
                throw new CustomException("密码长度需为6-20位");
            }
            user.setPassword(encoder.encode(dto.getPassword()));
        }

        this.updateById(user);
    }

    @Override
    public void changeStatus(Integer id, Integer status) {
        if (id == null) {
            throw new CustomException("用户id不能为空");
        }
        if (status == null || (status != STATUS_ENABLE && status != STATUS_DISABLE)) {
            throw new CustomException("非法的用户状态");
        }
        User user = this.getById(id);
        if (user == null) {
            throw new CustomException("用户不存在或已被删除");
        }
        User update = new User();
        update.setId(id);
        update.setStatus(status);
        this.updateById(update);
    }

    @Override
    public void register(RegisterDTO dto) {
        // 两次密码一致性校验
        if (!dto.getPassword().equals(dto.getConfirmPassword())) {
            throw new CustomException("两次密码输入不一致");
        }
        // 注册角色只能是供应方或用户，不能注册管理员
        if (!Integer.valueOf(2).equals(dto.getRole())
                && !Integer.valueOf(3).equals(dto.getRole())) {
            throw new CustomException("注册角色不合法");
        }
        // 重复用户名检测
        if (usernameExists(dto.getUsername().trim())) {
            throw new CustomException("用户名「" + dto.getUsername() + "」已存在");
        }

        User user = new User();
        user.setUsername(dto.getUsername().trim());
        user.setRealname(dto.getRealname().trim());
        user.setRole(dto.getRole());
        // 密码 BCrypt 散列存储
        user.setPassword(encoder.encode(dto.getPassword()));
        // 新注册用户默认启用
        user.setStatus(STATUS_ENABLE);

        this.save(user);
    }

    @Override
    public User login(String username, String password) {
        User user = this.getByUsername(username);
        if (user == null) {
            throw new CustomException("账号错误！");
        }
        // 明文密码 BCrypt 散列后与库中密文比对
        if (!encoder.matches(password, user.getPassword())) {
            throw new CustomException("密码错误！");
        }
        if (user.getStatus() != null && user.getStatus() == STATUS_DISABLE) {
            throw new CustomException("该账号已被禁用，请联系管理员");
        }
        fillRoleName(user);
        return user;
    }

    /**
     * 新增/编辑公共参数校验：角色合法性、字符串去空格判空
     */
    private void checkUserParam(UserDTO dto) {
        if (!RoleEnum.isValid(dto.getRole())) {
            throw new CustomException("角色不合法");
        }
        if (StrUtil.isBlank(dto.getRealname())) {
            throw new CustomException("真实姓名不能为空");
        }
    }

    /**
     * 填充角色名称
     */
    private void fillRoleName(User user) {
        if (user != null) {
            user.setRoleName(RoleEnum.getName(user.getRole()));
        }
    }
}
