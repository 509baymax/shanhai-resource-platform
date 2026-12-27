package com.etoak.config;

import com.etoak.system.entity.User;
import com.etoak.system.service.UserService;
import com.etoak.system.enums.RoleEnum;
import com.etoak.system.vo.ResultVO;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.*;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.*;

@Configuration
public class SessionConfig implements WebMvcConfigurer, HandlerInterceptor {
    private final UserService users;
    private final ObjectMapper json;
    public SessionConfig(UserService users,ObjectMapper json){this.users=users;this.json=json;}

    public void addInterceptors(InterceptorRegistry registry){
        registry.addInterceptor(this).addPathPatterns("/api/**");
    }
    private boolean deny(HttpServletResponse res,int code,String message) throws Exception {
        res.setStatus(code);
        res.setContentType("application/json;charset=UTF-8");
        json.writeValue(res.getOutputStream(),ResultVO.failed(code,message));
        return false;
    }
    @Override
    public boolean preHandle(HttpServletRequest req,HttpServletResponse res,Object handler) throws Exception {
        String path = req.getServletPath();
        if (!"GET".equals(req.getMethod()) && "cross-site".equals(req.getHeader("Sec-Fetch-Site")))
            return deny(res,403,"请从系统页面操作");
        if (path.matches("/api/user/(login|register|check)")) return true;
        HttpSession session=req.getSession(false);
        Integer uid=session==null?null:(Integer)session.getAttribute("uid");
        User actor=uid==null?null:users.getById(uid);
        if(actor==null || actor.getStatus()!=1) return deny(res,401,"请重新登录");
        if(handler instanceof org.springframework.web.method.HandlerMethod method
                && method.getBeanType()==com.etoak.system.controller.UserController.class
                && actor.getRole()!=1)
            return deny(res,403,"仅管理员可操作");
        actor.setRoleName(RoleEnum.getName(actor.getRole()));
        req.setAttribute("actor",actor);
        return true;
    }
}
