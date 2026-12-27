package com.etoak.system.controller;

import com.etoak.system.entity.User;
import com.etoak.system.service.UserService;
import com.etoak.system.vo.ResultVO;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class ProfileController {
    private final UserService users;
    public ProfileController(UserService users){this.users=users;}
    @GetMapping("/me")
    public ResultVO<User> me(@RequestAttribute("actor") User actor){return ResultVO.success(actor);}
    public record Profile(String realname,String password,String oldPassword){}
    @PutMapping("/me")
    public ResultVO<User> save(@RequestAttribute("actor") User actor,@RequestBody Profile p){
        if(p.realname()==null || p.realname().isBlank() || p.realname().length()>20)
            throw new IllegalArgumentException("名称须为1至20字");
        User patch=new User();
        patch.setId(actor.getId());
        patch.setRealname(p.realname().trim());
        if(p.password()!=null && !p.password().isEmpty()){
            var encoder=new BCryptPasswordEncoder();
            if(p.oldPassword()==null || !encoder.matches(p.oldPassword(),actor.getPassword()))
                throw new IllegalArgumentException("原密码不正确");
            if(p.password().length()<6 || p.password().length()>20)
                throw new IllegalArgumentException("密码须为6至20位");
            patch.setPassword(encoder.encode(p.password()));
        }
        users.updateById(patch);
        actor.setRealname(patch.getRealname());
        return ResultVO.success(actor);
    }
    @PostMapping("/logout")
    public ResultVO<Void> logout(HttpSession session){session.invalidate();return ResultVO.success();}
}
