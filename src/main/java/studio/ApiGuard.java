package studio;

import jakarta.servlet.http.*;
import org.springframework.web.servlet.HandlerInterceptor;

class ApiGuard implements HandlerInterceptor {
    @Override public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) {
        res.setHeader("Cache-Control", "private, no-store");
        res.setHeader("X-Content-Type-Options", "nosniff");
        if ("POST".equals(req.getMethod())) {
            var session = req.getSession(false);
            var uid = session == null ? null : session.getAttribute("uid");
            String expected = uid == null ? "0" : uid.toString();
            // 另一个标签页换号后，不能以新身份提交旧表单。
            if (!expected.equals(req.getHeader("X-Studio"))) {
                res.setStatus(401);
                return false;
            }
        }
        return true;
    }
}
